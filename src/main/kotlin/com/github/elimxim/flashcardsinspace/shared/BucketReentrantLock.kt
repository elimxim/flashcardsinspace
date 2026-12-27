package com.github.elimxim.flashcardsinspace.shared

import java.time.Duration
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.math.absoluteValue

/** Waiting longer means something is stuck; the caller fails instead of waiting forever */
private val DEFAULT_TIMEOUT: Duration = Duration.ofSeconds(10)

class LockTimeoutException(message: String) : RuntimeException(message)

/**
 * A fixed set of locks shared by ids: two ids in the same bucket wait for each other,
 * which is fine as long as nobody holds a lock for long.
 */
class BucketReentrantLock private constructor(
    private val name: String,
    size: Int,
    private val timeout: Duration,
) {
    private val buckets = Array(size) { ReentrantLock() }

    /** Runs [action] holding the lock of [id]; throws [LockTimeoutException] if it isn't acquired in time */
    fun <T> withLock(id: Long, action: () -> T): T {
        val lock = get(id)
        if (!lock.tryLock(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
            throw LockTimeoutException("Timed out after $timeout waiting for the lock of $name $id")
        }
        try {
            return action()
        } finally {
            lock.unlock()
        }
    }

    private fun get(id: Long): ReentrantLock {
        val bucket = id.hashCode().absoluteValue % buckets.size
        return buckets[bucket]
    }

    companion object {
        fun lock(name: String, size: Int, timeout: Duration = DEFAULT_TIMEOUT): BucketReentrantLock {
            if (size <= 0) {
                throw IllegalArgumentException("Size must be greater than 0")
            }

            return BucketReentrantLock(name, size, timeout)
        }
    }
}
