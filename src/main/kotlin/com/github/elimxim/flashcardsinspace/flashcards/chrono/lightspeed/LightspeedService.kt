package com.github.elimxim.flashcardsinspace.flashcards.chrono.lightspeed

import com.github.elimxim.flashcardsinspace.flashcards.chrono.Chronoday
import com.github.elimxim.flashcardsinspace.flashcards.chrono.ChronodayDto
import com.github.elimxim.flashcardsinspace.flashcards.chrono.ChronodayStatus
import com.github.elimxim.flashcardsinspace.flashcards.chrono.findTimelineProblem
import com.github.elimxim.flashcardsinspace.flashcards.chrono.isInitial
import com.github.elimxim.flashcardsinspace.flashcards.chrono.sortedChronologically
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSet
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpInternalServerErrorException
import com.github.elimxim.flashcardsinspace.shared.util.trimOneLine
import org.springframework.stereotype.Service

@Service
class LightspeedService {

    /**
     * Lays the Lightspeed Schedule over the set's chronodays. The days before the INITIAL day
     * (CREATED, PRELAUNCH) and the INITIAL day itself get no stages; the schedule counts from
     * the day after INITIAL, skipping OFF days, and runs `daysAhead + 1` days past the last chronoday.
     * A set that isn't started yet has no INITIAL day, so it gets no schedule at all.
     */
    fun createSchedule(
        flashcardSet: FlashcardSet,
        chronodays: List<Chronoday>,
        daysAhead: Int = 200,
    ): List<ChronodayDto> {
        val chronodays = chronodays.sortedChronologically()
        checkTimeline(flashcardSet, chronodays)

        val initialIdx = chronodays.indexOfFirst { it.isInitial() }
        val prelaunchDays = if (initialIdx == -1) chronodays else chronodays.subList(0, initialIdx)
        val result = prelaunchDays.map { it.toUnscheduledDto(seqNumber = null) }.toMutableList()
        if (initialIdx == -1) return result

        val initialChronoday = chronodays[initialIdx]
        val scheduledChronodays = chronodays.subList(initialIdx + 1, chronodays.size)
        result.add(initialChronoday.toUnscheduledDto(seqNumber = 0))

        val totalDays = scheduledChronodays.size + 1 + daysAhead
        val scheduleDays = LightspeedSchedule(totalDays).days()
        var scheduleIndex = 0
        for (dayIdx in 0 until totalDays) {
            val date = initialChronoday.chronodate.plusDays(dayIdx + 1L)
            val chronoday = scheduledChronodays.getOrNull(dayIdx)

            if (chronoday?.status == ChronodayStatus.OFF) {
                result.add(chronoday.toUnscheduledDto(seqNumber = null))
            } else {
                val scheduleDay = scheduleDays[scheduleIndex]
                result.add(
                    ChronodayDto(
                        id = chronoday?.id ?: 0,
                        chronodate = date,
                        seqNumber = scheduleDay.number,
                        status = chronoday?.status?.name ?: ChronodayStatus.NOT_STARTED.name,
                        stages = scheduleDay.stages.map { it.name }
                    )
                )
                scheduleIndex++
            }
        }

        return result.toList()
    }

    private fun checkTimeline(flashcardSet: FlashcardSet, chronodays: List<Chronoday>) {
        val problem = findTimelineProblem(chronodays.map { it.chronodate to it.status }) ?: return
        val chronoday = chronodays[problem.index]
        throw HttpInternalServerErrorException(
            if (problem.duplicateDate) ApiErrorCode.DCD500 else ApiErrorCode.ICT500,
            """
            Invalid chronoday timeline in flashcard set with id=${flashcardSet.id}:
            ${problem.description} (chronoday ${chronoday.id})
            """.trimOneLine()
        )
    }
}

private fun Chronoday.toUnscheduledDto(seqNumber: Int?) = ChronodayDto(
    id = id,
    chronodate = chronodate,
    seqNumber = seqNumber,
    status = status.name,
    stages = listOf()
)
