package com.github.elimxim.flashcardsinspace.db

import com.github.elimxim.flashcardsinspace.flashcards.chrono.ChronodayStatus.*
import com.github.elimxim.flashcardsinspace.flashcards.chrono.ChronodayStatus
import com.github.elimxim.flashcardsinspace.flashcards.chrono.findTimelineProblem
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class ChronodayTimelineBackfillTest {
    private val day1 = LocalDate.parse("2026-03-10")

    @Test
    fun `should give a set that is not started only its CREATED day`() {
        val repair = repairTimeline(day1, emptyList())

        assertThat(repair.merges).isEmpty()
        assertThat(repair.newDays).containsExactly(day1 to CREATED)
        assertValid(repair)
    }

    @Test
    fun `should add the CREATED day and the PRELAUNCH days up to the INITIAL day`() {
        val repair = repairTimeline(day1, listOf(day(1, 3, INITIAL), day(2, 4, COMPLETED)))

        assertThat(repair.newDays).containsExactlyInAnyOrder(
            day1 to CREATED,
            day1.plusDays(1) to PRELAUNCH,
            day1.plusDays(2) to PRELAUNCH,
        )
        assertThat(repair.timeline.map { it.second })
            .containsExactly(CREATED, PRELAUNCH, PRELAUNCH, INITIAL, COMPLETED)
        assertValid(repair)
    }

    @Test
    fun `should put the CREATED day on the INITIAL date of a set started on its creation day`() {
        val repair = repairTimeline(day1, listOf(day(1, 0, INITIAL)))

        assertThat(repair.newDays).containsExactly(day1 to CREATED)
        assertThat(repair.timeline).containsExactly(day1 to CREATED, day1 to INITIAL)
        assertValid(repair)
    }

    @Test
    fun `should add no CREATED day to a set created after its first day`() {
        val repair = repairTimeline(day1.plusDays(1), listOf(day(1, 0, INITIAL)))

        assertThat(repair.newDays).isEmpty()
        assertValid(repair)
    }

    @Test
    fun `should change nothing in a valid timeline`() {
        val repair = repairTimeline(
            day1,
            listOf(day(1, 0, CREATED), day(2, 1, PRELAUNCH), day(3, 2, INITIAL), day(4, 3, OFF), day(5, 4, NOT_STARTED)),
        )

        assertThat(repair.merges).isEmpty()
        assertThat(repair.newDays).isEmpty()
        assertValid(repair)
    }

    @Test
    fun `should merge days sharing a date into the most advanced one`() {
        val repair = repairTimeline(
            day1,
            listOf(day(1, 0, INITIAL), day(2, 1, NOT_STARTED), day(3, 1, COMPLETED), day(4, 1, OFF)),
        )

        assertThat(repair.merges).containsExactlyInAnyOrderEntriesOf(mapOf(2L to 3L, 4L to 3L))
        assertThat(repair.timeline).containsExactly(day1 to CREATED, day1 to INITIAL, day1.plusDays(1) to COMPLETED)
        assertValid(repair)
    }

    @Test
    fun `should keep the oldest of days with the same status on a date`() {
        val repair = repairTimeline(day1, listOf(day(1, 0, INITIAL), day(7, 1, NOT_STARTED), day(5, 1, NOT_STARTED)))

        assertThat(repair.merges).containsExactlyEntriesOf(mapOf(7L to 5L))
    }

    @Test
    fun `should merge the days sharing the INITIAL date into the INITIAL day, keeping the CREATED day`() {
        val repair = repairTimeline(
            day1,
            listOf(day(1, 0, CREATED), day(2, 0, NOT_STARTED), day(3, 0, INITIAL), day(4, 0, INITIAL)),
        )

        assertThat(repair.merges).containsExactlyInAnyOrderEntriesOf(mapOf(2L to 3L, 4L to 3L))
        assertThat(repair.timeline).containsExactly(day1 to CREATED, day1 to INITIAL)
        assertValid(repair)
    }

    @Test
    fun `should fill a gap after the INITIAL day with OFF days`() {
        val repair = repairTimeline(day1, listOf(day(1, 0, INITIAL), day(2, 1, COMPLETED), day(3, 4, NOT_STARTED)))

        assertThat(repair.newDays).containsExactlyInAnyOrder(
            day1 to CREATED,
            day1.plusDays(2) to OFF,
            day1.plusDays(3) to OFF,
        )
        assertValid(repair)
    }

    @Test
    fun `should fill a gap before the INITIAL day with PRELAUNCH days`() {
        val repair = repairTimeline(day1, listOf(day(1, 0, CREATED), day(2, 3, INITIAL)))

        assertThat(repair.newDays).containsExactly(day1.plusDays(1) to PRELAUNCH, day1.plusDays(2) to PRELAUNCH)
        assertValid(repair)
    }

    @Test
    fun `should fill a gap left by merged days`() {
        val repair = repairTimeline(
            day1,
            listOf(day(1, 0, INITIAL), day(2, 2, NOT_STARTED), day(3, 2, NOT_STARTED)),
        )

        assertThat(repair.merges).containsExactlyEntriesOf(mapOf(3L to 2L))
        assertThat(repair.newDays).contains(day1.plusDays(1) to OFF)
        assertValid(repair)
    }

    @Test
    fun `should leave what it can't repair for the schedule to refuse`() {
        val repair = repairTimeline(day1, listOf(day(1, 0, INITIAL), day(2, 1, INITIAL)))

        assertThat(findTimelineProblem(repair.timeline)?.description)
            .isEqualTo("INITIAL day on 2026-03-11 after the INITIAL day")
    }

    @Test
    fun `should fall back to UTC for an unknown timezone`() {
        assertThat(zoneOrUtc("Mars/Olympus_Mons")).isEqualTo(ZoneOffset.UTC)
        assertThat(zoneOrUtc(null)).isEqualTo(ZoneOffset.UTC)
        assertThat(zoneOrUtc("Europe/Berlin")).isEqualTo(ZoneId.of("Europe/Berlin"))
    }

    private fun day(id: Long, daysAfterDay1: Long, status: ChronodayStatus) =
        TimelineDay(id, day1.plusDays(daysAfterDay1), status)

    private fun assertValid(repair: TimelineRepair) {
        assertThat(findTimelineProblem(repair.timeline)?.description).isNull()
    }
}
