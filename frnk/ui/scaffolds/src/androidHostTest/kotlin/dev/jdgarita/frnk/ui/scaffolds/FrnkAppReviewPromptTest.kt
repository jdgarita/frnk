package dev.jdgarita.frnk.ui.scaffolds

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import dev.jdgarita.frnk.review.AppReviewError
import dev.jdgarita.frnk.review.AppReviewRequester
import dev.jdgarita.frnk.ui.atoms.RobolectricComposeTest
import dev.jdgarita.frnk.ui.atoms.setFrnkContent
import dev.jdgarita.frnk.utils.AppResult
import kotlinx.coroutines.CompletableDeferred
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.error.NoDefinitionFoundException
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * [FrnkAppReviewPrompt]: it asks the store once per presentation, never on recomposition, hands the
 * store's result to the latest `onFinished` exactly once, stays silent when it leaves the composition
 * before the request ends, and asks again when it is presented again. The public overload draws nothing
 * in inspection mode and otherwise resolves the requester bound in Koin.
 */
@OptIn(ExperimentalTestApi::class)
class FrnkAppReviewPromptTest : RobolectricComposeTest() {
    @AfterTest
    fun stopKoinAfterEachTest() {
        stopKoin()
    }

    @Test
    fun presenting_the_prompt_asks_the_store_once() =
        runComposeUiTest {
            val requester = HeldAppReviewRequester()
            setFrnkContent {
                FrnkAppReviewPrompt(requester = requester, onFinished = {})
            }
            waitForIdle()
            runOnIdle { assertEquals(1, requester.requests) }
        }

    @Test
    fun recomposition_does_not_ask_the_store_again() =
        runComposeUiTest {
            val requester = HeldAppReviewRequester()
            var tick by mutableIntStateOf(0)
            val seenTicks = mutableListOf<Int>()
            setFrnkContent {
                // Reading tick recomposes the prompt with a fresh onFinished lambda each time.
                val current = tick
                FrnkAppReviewPrompt(requester = requester, onFinished = { _ -> seenTicks += current })
            }
            waitForIdle()
            runOnIdle { tick = 1 }
            waitForIdle()
            runOnIdle { tick = 2 }
            waitForIdle()
            runOnIdle { assertEquals(1, requester.requests) }
        }

    @Test
    fun a_success_reaches_onFinished_once() =
        runComposeUiTest {
            val requester = HeldAppReviewRequester()
            val results = mutableListOf<AppResult<Unit, AppReviewError>>()
            setFrnkContent {
                FrnkAppReviewPrompt(requester = requester, onFinished = { results += it })
            }
            waitForIdle()
            runOnIdle { requester.finish(AppResult.Success(Unit)) }
            waitForIdle()
            runOnIdle {
                assertEquals(listOf<AppResult<Unit, AppReviewError>>(AppResult.Success(Unit)), results)
            }
        }

    @Test
    fun a_failure_reaches_onFinished_once() =
        runComposeUiTest {
            val requester = HeldAppReviewRequester()
            val results = mutableListOf<AppResult<Unit, AppReviewError>>()
            setFrnkContent {
                FrnkAppReviewPrompt(requester = requester, onFinished = { results += it })
            }
            waitForIdle()
            runOnIdle { requester.finish(AppResult.Failure(AppReviewError.StoreUnavailable)) }
            waitForIdle()
            runOnIdle {
                assertEquals(
                    listOf<AppResult<Unit, AppReviewError>>(AppResult.Failure(AppReviewError.StoreUnavailable)),
                    results
                )
            }
        }

    /** The parent swaps the callback while the request is in flight: the result goes to the new one. */
    @Test
    fun the_latest_onFinished_is_called_when_it_changed_while_the_request_was_pending() =
        runComposeUiTest {
            val requester = HeldAppReviewRequester()
            val firstResults = mutableListOf<AppResult<Unit, AppReviewError>>()
            val latestResults = mutableListOf<AppResult<Unit, AppReviewError>>()
            var handler by mutableStateOf<(AppResult<Unit, AppReviewError>) -> Unit>({ firstResults += it })
            setFrnkContent {
                FrnkAppReviewPrompt(requester = requester, onFinished = handler)
            }
            waitForIdle()
            runOnIdle { handler = { latestResults += it } }
            waitForIdle()
            runOnIdle { requester.finish(AppResult.Success(Unit)) }
            waitForIdle()
            runOnIdle {
                assertTrue(firstResults.isEmpty(), "the replaced onFinished must not be called: $firstResults")
                assertEquals(listOf<AppResult<Unit, AppReviewError>>(AppResult.Success(Unit)), latestResults)
            }
        }

    @Test
    fun leaving_the_composition_before_the_request_ends_does_not_call_onFinished() =
        runComposeUiTest {
            val requester = HeldAppReviewRequester()
            val results = mutableListOf<AppResult<Unit, AppReviewError>>()
            var shown by mutableStateOf(true)
            setFrnkContent {
                if (shown) {
                    FrnkAppReviewPrompt(requester = requester, onFinished = { results += it })
                }
            }
            waitForIdle()
            runOnIdle { shown = false }
            waitForIdle()
            runOnIdle { requester.finish(AppResult.Success(Unit)) }
            waitForIdle()
            runOnIdle { assertTrue(results.isEmpty(), "onFinished must not run after the prompt left: $results") }
        }

    @Test
    fun removing_and_adding_the_prompt_again_asks_the_store_again() =
        runComposeUiTest {
            val requester = HeldAppReviewRequester()
            var shown by mutableStateOf(true)
            setFrnkContent {
                if (shown) {
                    FrnkAppReviewPrompt(requester = requester, onFinished = {})
                }
            }
            waitForIdle()
            runOnIdle { shown = false }
            waitForIdle()
            runOnIdle { shown = true }
            waitForIdle()
            runOnIdle { assertEquals(2, requester.requests) }
        }

    /** Inspection mode (previews, Layout Inspector): no Koin graph, no store request, no result. */
    @Test
    fun in_inspection_mode_it_composes_without_koin_and_never_calls_onFinished() =
        runComposeUiTest {
            val results = mutableListOf<AppResult<Unit, AppReviewError>>()
            setFrnkContent {
                CompositionLocalProvider(LocalInspectionMode provides true) {
                    FrnkAppReviewPrompt(onFinished = { results += it })
                }
            }
            waitForIdle()
            runOnIdle { assertTrue(results.isEmpty(), "inspection mode must not report a result: $results") }
        }

    /** The public overload resolves the [AppReviewRequester] bound in the graph, not a default. */
    @Test
    fun the_public_overload_uses_the_requester_bound_in_koin() =
        runComposeUiTest {
            val requester = HeldAppReviewRequester()
            startKoin { modules(module { single<AppReviewRequester> { requester } }) }
            val results = mutableListOf<AppResult<Unit, AppReviewError>>()
            setFrnkContent {
                FrnkAppReviewPrompt(onFinished = { results += it })
            }
            waitForIdle()
            runOnIdle { assertEquals(1, requester.requests) }
            runOnIdle { requester.finish(AppResult.Success(Unit)) }
            waitForIdle()
            runOnIdle {
                assertEquals(listOf<AppResult<Unit, AppReviewError>>(AppResult.Success(Unit)), results)
            }
        }

    /** Without `appReviewModule` the prompt fails with Koin's own error instead of doing nothing. */
    @Test
    fun without_a_bound_requester_the_public_overload_fails_with_koins_missing_definition_error() =
        runComposeUiTest {
            startKoin { }
            val error =
                assertFailsWith<NoDefinitionFoundException> {
                    setFrnkContent { FrnkAppReviewPrompt(onFinished = {}) }
                    waitForIdle()
                }
            assertTrue(error.message.orEmpty().contains("AppReviewRequester"), "unexpected error: ${error.message}")
        }
}

/** Holds its review request open until the test finishes it, and counts how many were made. */
private class HeldAppReviewRequester : AppReviewRequester {
    var requests = 0
        private set

    private val outcome = CompletableDeferred<AppResult<Unit, AppReviewError>>()

    override suspend fun requestReview(): AppResult<Unit, AppReviewError> {
        requests += 1
        return outcome.await()
    }

    fun finish(result: AppResult<Unit, AppReviewError>) {
        outcome.complete(result)
    }
}