package com.github.elimxim.flashcardsinspace.flashcards.chrono

import com.fasterxml.jackson.annotation.JsonFormat
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSet
import com.github.elimxim.flashcardsinspace.flashcards.set.isNotStarted
import com.github.elimxim.flashcardsinspace.flashcards.set.isSuspended
import jakarta.persistence.*
import java.time.LocalDate

@Entity
@Table(name = "chronoday")
class Chronoday(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @field:JsonFormat(pattern = "yyyy-MM-dd")
    @Column(nullable = false)
    var chronodate: LocalDate,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: ChronodayStatus,

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "flashcard_set_id", referencedColumnName = "id")
    var flashcardSet: FlashcardSet,
)

/**
 * A set's timeline: a CREATED day, PRELAUNCH days until the first flashcard leaves the
 * Waiting Room, then the INITIAL day the Lightspeed Schedule counts from. Days up to and
 * including INITIAL have no stages and no sequence number.
 *
 * A set started on the day it was created has its CREATED and INITIAL days on the same date,
 * the only date with two chronodays: order them with [CHRONOLOGICAL_ORDER], never by date alone.
 */
enum class ChronodayStatus {
    CREATED, PRELAUNCH, INITIAL, COMPLETED, IN_PROGRESS, NOT_STARTED, OFF
}

/** By date, and the CREATED day before the INITIAL day on the same date. */
val CHRONOLOGICAL_ORDER: Comparator<Chronoday> =
    compareBy<Chronoday> { it.chronodate }.thenBy { it.status != ChronodayStatus.CREATED }

fun Iterable<Chronoday>.sortedChronologically() = sortedWith(CHRONOLOGICAL_ORDER)
fun Iterable<Chronoday>.lastChronoday() = maxWithOrNull(CHRONOLOGICAL_ORDER)

/**
 * Adds the days since the last one, up to and including [date].
 * The state of the set decides what days they are.
 */
fun FlashcardSet.addDaysUntil(date: LocalDate) {
    val lastDate = chronodays.lastChronoday()?.chronodate ?: return
    if (!date.isAfter(lastDate)) return

    val status = when {
        isNotStarted() -> ChronodayStatus.PRELAUNCH
        isSuspended() -> ChronodayStatus.OFF
        else -> ChronodayStatus.NOT_STARTED
    }
    lastDate.plusDays(1).datesUntil(date.plusDays(1)).forEach {
        chronodays.add(Chronoday(chronodate = it, status = status, flashcardSet = this))
    }
}

/** A broken timeline rule, found at the day with [index]; [duplicateDate] when two days share a date. */
class TimelineProblem(val index: Int, val duplicateDate: Boolean, val description: String)

/**
 * Checks a timeline given in chronological order. The Lightspeed Schedule maps the days after INITIAL
 * to dates by their position, so a valid timeline is: one day per date with no gaps (only CREATED and
 * INITIAL may share one), CREATED only first, only CREATED and PRELAUNCH days before the INITIAL day
 * (or in a set that is not started), and none of the three after it.
 * Returns the first broken rule, null when there is none.
 */
fun findTimelineProblem(days: List<Pair<LocalDate, ChronodayStatus>>): TimelineProblem? {
    val initialIdx = days.indexOfFirst { (_, status) -> status == ChronodayStatus.INITIAL }
    days.forEachIndexed { idx, (date, status) ->
        if (idx > 0) {
            val (prevDate, prevStatus) = days[idx - 1]
            if (date == prevDate) {
                if (prevStatus != ChronodayStatus.CREATED || status != ChronodayStatus.INITIAL) {
                    return TimelineProblem(idx, duplicateDate = true, "two days on $date")
                }
            } else if (prevDate.plusDays(1) != date) {
                return TimelineProblem(idx, duplicateDate = false, "a gap between $prevDate and $date")
            }
            if (status == ChronodayStatus.CREATED) {
                return TimelineProblem(idx, duplicateDate = false, "the CREATED day on $date is not the first day")
            }
        }
        val beforeInitial = initialIdx == -1 || idx < initialIdx
        if (beforeInitial && status != ChronodayStatus.CREATED && status != ChronodayStatus.PRELAUNCH) {
            return TimelineProblem(idx, duplicateDate = false, "$status day on $date before the INITIAL day")
        }
        if (!beforeInitial && idx > initialIdx && status in UNSCHEDULED_STATUSES) {
            return TimelineProblem(idx, duplicateDate = false, "$status day on $date after the INITIAL day")
        }
    }
    return null
}

/** The statuses of the days up to the schedule; only the server sets them. */
val UNSCHEDULED_STATUSES = setOf(ChronodayStatus.CREATED, ChronodayStatus.PRELAUNCH, ChronodayStatus.INITIAL)

fun Chronoday.isCreated() = status == ChronodayStatus.CREATED
fun Chronoday.isPrelaunch() = status == ChronodayStatus.CREATED || status == ChronodayStatus.PRELAUNCH
fun Chronoday.isInitial() = status == ChronodayStatus.INITIAL
fun Chronoday.isCompleted() = status == ChronodayStatus.COMPLETED
fun Chronoday.isOff() = status == ChronodayStatus.OFF
