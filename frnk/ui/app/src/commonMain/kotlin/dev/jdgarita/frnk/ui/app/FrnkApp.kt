package dev.jdgarita.frnk.ui.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import dev.jdgarita.frnk.ui.contract.FrnkComponents
import dev.jdgarita.frnk.ui.contract.ProvideFrnkComponents
import dev.jdgarita.frnk.ui.haptics.HapticFeedback
import dev.jdgarita.frnk.ui.haptics.HapticsPreference
import dev.jdgarita.frnk.ui.haptics.rememberFrnkHaptics
import dev.jdgarita.frnk.ui.nav.FrnkRootRoute
import dev.jdgarita.frnk.ui.nav.back
import dev.jdgarita.frnk.ui.theme.Appearance
import dev.jdgarita.frnk.ui.theme.AppearanceController
import dev.jdgarita.frnk.ui.theme.FrnkTheme
import dev.jdgarita.frnk.ui.theme.FrnkThemeConfig
import dev.jdgarita.frnk.ui.theme.LocalAppearanceController
import org.koin.compose.koinInject
import org.koin.compose.navigation3.koinEntryProvider
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.core.context.loadKoinModules
import org.koin.core.module.Module
import org.koin.mp.KoinPlatformTools

/**
 * The toolkit's app root — owns only the app chrome and hands the navigation graph to the host. The host
 * registers its own root destinations (onboarding / tab shell / paywall) and wires the nested tab
 * navigation itself, keeping full control over the nav graph (nothing is auto-mounted).
 *
 * It provides the [AppearanceController]-driven light/dark [FrnkTheme], system-bar appearance, the
 * `AppScaffold` window chrome, and a single **root** [androidx.navigation3.ui.NavDisplay] seeded at
 * [FrnkRootRoute.Onboarding]. The graph itself comes from the host:
 *  - [onSavedStateConfiguration] supplies the root `SavedStateConfiguration` (typically
 *    [dev.jdgarita.frnk.ui.nav.frnkRootNavConfig]) that persists/restores the root back stack.
 *  - [onNavigationModule] receives the root [NavBackStack] and returns a **Koin navigation module**
 *    (built with `org.koin.dsl.navigation3.navigation<Route> { … }`), loaded via `loadKoinModules`, that
 *    registers the root destinations (onboarding, the tabbed shell, paywall, …). Destinations are
 *    resolved by the display's `koinEntryProvider()`.
 *
 * No batteries are wired here — the host registers its own root destinations and owns the nested tab
 * navigation (e.g. via [FrnkRootRoute.Tab] hosting a nested back stack built with
 * [dev.jdgarita.frnk.ui.nav.frnkNestedNavConfig]). Assumes `initializeFrnk(...)` has run (the
 * [AppearanceController] is resolved from Koin).
 *
 * **Haptics.** When the graph binds a [HapticsPreference] (`hapticsPreferenceModule(key)` from
 * `:haptics`), the ambient `LocalFrnkHaptics` is built over it, so it starts at the stored switch and
 * the Settings toggle writes back to it. Without one, haptics behave as before: on, held in memory.
 *
 * @param onSavedStateConfiguration supplies the root back stack's `SavedStateConfiguration`.
 * @param startRoute the route the root back stack is seeded with on first launch (before any saved stack
 *   is restored). Defaults to [FrnkRootRoute.Onboarding]; pass [FrnkRootRoute.Tab] (or
 *   [rememberFrnkRootStartRoute]) to skip onboarding for returning users.
 * @param themeConfig the host's [FrnkThemeConfig] (color/text/shape/string/icon/… token overrides) handed
 *   to [FrnkTheme]. Defaults to [FrnkThemeConfig.Default] (the toolkit's bundled palette unchanged).
 * @param initialAppearance seeds the app-wide [AppearanceController] once, at first composition. Pass
 *   [Appearance.Light] (or [Appearance.Dark]) from a single-appearance host so the theme palette, the
 *   system-bar icon contrast, and the native interface style (iOS `overrideUserInterfaceStyle`) all stop
 *   following the OS setting. The default `null` leaves the controller untouched — hosts that persist a
 *   user-chosen appearance keep restoring it themselves, and runtime toggles keep working either way
 *   (the controller stays mutable; this only seeds).
 * @param components the renderers that draw frnk's buttons and text, on every screen, dialog and sheet
 *   under this root. Replace one to give that component the host's own look; the others keep frnk's. The
 *   bottom bar on iOS draws its own tab labels, so [components] does not change them.
 *   A renderer must be an `object` or a top-level `val`, never built in composition: a new instance on
 *   each recomposition would recompose everything that reads the registry.
 * @param appTheme provides the host's own `CompositionLocal`s to everything frnk draws, so frnk's screens
 *   and the [components] renderers can read them. It runs inside [FrnkTheme], so it can read frnk's tokens.
 *   - **Only provide your own locals.** Never call another compose-unstyled theme here (`buildTheme`,
 *     `buildPlatformTheme`): it replaces all of frnk's tokens, and the app crashes on the first frame.
 *   - **Change tokens in [themeConfig],** also the background and the content color. The app scaffold sets
 *     both again inside [appTheme], from `colorBackground` and `colorOnBackground`.
 *   - **Keep `content` in one place.** Call it exactly once, never from different branches, and pass the
 *     same lambda for the life of the app. Otherwise Compose discards the root back stack and starts again
 *     at [startRoute]. To react to a change, change the values you provide.
 *   - Setting `LocalIndication` also changes the press feedback of frnk's own rows.
 * @param onNavigationModule returns the Koin navigation module registering the root destinations, given
 *   the root back stack to drive from effect handlers.
 */
@OptIn(KoinExperimentalAPI::class)
@Composable
fun FrnkApp(
    onSavedStateConfiguration: () -> SavedStateConfiguration,
    startRoute: FrnkRootRoute = FrnkRootRoute.Onboarding,
    themeConfig: FrnkThemeConfig = FrnkThemeConfig.Default,
    initialAppearance: Appearance? = null,
    components: FrnkComponents = FrnkComponents.Default,
    appTheme: @Composable (content: @Composable () -> Unit) -> Unit = { it() },
    onNavigationModule: (backStack: NavBackStack<NavKey>) -> Module
) {
    val appearanceController: AppearanceController = koinInject()

    remember(appearanceController) {
        initialAppearance?.let { appearanceController.appearance = it }
    }

    CompositionLocalProvider(
        LocalAppearanceController provides appearanceController
    ) {
        val darkTheme =
            when (appearanceController.appearance) {
                Appearance.Light -> false
                Appearance.Dark -> true
                Appearance.System -> isSystemInDarkTheme()
            }

        ApplySystemBarAppearance(darkTheme = darkTheme)

        // Hand the app-wide controller to the theme: FrnkTheme's default parameter would otherwise
        // instantiate a second controller and shadow this one via LocalAppearanceController, leaving
        // the palette (and the iOS interface-style pin) on Appearance.System regardless of what the
        // host seeded or a toggle set — while the system bars above followed this controller.
        FrnkTheme(
            config = themeConfig,
            appearanceController = appearanceController,
            haptics = rememberFrnkAppHaptics()
        ) {
            ProvideFrnkComponents(components) {
                appTheme {
                    AppScaffold {
                        val backStack =
                            rememberNavBackStack(
                                configuration = onSavedStateConfiguration(),
                                elements = arrayOf(startRoute)
                            )

                        remember(backStack) {
                            loadKoinModules(
                                module = onNavigationModule(backStack)
                            )
                        }

                        NavDisplay(
                            backStack = backStack,
                            onBack = { backStack.back() },
                            entryProvider = koinEntryProvider(),
                            entryDecorators =
                                listOf(
                                    rememberSaveableStateHolderNavEntryDecorator(),
                                    rememberViewModelStoreNavEntryDecorator()
                                ),
                            transitionSpec = { defaultEnterTransition() },
                            popTransitionSpec = { defaultExitTransition() },
                            predictivePopTransitionSpec = { defaultExitTransition() }
                        )
                    }
                }
            }
        }
    }
}

/**
 * The ambient haptics for [FrnkApp]: backed by the graph's [HapticsPreference] when one is bound, the
 * in-memory default otherwise. The lookup is optional on purpose — a host that never installed
 * `hapticsPreferenceModule` keeps working unchanged.
 *
 * Reads the live global Koin (the one `initializeFrnk` starts) rather than Compose's `getKoin()`,
 * whose composition-local default is cached across Koin restarts in one process (Robolectric suites
 * restart it per test) and would hand back a stale graph. Resolved once, at first composition; which
 * overload runs never changes afterwards, so the call below is stable across recompositions.
 */
@Composable
private fun rememberFrnkAppHaptics(): HapticFeedback {
    val preference =
        remember { KoinPlatformTools.defaultContext().getOrNull()?.getOrNull<HapticsPreference>() }
    return if (preference != null) rememberFrnkHaptics(preference) else rememberFrnkHaptics()
}