package dev.jdgarita.frnk.review.impl.ext

import com.google.android.gms.tasks.Tasks
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class TaskExtTest {
    @Test
    fun a_successful_task_returns_its_result() =
        runTest {
            assertEquals("reviewed", Tasks.forResult("reviewed").awaitResult())
        }

    @Test
    fun a_failed_task_throws_its_exception() =
        runTest {
            val error =
                assertFailsWith<IllegalArgumentException> {
                    Tasks.forException<String>(IllegalArgumentException("store said no")).awaitResult()
                }
            assertEquals("store said no", error.message)
        }

    @Test
    fun a_cancelled_task_throws_a_failure_that_is_not_a_coroutine_cancellation() =
        runTest {
            val error =
                assertFailsWith<Throwable> {
                    Tasks.forCanceled<String>().awaitResult()
                }
            assertFalse(error is CancellationException)
        }
}