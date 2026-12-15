package com.github.elimxim.flashcardsinspace.util

import com.github.elimxim.flashcardsinspace.entity.User

/*
 * In-process locks: the app runs as a single process. Take a lock outside the transaction
 * it guards, never inside a @Transactional method: the lock must be released after the commit,
 * or the next holder reads what the previous one hasn't committed yet.
 */

private val userLock = BucketReentrantLock.lock("user", 256)
private val flashcardSetLock = BucketReentrantLock.lock("flashcard set", 1024)
private val userTaskLock = BucketReentrantLock.lock("user task", 1024)

fun <T> withUserLock(user: User?, action: () -> T): T {
    if (user == null) {
        return action()
    }
    return userLock.withLock(user.id, action)
}

fun <T> withFlashcardSetLock(setId: Long, action: () -> T): T =
    flashcardSetLock.withLock(setId, action)

fun <T> withUserTaskLock(taskId: Long, action: () -> T): T =
    userTaskLock.withLock(taskId, action)
