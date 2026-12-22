package com.github.elimxim.flashcardsinspace.service.task

import com.github.elimxim.flashcardsinspace.entity.FlashcardStage
import com.github.elimxim.flashcardsinspace.entity.FlashcardsLaunchOrder
import com.github.elimxim.flashcardsinspace.entity.FlashcardsLaunchOrderField
import com.github.elimxim.flashcardsinspace.entity.FlashcardsLaunchRunResult
import com.github.elimxim.flashcardsinspace.entity.FlashcardsLaunchUserTask
import com.github.elimxim.flashcardsinspace.entity.UserTaskType
import com.github.elimxim.flashcardsinspace.entity.SortDirection
import com.github.elimxim.flashcardsinspace.entity.UserTaskRunReason
import com.github.elimxim.flashcardsinspace.entity.isSuspended
import com.github.elimxim.flashcardsinspace.entity.repository.FlashcardRepository
import com.github.elimxim.flashcardsinspace.entity.repository.FlashcardSortKey
import com.github.elimxim.flashcardsinspace.service.FlashcardLaunchService
import com.github.elimxim.flashcardsinspace.service.FlashcardSetService
import org.springframework.stereotype.Component
import java.text.Collator
import java.util.*

@Component
class FlashcardsLaunchTaskExecutor(
    private val flashcardSetService: FlashcardSetService,
    private val flashcardRepository: FlashcardRepository,
    private val flashcardLaunchService: FlashcardLaunchService,
) : UserTaskExecutor<FlashcardsLaunchUserTask> {
    override val taskType = UserTaskType.FLASHCARDS_LAUNCH

    override fun execute(task: FlashcardsLaunchUserTask): UserTaskOutcome {
        val flashcardSet = flashcardSetService.getEntity(task.flashcardSet.id)
        val settings = task.settings

        if (flashcardSet.isSuspended()) {
            return UserTaskOutcome.skipped(UserTaskRunReason.SET_SUSPENDED)
        }

        if (settings.s1Limit != null) {
            val s1Count = flashcardRepository.countByFlashcardSetIdAndStage(flashcardSet.id, FlashcardStage.S1)
            if (s1Count > settings.s1Limit) {
                return UserTaskOutcome.skipped(UserTaskRunReason.S1_LIMIT_EXCEEDED)
            }
        }

        val waiting = flashcardRepository.findSortKeysByFlashcardSetIdAndStage(flashcardSet.id, FlashcardStage.WR)
        if (waiting.isEmpty()) {
            return UserTaskOutcome.skipped(UserTaskRunReason.WAITING_ROOM_EMPTY)
        }

        val locale = Locale.forLanguageTag(flashcardSet.language.code)
        val ids = pick(waiting, settings.order, settings.count, locale)
        val response = flashcardLaunchService.launch(flashcardSet.user, flashcardSet, ids)
        // the user may have moved them meanwhile: the launch skips those
        if (response.launchedIds.isEmpty()) {
            return UserTaskOutcome.skipped(UserTaskRunReason.WAITING_ROOM_EMPTY)
        }
        return UserTaskOutcome.succeeded(
            FlashcardsLaunchRunResult(
                flashcardIds = response.launchedIds,
                initialized = response.initialized,
            )
        )
    }
}

fun pick(flashcards: List<FlashcardSortKey>, order: FlashcardsLaunchOrder, count: Int, locale: Locale): List<Long> {
    val descending = order.direction == SortDirection.DESC
    val sorted = when (order.field) {
        FlashcardsLaunchOrderField.CREATED -> flashcards.sortedWith(byCreation(descending))
        FlashcardsLaunchOrderField.FRONT_SIDE -> flashcards.sortedWith(byFrontSide(locale, descending))
        FlashcardsLaunchOrderField.RANDOM -> flashcards.shuffled()
    }
    return sorted.take(count).map { it.id }
}

private fun byCreation(descending: Boolean): Comparator<FlashcardSortKey> {
    val ascending = compareBy<FlashcardSortKey>({ it.creationDate }, { it.id })
    return if (descending) ascending.reversed() else ascending
}

private fun byFrontSide(locale: Locale, descending: Boolean): Comparator<FlashcardSortKey> {
    val collator = Collator.getInstance(locale).apply { strength = Collator.SECONDARY }
    val text = if (descending) collator.reversed() else collator
    return compareBy<FlashcardSortKey> { it.frontSide.isNullOrBlank() }
        .thenBy(text) { it.frontSide.orEmpty().trim() }
        .thenBy { it.id }
}
