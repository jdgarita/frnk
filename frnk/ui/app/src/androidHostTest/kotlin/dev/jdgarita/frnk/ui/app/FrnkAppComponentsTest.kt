package dev.jdgarita.frnk.ui.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runAndroidComposeUiTest
import androidx.compose.ui.test.waitUntilExactlyOneExists
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.composeunstyled.theme.Theme
import dev.jdgarita.frnk.ui.app.shell.FrnkShellNavigator
import dev.jdgarita.frnk.ui.app.shell.FrnkShellSheet
import dev.jdgarita.frnk.ui.app.shell.FrnkStackShell
import dev.jdgarita.frnk.ui.app.shell.frnkShellModule
import dev.jdgarita.frnk.ui.atoms.FrnkButton
import dev.jdgarita.frnk.ui.atoms.FrnkButtonState
import dev.jdgarita.frnk.ui.atoms.FrnkDialog
import dev.jdgarita.frnk.ui.atoms.FrnkDialogAction
import dev.jdgarita.frnk.ui.atoms.FrnkDialogActionKind
import dev.jdgarita.frnk.ui.atoms.FrnkDialogState
import dev.jdgarita.frnk.ui.atoms.FrnkText
import dev.jdgarita.frnk.ui.atoms.FrnkTextState
import dev.jdgarita.frnk.ui.atoms.RobolectricComposeTest
import dev.jdgarita.frnk.ui.contract.FrnkButtonRenderer
import dev.jdgarita.frnk.ui.contract.FrnkComponents
import dev.jdgarita.frnk.ui.contract.FrnkTextRenderer
import dev.jdgarita.frnk.ui.contract.FrnkTextRole
import dev.jdgarita.frnk.ui.nav.FrnkRootRoute
import dev.jdgarita.frnk.ui.nav.FrnkTabRoute
import dev.jdgarita.frnk.ui.nav.frnkRootNavConfig
import dev.jdgarita.frnk.ui.theme.AppearanceController
import dev.jdgarita.frnk.ui.theme.FrnkStringSource
import dev.jdgarita.frnk.ui.theme.colorPrimary
import dev.jdgarita.frnk.ui.theme.colors
import dev.jdgarita.frnk.ui.theme.ext.resolve
import kotlinx.serialization.modules.EmptySerializersModule
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.koin.dsl.navigation3.navigation
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** What [FrnkApp]'s `appTheme` provides in these tests. A renderer reads it, so a test sees whether it arrived. */
private val TestAccent = compositionLocalOf { "unset" }

/** A replaced button that draws its label with the [TestAccent] value in front, so the local is visible. */
private object AccentButtonRenderer : FrnkButtonRenderer {
    @Composable
    override fun Render(
        state: FrnkButtonState,
        onClick: () -> Unit,
        modifier: Modifier
    ) {
        when (state) {
            is FrnkButtonState.Content ->
                BasicText(
                    text = "${TestAccent.current}: ${state.label.resolve()}",
                    modifier = modifier.clickable(role = Role.Button, onClick = onClick)
                )

            FrnkButtonState.Skeleton -> Box(modifier = modifier) {}
        }
    }
}

/** A replaced text renderer that wraps each content text in angle brackets, so a test can see it drew the text. */
private object BracketTextRenderer : FrnkTextRenderer {
    @Composable
    override fun Render(
        state: FrnkTextState,
        modifier: Modifier
    ) {
        when (state) {
            is FrnkTextState.Content -> BasicText(text = "<${state.content.resolve()}>", modifier = modifier)
            else -> Box(modifier = modifier) {}
        }
    }
}

/**
 * [FrnkApp]'s registry and `appTheme` wiring as a host sees it: a replaced button draws in a destination, in a
 * presented dialog and in a stack-shell sheet, and it reads a local the host's `appTheme` provides. Without
 * arguments frnk draws itself. A value `appTheme` changes keeps the back stack, and the navigation module loads once.
 */
@OptIn(ExperimentalTestApi::class, KoinExperimentalAPI::class)
class FrnkAppComponentsTest : RobolectricComposeTest() {
    @AfterTest
    fun stopAppKoin() {
        stopKoin()
    }

    private fun startAppKoin(withShell: Boolean = false) {
        startKoin {
            modules(module { single { AppearanceController() } })
            if (withShell) modules(frnkShellModule)
        }
    }

    @Test
    fun aReplacedButton_drawsInADestination_andReadsTheLocalSetByAppTheme() =
        runAndroidComposeUiTest<ComponentActivity> {
            startAppKoin()
            setContent {
                FrnkApp(
                    onSavedStateConfiguration = { frnkRootNavConfig() },
                    components = FrnkComponents(button = AccentButtonRenderer),
                    appTheme = { content -> CompositionLocalProvider(TestAccent provides "from appTheme") { content() } }
                ) { _ ->
                    module {
                        navigation<FrnkRootRoute.Onboarding> {
                            FrnkButton(state = FrnkButtonState.Content(text = "Go"), onClick = {})
                        }
                    }
                }
            }
            waitForIdle()

            onNodeWithText("from appTheme: Go").assertExists()
        }

    @Test
    fun aReplacedButton_drawsInAPresentedDialog_andReadsTheLocalSetByAppTheme() =
        runAndroidComposeUiTest<ComponentActivity> {
            startAppKoin()
            setContent {
                FrnkApp(
                    onSavedStateConfiguration = { frnkRootNavConfig() },
                    components = FrnkComponents(button = AccentButtonRenderer),
                    appTheme = { content -> CompositionLocalProvider(TestAccent provides "from appTheme") { content() } }
                ) { _ ->
                    module {
                        navigation<FrnkRootRoute.Onboarding> {
                            FrnkDialog(
                                state =
                                    FrnkDialogState(
                                        title = FrnkStringSource.Raw("Dialog title"),
                                        actions =
                                            listOf(
                                                FrnkDialogAction(
                                                    key = "ok",
                                                    label = FrnkStringSource.Raw("Okay"),
                                                    kind = FrnkDialogActionKind.Primary
                                                )
                                            )
                                    ),
                                onAction = {}
                            )
                        }
                    }
                }
            }
            waitForIdle()

            onNodeWithText("from appTheme: Okay").assertExists()
        }

    @Test
    fun aReplacedButton_drawsInsideAStackShellSheet_andReadsTheLocalSetByAppTheme() =
        runAndroidComposeUiTest<ComponentActivity> {
            startAppKoin(withShell = true)
            var navigator: FrnkShellNavigator? = null
            setContent {
                FrnkApp(
                    onSavedStateConfiguration = { frnkRootNavConfig() },
                    components = FrnkComponents(button = AccentButtonRenderer),
                    appTheme = { content -> CompositionLocalProvider(TestAccent provides "from appTheme") { content() } }
                ) { _ ->
                    module {
                        navigation<FrnkRootRoute.Onboarding> {
                            FrnkStackShell(
                                startRoute = FrnkTabRoute.Home,
                                hostRoutes = EmptySerializersModule(),
                                sheets =
                                    listOf(
                                        FrnkShellSheet(key = SHEET_KEY) {
                                            FrnkButton(state = FrnkButtonState.Content(text = "Sheet action"), onClick = {})
                                        }
                                    )
                            ) { shellNavigator ->
                                navigator = shellNavigator
                                entry<FrnkTabRoute.Home> { BasicText(text = "Start") }
                            }
                        }
                    }
                }
            }
            waitForIdle()

            runOnIdle { navigator!!.present(SHEET_KEY) }
            waitUntilExactlyOneExists(hasText("from appTheme: Sheet action"))
        }

    @Test
    fun aReplacedTextRenderer_drawsTheTextOfADestination() =
        runAndroidComposeUiTest<ComponentActivity> {
            startAppKoin()
            setContent {
                FrnkApp(
                    onSavedStateConfiguration = { frnkRootNavConfig() },
                    components = FrnkComponents(text = BracketTextRenderer)
                ) { _ ->
                    module {
                        navigation<FrnkRootRoute.Onboarding> {
                            FrnkText(state = FrnkTextState.Content(text = "Headline", role = FrnkTextRole.Title))
                        }
                    }
                }
            }
            waitForIdle()

            onNodeWithText("<Headline>").assertExists()
        }

    @Test
    fun withDefaultArguments_frnksOwnButtonIsDrawn() =
        runAndroidComposeUiTest<ComponentActivity> {
            startAppKoin()
            var clicks = 0
            setContent {
                FrnkApp(onSavedStateConfiguration = { frnkRootNavConfig() }) { _ ->
                    module {
                        navigation<FrnkRootRoute.Onboarding> {
                            FrnkButton(state = FrnkButtonState.Content(text = "Go"), onClick = { clicks++ })
                        }
                    }
                }
            }
            waitForIdle()

            // frnk's drawing shows the label as it is, with no replacement around it.
            onNode(hasText("Go") and hasClickAction()).assertTextEquals("Go").performClick()

            runOnIdle { assertEquals(1, clicks) }
        }

    @Test
    fun appTheme_canReadFrnksTokens() =
        runAndroidComposeUiTest<ComponentActivity> {
            startAppKoin()
            var fromAppTheme: Color? = null
            var fromDestination: Color? = null
            setContent {
                FrnkApp(
                    onSavedStateConfiguration = { frnkRootNavConfig() },
                    appTheme = { content ->
                        fromAppTheme = Theme[colors][colorPrimary]
                        content()
                    }
                ) { _ ->
                    module {
                        navigation<FrnkRootRoute.Onboarding> {
                            fromDestination = Theme[colors][colorPrimary]
                            BasicText(text = "Home")
                        }
                    }
                }
            }
            waitForIdle()

            assertNotNull(fromAppTheme, "appTheme runs inside the frnk theme")
            assertEquals(fromDestination, fromAppTheme)
        }

    @Test
    fun aChangedValueFromAppTheme_keepsTheBackStack_andLoadsTheNavigationModuleOnce() =
        runAndroidComposeUiTest<ComponentActivity> {
            startAppKoin()
            val accent = mutableStateOf("first")
            var moduleCalls = 0
            var stack: NavBackStack<NavKey>? = null
            setContent {
                FrnkApp(
                    onSavedStateConfiguration = { frnkRootNavConfig() },
                    appTheme = { content -> CompositionLocalProvider(TestAccent provides accent.value) { content() } }
                ) { backStack ->
                    moduleCalls += 1
                    stack = backStack
                    module {
                        navigation<FrnkRootRoute.Onboarding> { BasicText(text = "Onboarding") }
                        navigation<FrnkRootRoute.Paywall> { BasicText(text = "Paywall ${TestAccent.current}") }
                    }
                }
            }
            waitForIdle()

            runOnIdle { stack!!.add(FrnkRootRoute.Paywall) }
            waitUntilExactlyOneExists(hasText("Paywall first"))

            runOnIdle { accent.value = "second" }
            waitForIdle()

            onNodeWithText("Paywall second").assertExists()
            runOnIdle { assertEquals(1, moduleCalls, "the navigation module is loaded once") }
        }

    /**
     * The KDoc of `FrnkApp` says that an `appTheme` that moves `content` to another branch discards the root back
     * stack and starts again at `startRoute`. This checks that claim.
     */
    @Test
    fun appThemeThatMovesContentToAnotherBranch_resetsTheBackStackToTheStartRoute() =
        runAndroidComposeUiTest<ComponentActivity> {
            startAppKoin()
            val wrapped = mutableStateOf(false)
            var stack: NavBackStack<NavKey>? = null
            setContent {
                FrnkApp(
                    onSavedStateConfiguration = { frnkRootNavConfig() },
                    appTheme = { content ->
                        if (wrapped.value) {
                            Box { content() }
                        } else {
                            content()
                        }
                    }
                ) { backStack ->
                    stack = backStack
                    module {
                        navigation<FrnkRootRoute.Onboarding> { BasicText(text = "Onboarding") }
                        navigation<FrnkRootRoute.Paywall> { BasicText(text = "Paywall screen") }
                    }
                }
            }
            waitForIdle()

            runOnIdle { stack!!.add(FrnkRootRoute.Paywall) }
            waitUntilExactlyOneExists(hasText("Paywall screen"))

            runOnIdle { wrapped.value = true }
            waitForIdle()

            onNodeWithText("Onboarding").assertExists()
            onNodeWithText("Paywall screen").assertDoesNotExist()
        }

    private companion object {
        const val SHEET_KEY = "sheet"
    }
}