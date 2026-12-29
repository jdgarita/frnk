package dev.jdgarita.frnk.review.impl.ext

import com.google.android.gms.tasks.Task
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Suspends until the task ends, then returns its result or throws its exception. Cancelling the
 * coroutine stops the wait, not the task.
 */
internal suspend fun <T> Task<T>.awaitResult(): T =
    suspendCancellableCoroutine { continuation ->
        // Run inline: the coroutine's own dispatcher already picks the thread it resumes on.
        addOnCompleteListener(Executor { it.run() }) { task ->
            if (task.isSuccessful) {
                continuation.resume(task.result)
            } else {
                // A cancelled task has no exception. It is a store failure, not a cancelled coroutine.
                continuation.resumeWithException(task.exception ?: IllegalStateException("The task was cancelled"))
            }
        }
    }