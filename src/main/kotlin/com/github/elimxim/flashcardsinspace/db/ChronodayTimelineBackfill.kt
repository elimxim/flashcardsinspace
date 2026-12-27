package com.github.elimxim.flashcardsinspace.db

import com.github.elimxim.flashcardsinspace.flashcards.chrono.ChronodayStatus
import com.github.elimxim.flashcardsinspace.flashcards.chrono.findTimelineProblem
import liquibase.change.custom.CustomTaskChange
import liquibase.database.Database
import liquibase.database.jvm.JdbcConnection
import liquibase.exception.ValidationErrors
import liquibase.resource.ResourceAccessor
import org.slf4j.LoggerFactory
import java.sql.Connection
import java.sql.Date
import java.time.DateTimeException
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset

private val log = LoggerFactory.getLogger(ChronodayTimelineBackfill::class.java)

/**
 * Brings every flashcard set's chronodays to the timeline [findTimelineProblem] checks:
 * merges the days that share a date, fills the gaps, and adds the CREATED day with the PRELAUNCH
 * days up to the first day (sets that are not started had no chronodays at all).
 * What it can't repair it logs, and leaves for the schedule to refuse.
 */
class ChronodayTimelineBackfill : CustomTaskChange {

    private var setsRepaired = 0
    private var daysMerged = 0
    private var daysAdded = 0
    private var setsInvalid = 0

    override fun execute(database: Database) {
        val connection = (database.connection as JdbcConnection).underlyingConnection
        val sets = findSets(connection)
        val chronodays = findChronodays(connection)
        log.info("Repairing the chronoday timelines of ${sets.size} flashcard sets")

        for (set in sets) {
            val createdDate = set.createdAt.atZoneSameInstant(zoneOrUtc(set.timezone)).toLocalDate()
            val repair = repairTimeline(createdDate, chronodays[set.id].orEmpty())
            if (repair.merges.isNotEmpty() || repair.newDays.isNotEmpty()) {
                merge(connection, repair.merges)
                insert(connection, set.id, repair.newDays)
                setsRepaired++
                daysMerged += repair.merges.size
                daysAdded += repair.newDays.size
            }

            if (repair.timeline.none { (_, status) -> status == ChronodayStatus.CREATED }) {
                log.warn("Flashcard set ${set.id} was created on $createdDate, after its first day: no CREATED day")
            }
            findTimelineProblem(repair.timeline)?.let {
                log.warn("Flashcard set ${set.id} still has an invalid timeline: ${it.description}")
                setsInvalid++
            }
        }
    }

    /** Points what referenced a merged day to the day kept on its date, then deletes the merged day. */
    private fun merge(connection: Connection, merges: Map<Long, Long>) {
        val updates = listOf(
            "UPDATE review_session SET chronoday_id = ? WHERE chronoday_id = ?",
            "UPDATE day_streak SET chronoday_id = ? WHERE chronoday_id = ?",
        )
        for ((mergedId, keptId) in merges) {
            for (sql in updates) {
                connection.prepareStatement(sql).use {
                    it.setLong(1, keptId)
                    it.setLong(2, mergedId)
                    it.executeUpdate()
                }
            }
            connection.prepareStatement("DELETE FROM chronoday WHERE id = ?").use {
                it.setLong(1, mergedId)
                it.executeUpdate()
            }
        }
    }

    private fun insert(connection: Connection, setId: Long, days: List<Pair<LocalDate, ChronodayStatus>>) {
        if (days.isEmpty()) return
        val sql = "INSERT INTO chronoday (chronodate, status, flashcard_set_id) VALUES (?, ?, ?)"
        connection.prepareStatement(sql).use { insert ->
            days.forEach { (date, status) ->
                insert.setDate(1, Date.valueOf(date))
                insert.setString(2, status.name)
                insert.setLong(3, setId)
                insert.addBatch()
            }
            insert.executeBatch()
        }
    }

    private fun findSets(connection: Connection): List<SetRow> {
        val sql = """
            SELECT fs.id, fs.created_at, u.timezone
            FROM flashcard_set fs
            INNER JOIN astro_user u ON u.id = fs.user_id
            ORDER BY fs.id
        """.trimIndent()
        return connection.prepareStatement(sql).use {
            it.executeQuery().use { rows ->
                buildList {
                    while (rows.next()) {
                        add(
                            SetRow(
                                id = rows.getLong("id"),
                                createdAt = rows.getObject("created_at", OffsetDateTime::class.java),
                                timezone = rows.getString("timezone"),
                            )
                        )
                    }
                }
            }
        }
    }

    private fun findChronodays(connection: Connection): Map<Long, List<TimelineDay>> {
        val sql = "SELECT id, flashcard_set_id, chronodate, status FROM chronoday ORDER BY flashcard_set_id, id"
        return connection.prepareStatement(sql).use {
            it.executeQuery().use { rows ->
                val days = mutableMapOf<Long, MutableList<TimelineDay>>()
                while (rows.next()) {
                    days.getOrPut(rows.getLong("flashcard_set_id")) { mutableListOf() }.add(
                        TimelineDay(
                            id = rows.getLong("id"),
                            date = rows.getDate("chronodate").toLocalDate(),
                            status = ChronodayStatus.valueOf(rows.getString("status")),
                        )
                    )
                }
                days
            }
        }
    }

    override fun getConfirmationMessage(): String =
        "Repaired the chronoday timelines of $setsRepaired flashcard sets: " +
            "$daysMerged days merged, $daysAdded days added" +
            if (setsInvalid > 0) ", $setsInvalid sets still invalid (see the log)" else ""

    override fun setUp() {}

    override fun setFileOpener(resourceAccessor: ResourceAccessor) {}

    override fun validate(database: Database): ValidationErrors = ValidationErrors()

    private class SetRow(
        val id: Long,
        val createdAt: OffsetDateTime,
        val timezone: String?,
    )
}

internal class TimelineDay(val id: Long, val date: LocalDate, val status: ChronodayStatus)

internal class TimelineRepair(
    /** The id of each day to remove, to the id of the day kept on its date. */
    val merges: Map<Long, Long>,
    val newDays: List<Pair<LocalDate, ChronodayStatus>>,
    /** The timeline after the repair, in chronological order. */
    val timeline: List<Pair<LocalDate, ChronodayStatus>>,
)

/** Which of the days sharing a date is kept, when none of them is INITIAL. */
private val keepPriority = listOf(
    ChronodayStatus.CREATED,
    ChronodayStatus.COMPLETED,
    ChronodayStatus.IN_PROGRESS,
    ChronodayStatus.NOT_STARTED,
    ChronodayStatus.OFF,
    ChronodayStatus.PRELAUNCH,
)

/**
 * Repairs a set's timeline:
 * - days sharing a date are merged into one: the INITIAL day (next to a CREATED day, the one pair allowed
 *   on a date), otherwise the most advanced day; the oldest wins a tie;
 * - a gap gets OFF days after the INITIAL day, so the schedule of the days around it doesn't change,
 *   and PRELAUNCH days before it;
 * - a set without a CREATED day gets one on [createdDate] with PRELAUNCH days up to its first day,
 *   unless it was created after its first day.
 */
internal fun repairTimeline(createdDate: LocalDate, days: List<TimelineDay>): TimelineRepair {
    val merges = mutableMapOf<Long, Long>()
    val keptDays = days.groupBy { it.date }.toSortedMap().values.flatMap { sameDate ->
        val initial = sameDate.filter { it.status == ChronodayStatus.INITIAL }.minByOrNull { it.id }
        val created = sameDate.filter { it.status == ChronodayStatus.CREATED }.minByOrNull { it.id }
        val kept = if (initial != null) {
            listOfNotNull(created, initial)
        } else {
            listOf(sameDate.minWith(compareBy({ keepPriority.indexOf(it.status) }, { it.id })))
        }
        val target = initial ?: kept.single()
        sameDate.filter { it !in kept }.forEach { merges[it.id] = target.id }
        kept
    }

    val newDays = mutableListOf<Pair<LocalDate, ChronodayStatus>>()
    var started = false
    keptDays.zipWithNext().forEach { (prev, next) ->
        started = started || prev.status == ChronodayStatus.INITIAL
        val gapStatus = if (started) ChronodayStatus.OFF else ChronodayStatus.PRELAUNCH
        datesBetween(prev.date, next.date).forEach { newDays.add(it to gapStatus) }
    }

    if (keptDays.none { it.status == ChronodayStatus.CREATED }) {
        val firstDate = keptDays.firstOrNull()?.date
        if (firstDate == null || !createdDate.isAfter(firstDate)) {
            newDays.add(createdDate to ChronodayStatus.CREATED)
            if (firstDate != null) {
                datesBetween(createdDate, firstDate).forEach { newDays.add(it to ChronodayStatus.PRELAUNCH) }
            }
        }
    }

    val timeline = (keptDays.map { it.date to it.status } + newDays)
        .sortedWith(compareBy({ it.first }, { it.second != ChronodayStatus.CREATED }))
    return TimelineRepair(merges, newDays, timeline)
}

/** The dates strictly between [from] and [to]. */
private fun datesBetween(from: LocalDate, to: LocalDate) =
    generateSequence(from.plusDays(1)) { it.plusDays(1) }.takeWhile { it.isBefore(to) }

internal fun zoneOrUtc(timezone: String?): ZoneId =
    try {
        if (timezone == null) ZoneOffset.UTC else ZoneId.of(timezone)
    } catch (_: DateTimeException) {
        log.warn("Unknown timezone $timezone, falling back to UTC")
        ZoneOffset.UTC
    }
