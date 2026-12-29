package dev.jdgarita.frnk.ui.atoms

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import dev.jdgarita.frnk.ui.theme.FrnkTheme
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Base for the design-system Compose UI tests.
 *
 * The atoms are headless `@Composable`s, so their state-driven behavior is verified by driving a real
 * composition with `runComposeUiTest` and querying the semantics tree — not by unit-testing a reducer
 * (atoms have none). These run as JVM **host** tests (`testAndroidHostTest`) under Robolectric, so
 * the suite needs no device/emulator. That's also why this lives in `androidHostTest` rather than
 * `commonTest`: the Compose UI-test runtime and Robolectric have no common/iOS variant.
 *
 * `@RunWith` and Robolectric's `@Config` are `@Inherited`, so subclasses pick them up. `sdk = [34]`
 * pins the emulated framework level, independent of the module's compileSdk. `GraphicsMode.LEGACY` is
 * deliberate: most tests only assert semantics + inject gestures, so they don't need the heavier NATIVE
 * (Skia) runtime — and LEGACY avoids loading a platform-native graphics lib on the host. A test that
 * depends on drawn pixels or on real text sizes opts in with `@GraphicsMode(GraphicsMode.Mode.NATIVE)`
 * on its method.
 *
 * **Reuse note (altitude):** `:ui-scaffolds` and `:ui-app` each carry a per-module copy of this base
 * class + [setFrnkContent] (`androidHostTest` source sets aren't shared across modules). If a fourth
 * module needs them, promote them into a shared test-fixtures source set rather than copying further.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
@Config(sdk = [34])
abstract class RobolectricComposeTest

/**
 * Sets test content wrapped in [FrnkTheme] — the toolkit theme that installs the ambient atoms rely on
 * (`Theme[...]` token lookups, `LocalFrnkHaptics`, the ripple). Collapses the
 * `setContent { FrnkTheme { … } }` boilerplate every atom test would otherwise repeat, and makes the
 * theme wrap a guaranteed invariant rather than a per-test copy-paste. If test-time theming ever needs
 * an extra ambient (a pinned appearance, a deterministic clock), add it here once.
 */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.setFrnkContent(content: @Composable () -> Unit) {
    setContent { FrnkTheme { content() } }
}