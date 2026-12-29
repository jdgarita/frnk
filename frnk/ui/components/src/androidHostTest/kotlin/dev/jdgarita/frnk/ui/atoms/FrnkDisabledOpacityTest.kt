package dev.jdgarita.frnk.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.jdgarita.frnk.ui.theme.FrnkIconSource
import dev.jdgarita.frnk.ui.theme.FrnkThemeConfig
import dev.jdgarita.frnk.ui.theme.colorPrimary
import dev.jdgarita.frnk.ui.theme.colorSurfaceVariant
import dev.jdgarita.frnk.ui.theme.opacityDisabled
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

private const val TAG = "disabled-opacity"

/** Two 8-bit steps: the layer that fades and the blend over white each round once. */
private const val CHANNEL_TOLERANCE = 2f / 255f

/**
 * The fade of a disabled control is the `opacityDisabled` token, and it is read by the icon button, the switch and
 * the segmented control. The token is overridden to 0.25, so a control that kept a built-in 0.4 fails here. Each
 * control is drawn over white and read in a place that only its own fill covers, so the pixels show the fade.
 */
@OptIn(ExperimentalTestApi::class)
class FrnkDisabledOpacityTest : RobolectricComposeTest() {
    private val fade = 0.25f
    private val palette = mapOf(colorPrimary to Color.Blue, colorSurfaceVariant to Color.Blue)
    private val config =
        FrnkThemeConfig(
            lightColorOverrides = palette,
            darkColorOverrides = palette,
            opacityOverrides = mapOf(opacityDisabled to fade)
        )

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun iconButton_fadesItsIconOnlyWhenDisabled() =
        runComposeUiTest {
            val enabled = mutableStateOf(true)
            setThemedContent(config) {
                WhiteBackground {
                    FrnkIconButton(
                        state =
                            FrnkIconButtonState.Content(
                                icon = FrnkIconSource.Vector(solidIcon()),
                                contentDescription = "Icon action",
                                tint = colorPrimary,
                                enabled = enabled.value
                            ),
                        onClick = {},
                        modifier = Modifier.testTag(TAG)
                    )
                }
            }

            // The icon is 24 dp and fills the middle of the button, so its center shows its color.
            assertColorEquals(Color.Blue, centerColor(), "enabled icon button")

            runOnIdle { enabled.value = false }
            waitForIdle()

            assertColorEquals(fadedBlue(), centerColor(), "disabled icon button")
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun switch_fadesItsTrackOnlyWhenDisabled() =
        runComposeUiTest {
            val enabled = mutableStateOf(true)
            setThemedContent(config) {
                WhiteBackground {
                    FrnkSwitch(
                        state = FrnkSwitchState.Content(checked = true, enabled = enabled.value),
                        onCheckedChange = { _ -> },
                        modifier = Modifier.testTag(TAG)
                    )
                }
            }

            // Checked, the thumb sits on the right, so the left edge shows the track alone.
            assertColorEquals(Color.Blue, colorAt(6.dp), "enabled switch track")

            runOnIdle { enabled.value = false }
            waitForIdle()

            assertColorEquals(fadedBlue(), colorAt(6.dp), "disabled switch track")
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun segmentedControl_fadesItsTrackOnlyWhenDisabled() =
        runComposeUiTest {
            val enabled = mutableStateOf(true)
            setThemedContent(config) {
                WhiteBackground {
                    FrnkSegmentedControl(
                        state =
                            FrnkSegmentedControlState.Content(
                                options = listOf("One", "Two"),
                                selectedIndex = 0,
                                enabled = enabled.value
                            ),
                        onOptionSelected = {},
                        modifier = Modifier.testTag(TAG)
                    )
                }
            }

            // The track shows in the 4 dp padding around the segments.
            assertColorEquals(Color.Blue, colorAt(1.dp), "enabled segmented track")

            runOnIdle { enabled.value = false }
            waitForIdle()

            assertColorEquals(fadedBlue(), colorAt(1.dp), "disabled segmented track")
        }

    private fun fadedBlue(): Color = Color.Blue.copy(alpha = fade).compositeOver(Color.White)

    private fun ComposeUiTest.centerColor(): Color {
        val pixels = onNodeWithTag(TAG).captureToImage().toPixelMap()
        return pixels[pixels.width / 2, pixels.height / 2]
    }

    private fun ComposeUiTest.colorAt(x: Dp): Color {
        val pixels = onNodeWithTag(TAG).captureToImage().toPixelMap()
        return pixels[with(density) { x.roundToPx() }, pixels.height / 2]
    }

    private fun assertColorEquals(
        expected: Color,
        actual: Color,
        what: String
    ) = assertTrue(actual.isCloseTo(expected), "$what: expected $expected but was $actual")

    private fun Color.isCloseTo(other: Color): Boolean =
        abs(red - other.red) <= CHANNEL_TOLERANCE &&
            abs(green - other.green) <= CHANNEL_TOLERANCE &&
            abs(blue - other.blue) <= CHANNEL_TOLERANCE

    @Composable
    private fun WhiteBackground(content: @Composable () -> Unit) {
        Box(modifier = Modifier.background(Color.White)) { content() }
    }

    /** A black square over the whole 24 units, which the icon tint turns into its own color. */
    private fun solidIcon(): ImageVector =
        ImageVector
            .Builder(
                name = "solid",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).path(fill = SolidColor(Color.Black)) {
                moveTo(0f, 0f)
                horizontalLineTo(24f)
                verticalLineTo(24f)
                horizontalLineTo(0f)
                close()
            }.build()
}