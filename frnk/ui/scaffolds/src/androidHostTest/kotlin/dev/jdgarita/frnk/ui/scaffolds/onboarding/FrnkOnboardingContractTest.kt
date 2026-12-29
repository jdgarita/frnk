package dev.jdgarita.frnk.ui.scaffolds.onboarding

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextAlign
import dev.jdgarita.frnk.ui.atoms.FrnkTextState
import dev.jdgarita.frnk.ui.atoms.RobolectricComposeTest
import dev.jdgarita.frnk.ui.contract.ButtonSpy
import dev.jdgarita.frnk.ui.contract.FrnkButtonEmphasis
import dev.jdgarita.frnk.ui.contract.FrnkComponents
import dev.jdgarita.frnk.ui.contract.FrnkTextRole
import dev.jdgarita.frnk.ui.contract.FrnkTextTone
import dev.jdgarita.frnk.ui.contract.ProvideFrnkComponents
import dev.jdgarita.frnk.ui.contract.TextSpy
import dev.jdgarita.frnk.ui.contract.assertSite
import dev.jdgarita.frnk.ui.scaffolds.onboarding.ext.toUiState
import dev.jdgarita.frnk.ui.theme.FrnkIconSource
import dev.jdgarita.frnk.ui.theme.FrnkStringSource
import dev.jdgarita.frnk.ui.theme.FrnkTheme
import dev.jdgarita.frnk.ui.theme.iconSearch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The onboarding screen hands its page text and its Back and Next buttons to the replaced renderers, and it keeps
 * its text centred. A legacy title or body still draws through the default renderer, centred, and a skeleton stays
 * a skeleton.
 */
@OptIn(ExperimentalTestApi::class)
class FrnkOnboardingContractTest : RobolectricComposeTest() {
    private fun page(
        title: String,
        description: String = ""
    ): OnboardingPageState =
        OnboardingPageModel(
            title = FrnkStringSource.Raw(title),
            description = FrnkStringSource.Raw(description),
            icon = FrnkIconSource.Token(iconSearch)
        ).toUiState()

    private fun ComposeUiTest.setOnboarding(
        pages: List<OnboardingPageState>,
        index: Int,
        components: FrnkComponents
    ) {
        setContent {
            FrnkTheme {
                ProvideFrnkComponents(components = components) {
                    FrnkOnboardingScreen(
                        state = OnboardingScreenState(pages = pages, currentPageIndex = index),
                        onIntent = {}
                    )
                }
            }
        }
        waitForIdle()
    }

    @Test
    fun pageTitle_isTitleInherit_andBody_isBodyInherit_bothCentred() =
        runComposeUiTest {
            val text = TextSpy()
            setOnboarding(listOf(page(title = "Page title", description = "Page body")), 0, FrnkComponents(text = text))

            text.seen.assertSite("Page title", FrnkTextRole.Title, FrnkTextTone.Inherit, textAlign = TextAlign.Center)
            text.seen.assertSite("Page body", FrnkTextRole.Body, FrnkTextTone.Inherit, textAlign = TextAlign.Center)
        }

    @Test
    fun inTheMiddleOfTheFlow_backIsMedium_andNextIsHigh() =
        runComposeUiTest {
            val buttons = ButtonSpy()
            setOnboarding(listOf(page("First"), page("Second"), page("Third")), 1, FrnkComponents(button = buttons))

            assertEquals(
                mapOf("Back" to FrnkButtonEmphasis.Medium, "Next" to FrnkButtonEmphasis.High),
                buttons.seen.mapValues { (_, state) -> state.emphasis }
            )
        }

    @Test
    fun onTheFirstPage_thereIsNoBack_onlyAHighNext() =
        runComposeUiTest {
            val buttons = ButtonSpy()
            setOnboarding(listOf(page("First"), page("Second")), 0, FrnkComponents(button = buttons))

            assertEquals(listOf(FrnkButtonEmphasis.High), buttons.seen.values.map { it.emphasis })
        }

    @Test
    fun onTheLastPage_theHighButtonIsGetStarted() =
        runComposeUiTest {
            val buttons = ButtonSpy()
            setOnboarding(listOf(page("First"), page("Second")), 1, FrnkComponents(button = buttons))

            assertTrue("Get Started" in buttons.seen.keys, "the last page offers Get Started")
            assertEquals(FrnkButtonEmphasis.High, buttons.seen.getValue("Get Started").emphasis)
            assertFalse(buttons.seen.values.any { it.emphasis == FrnkButtonEmphasis.Low }, "no Low button here")
        }

    @Test
    fun aSkeletonTitle_reachesTheRendererAsASkeleton_notAsCenteredContent() =
        runComposeUiTest {
            val text = TextSpy()
            setOnboarding(listOf(OnboardingPageState(title = FrnkTextState.Skeleton)), 0, FrnkComponents(text = text))

            assertTrue(text.skeletonSeen, "the skeleton reaches the renderer as a skeleton")
            // frnk's own button draws its label through the text renderer, so that label is the only content.
            assertEquals(setOf("Get Started"), text.seen.keys, "a skeleton is not turned into content")
        }

    /**
     * A legacy state never reaches a replaced renderer, so it is checked through the default drawing. The one
     * title is swapped between samples, so every kind is centred by the screen and not by its own constructor.
     */
    @Test
    @Suppress("DEPRECATION")
    fun everyLegacyTitleKind_isCentred_inTheDefaultRenderer() =
        runComposeUiTest {
            val title = mutableStateOf<FrnkTextState>(FrnkTextState.Skeleton)
            setContent {
                FrnkTheme {
                    FrnkOnboardingScreen(
                        state = OnboardingScreenState(pages = listOf(OnboardingPageState(title = title.value)), currentPageIndex = 0),
                        onIntent = {}
                    )
                }
            }
            val samples =
                listOf(
                    "Legacy title" to FrnkTextState.Title(text = "Legacy title"),
                    "Legacy medium" to FrnkTextState.TitleMedium(text = "Legacy medium"),
                    "Legacy headline" to FrnkTextState.HeadlineSmall(text = "Legacy headline"),
                    "Legacy body" to FrnkTextState.Body(text = "Legacy body"),
                    "Legacy body medium" to FrnkTextState.BodyMedium(text = "Legacy body medium"),
                    "Legacy body small" to FrnkTextState.BodySmall(text = "Legacy body small"),
                    "Legacy raw" to FrnkTextState.Raw(text = "Legacy raw"),
                    "Legacy app" to FrnkTextState.AppName(annotated = AnnotatedString("Legacy app"))
                )
            samples.forEach { (label, state) ->
                runOnIdle { title.value = state }
                waitForIdle()
                assertEquals(TextAlign.Center, centeredLayout(label).layoutInput.style.textAlign, "centred: $label")
            }
        }

    @Test
    @Suppress("DEPRECATION")
    fun aLegacyDescription_isCentred_inTheDefaultRenderer() =
        runComposeUiTest {
            setOnboarding(
                listOf(OnboardingPageState(title = FrnkTextState.Skeleton, description = FrnkTextState.Body(text = "Legacy desc"))),
                0,
                FrnkComponents.Default
            )

            assertEquals(TextAlign.Center, centeredLayout("Legacy desc").layoutInput.style.textAlign)
        }

    private fun ComposeUiTest.centeredLayout(text: String): TextLayoutResult {
        val action =
            onNodeWithText(text, ignoreCase = true)
                .fetchSemanticsNode()
                .config
                .getOrNull(SemanticsActions.GetTextLayoutResult)
                ?.action
        val getLayout = checkNotNull(action) { "No text layout for \"$text\"" }
        val layouts = mutableListOf<TextLayoutResult>()
        getLayout(layouts)
        return layouts.single()
    }
}