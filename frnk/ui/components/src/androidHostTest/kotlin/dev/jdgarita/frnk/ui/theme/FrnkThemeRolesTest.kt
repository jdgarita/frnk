package dev.jdgarita.frnk.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composeunstyled.theme.Theme
import com.composeunstyled.theme.ThemeToken
import dev.jdgarita.frnk.ui.atoms.RobolectricComposeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Proves the role wiring inside a real [FrnkTheme]: each host override reaches the role token that reads
 * it, through `Theme[axis][token]` in a composition.
 */
@OptIn(ExperimentalTestApi::class)
class FrnkThemeRolesTest : RobolectricComposeTest() {
    @Test
    fun fontFamily_reachesTextRole() =
        runComposeUiTest {
            var captured: TextStyle? = null
            renderWith(FrnkThemeConfig(fontFamily = FontFamily.Monospace)) {
                captured = Theme[textStyles][textRoleBody]
            }

            assertEquals(FontFamily.Monospace, captured?.fontFamily)
        }

    @Test
    fun rawTextStyleOverride_reachesItsRole() =
        runComposeUiTest {
            var role: TextStyle? = null
            var siblingRole: TextStyle? = null
            renderWith(FrnkThemeConfig(textStyleOverrides = mapOf(bodyLarge to TextStyle(fontSize = 30.sp)))) {
                role = Theme[textStyles][textRoleBody]
                siblingRole = Theme[textStyles][textRoleBodySecondary]
            }

            assertEquals(30.sp, role?.fontSize)
            assertEquals(14.sp, siblingRole?.fontSize)
        }

    @Test
    fun roleTextStyleOverride_winsOverRawOverride() =
        runComposeUiTest {
            var role: TextStyle? = null
            var raw: TextStyle? = null
            val overrides =
                mapOf(
                    bodyLarge to TextStyle(fontSize = 30.sp),
                    textRoleBody to TextStyle(fontSize = 40.sp)
                )
            renderWith(FrnkThemeConfig(textStyleOverrides = overrides)) {
                role = Theme[textStyles][textRoleBody]
                raw = Theme[textStyles][bodyLarge]
            }

            assertEquals(40.sp, role?.fontSize)
            assertEquals(30.sp, raw?.fontSize)
        }

    @Test
    fun rawSpacingOverride_reachesItsRoles() =
        runComposeUiTest {
            var screenEdge: Dp? = null
            var cardPadding: Dp? = null
            var sm: Dp? = null
            renderWith(FrnkThemeConfig(spacingOverrides = mapOf(spacingMd to 20.dp))) {
                screenEdge = Theme[spacing][spacingScreenEdge]
                cardPadding = Theme[spacing][spacingCardPadding]
                sm = Theme[spacing][spacingSm]
            }

            assertEquals(20.dp, screenEdge)
            assertEquals(20.dp, cardPadding)
            assertEquals(12.dp, sm)
        }

    @Test
    fun roleSpacingOverride_movesOnlyThatRole() =
        runComposeUiTest {
            var screenEdge: Dp? = null
            var cardPadding: Dp? = null
            renderWith(FrnkThemeConfig(spacingOverrides = mapOf(spacingScreenEdge to 30.dp))) {
                screenEdge = Theme[spacing][spacingScreenEdge]
                cardPadding = Theme[spacing][spacingCardPadding]
            }

            assertEquals(30.dp, screenEdge)
            assertEquals(16.dp, cardPadding)
        }

    @Test
    fun rawShapeOverride_reachesItsRole() =
        runComposeUiTest {
            var button: Shape? = null
            renderWith(FrnkThemeConfig(shapeOverrides = mapOf(shapeMedium to RoundedCornerShape(2.dp)))) {
                button = Theme[shapes][shapeButton]
            }

            assertEquals(RoundedCornerShape(2.dp), button)
        }

    @Test
    fun rawIconSizeOverride_reachesItsRole() =
        runComposeUiTest {
            var fab: Dp? = null
            var button: Dp? = null
            renderWith(FrnkThemeConfig(iconSizeOverrides = mapOf(iconSizeMd to 28.dp))) {
                fab = Theme[iconSizes][iconSizeFab]
                button = Theme[iconSizes][iconSizeButton]
            }

            assertEquals(28.dp, fab)
            assertEquals(20.dp, button)
        }

    @Test
    fun letterCase_defaultsAndOverrideKeyedByRole() =
        runComposeUiTest {
            var sectionTitle: FrnkLetterCase? = null
            var body: FrnkLetterCase? = null
            var title: FrnkLetterCase? = null
            renderWith(FrnkThemeConfig(letterCaseOverrides = mapOf(textRoleBody to FrnkLetterCase.Uppercase))) {
                sectionTitle = Theme[letterCases][ThemeToken<FrnkLetterCase>(textRoleSectionTitle.name)]
                body = Theme[letterCases][ThemeToken<FrnkLetterCase>(textRoleBody.name)]
                title = Theme[letterCases][ThemeToken<FrnkLetterCase>(textRoleTitle.name)]
            }

            assertEquals(FrnkLetterCase.Uppercase, sectionTitle)
            assertEquals(FrnkLetterCase.Uppercase, body)
            assertEquals(FrnkLetterCase.AsWritten, title)
        }

    @Test
    fun sizeOverride_reachesSizesAxis() =
        runComposeUiTest {
            var controlHeight: Dp? = null
            var touchTarget: Dp? = null
            renderWith(FrnkThemeConfig(sizeOverrides = mapOf(sizeControlHeight to 52.dp))) {
                controlHeight = Theme[sizes][sizeControlHeight]
                touchTarget = Theme[sizes][sizeTouchTarget]
            }

            assertEquals(52.dp, controlHeight)
            assertEquals(48.dp, touchTarget)
        }

    @Test
    fun sizeTouchTarget_cannotBeLoweredBelow48() =
        runComposeUiTest {
            var touchTarget: Dp? = null
            renderWith(FrnkThemeConfig(sizeOverrides = mapOf(sizeTouchTarget to 40.dp))) {
                touchTarget = Theme[sizes][sizeTouchTarget]
            }

            assertEquals(48.dp, touchTarget)
        }

    @Test
    fun opacityDisabled_defaultsTo0point4() =
        runComposeUiTest {
            var defaultOpacity: Float? = null
            renderWith(FrnkThemeConfig()) {
                defaultOpacity = Theme[opacities][opacityDisabled]
            }

            assertEquals(0.4f, defaultOpacity)
        }

    @Test
    fun opacityOverride_reachesOpacitiesAxis() =
        runComposeUiTest {
            var overridden: Float? = null
            renderWith(FrnkThemeConfig(opacityOverrides = mapOf(opacityDisabled to 0.25f))) {
                overridden = Theme[opacities][opacityDisabled]
            }

            assertEquals(0.25f, overridden)
        }

    @Test
    fun rawSpacingOverride_changedAtRuntime_reachesItsRole() =
        runComposeUiTest {
            val config = mutableStateOf(FrnkThemeConfig())
            var screenEdge: Dp? = null
            renderWithState(config) { screenEdge = Theme[spacing][spacingScreenEdge] }
            assertEquals(16.dp, screenEdge)

            config.value = FrnkThemeConfig(spacingOverrides = mapOf(spacingMd to 20.dp))
            waitForIdle()

            assertEquals(20.dp, screenEdge)
        }

    @Test
    fun language_changedAtRuntime_reResolvesStrings() =
        runComposeUiTest {
            val config = mutableStateOf(FrnkThemeConfig(language = FrnkLanguage.En))
            var close: String? = null
            renderWithState(config) { close = Theme[strings][stringClose] }
            assertEquals("Close", close)

            config.value = FrnkThemeConfig(language = FrnkLanguage.Es)
            waitForIdle()

            assertEquals("Cerrar", close)
        }

    /** Renders [read] inside a real [FrnkTheme] built from [config], then waits for the composition to settle. */
    private fun ComposeUiTest.renderWith(
        config: FrnkThemeConfig,
        read: @Composable () -> Unit
    ) {
        setContent { FrnkTheme(config = config) { read() } }
        waitForIdle()
    }

    /**
     * Like [renderWith], but reads [config] during composition, so a later change to its value re-composes
     * the theme with the new config.
     */
    private fun ComposeUiTest.renderWithState(
        config: MutableState<FrnkThemeConfig>,
        read: @Composable () -> Unit
    ) {
        setContent { FrnkTheme(config = config.value) { read() } }
        waitForIdle()
    }
}