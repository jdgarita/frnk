package dev.jdgarita.frnk.ui.scaffolds.onboarding

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextAlign
import dev.jdgarita.frnk.ui.atoms.FrnkTextState
import dev.jdgarita.frnk.ui.atoms.RobolectricComposeTest
import dev.jdgarita.frnk.ui.contract.FrnkTextRole
import dev.jdgarita.frnk.ui.theme.FrnkLanguage
import dev.jdgarita.frnk.ui.theme.FrnkTheme
import dev.jdgarita.frnk.ui.theme.FrnkThemeConfig
import dev.jdgarita.frnk.ui.theme.stringOnboardingPage
import kotlin.test.Test
import kotlin.test.assertEquals

/** The page dots are one node that says which page is shown, in the theme's language. */
@OptIn(ExperimentalTestApi::class)
class FrnkOnboardingScreenTest : RobolectricComposeTest() {
    /** A host can still pass a deprecated state. It is the title of the page on screen, so it gets drawn. */
    @Suppress("DEPRECATION")
    private fun legacyTitle(text: String): FrnkTextState = FrnkTextState.Title(text = text)

    private fun ComposeUiTest.setOnboarding(config: FrnkThemeConfig) =
        setContent {
            FrnkTheme(config = config) {
                FrnkOnboardingScreen(
                    state =
                        OnboardingScreenState(
                            pages =
                                listOf(
                                    OnboardingPageState(
                                        title = FrnkTextState.Content(text = "Title 0", role = FrnkTextRole.Title)
                                    ),
                                    OnboardingPageState(title = legacyTitle("Title 1")),
                                    OnboardingPageState(
                                        title = FrnkTextState.Content(text = "Title 2", role = FrnkTextRole.Title)
                                    )
                                ),
                            currentPageIndex = 1
                        ),
                    onIntent = {}
                )
            }
        }

    @Test
    fun pips_areOneNodeThatSaysWhichPageIsShown() =
        runComposeUiTest {
            setOnboarding(FrnkThemeConfig(language = FrnkLanguage.En))

            onNodeWithContentDescription("Page 2 of 3").onChildren().assertCountEquals(0)
        }

    @Test
    fun pips_areReadInSpanish() =
        runComposeUiTest {
            setOnboarding(FrnkThemeConfig(language = FrnkLanguage.Es))

            onNodeWithContentDescription("Página 2 de 3").assertExists()
        }

    @Test
    fun pips_useTheHostsOverride_inItsOwnOrder() =
        runComposeUiTest {
            setOnboarding(
                FrnkThemeConfig(stringOverrides = mapOf(stringOnboardingPage to "{total} pages, now {current}"))
            )

            onNodeWithContentDescription("3 pages, now 2").assertExists()
        }

    @Test
    fun contentTitle_isDrawnCentered() =
        runComposeUiTest {
            setContent {
                FrnkTheme {
                    FrnkOnboardingScreen(
                        state =
                            OnboardingScreenState(
                                pages =
                                    listOf(
                                        OnboardingPageState(
                                            title = FrnkTextState.Content(text = "Centered title", role = FrnkTextRole.Title)
                                        )
                                    ),
                                currentPageIndex = 0
                            ),
                        onIntent = {}
                    )
                }
            }
            waitForIdle()

            assertEquals(TextAlign.Center, centeredLayout("Centered title").layoutInput.style.textAlign)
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