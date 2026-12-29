@file:Suppress("DEPRECATION")

package dev.jdgarita.frnk.ui.atoms

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composeunstyled.LocalContentColor
import com.composeunstyled.LocalTextStyle
import dev.jdgarita.frnk.ui.theme.FrnkThemeConfig
import dev.jdgarita.frnk.ui.theme.bodyLarge
import dev.jdgarita.frnk.ui.theme.bodyMedium
import dev.jdgarita.frnk.ui.theme.bodySmall
import dev.jdgarita.frnk.ui.theme.colorError
import dev.jdgarita.frnk.ui.theme.headlineSmall
import dev.jdgarita.frnk.ui.theme.titleLarge
import dev.jdgarita.frnk.ui.theme.titleMedium
import dev.jdgarita.frnk.ui.theme.titleSmall
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val SKELETON_TAG = "legacy-skeleton"

/**
 * The deprecated [FrnkTextState.Legacy] states, which must draw exactly as before the text contract.
 * Each state's style comes from an override made in the test, so the expected sizes are literals.
 */
@OptIn(ExperimentalTestApi::class)
class FrnkLegacyTextTest : RobolectricComposeTest() {
    @Test
    fun states_keepTheirStyleAndWeight() =
        runComposeUiTest {
            setThemedContent(
                FrnkThemeConfig(
                    textStyleOverrides =
                        mapOf(
                            titleLarge to TextStyle(fontSize = 33.sp),
                            titleMedium to TextStyle(fontSize = 34.sp),
                            headlineSmall to TextStyle(fontSize = 35.sp),
                            bodyLarge to TextStyle(fontSize = 36.sp),
                            bodyMedium to TextStyle(fontSize = 37.sp),
                            bodySmall to TextStyle(fontSize = 38.sp),
                            titleSmall to TextStyle(fontSize = 39.sp)
                        )
                )
            ) {
                Column {
                    FrnkText(FrnkTextState.Title(text = "legacy title"))
                    FrnkText(FrnkTextState.TitleMedium(text = "legacy title medium"))
                    FrnkText(FrnkTextState.HeadlineSmall(text = "legacy headline"))
                    FrnkText(FrnkTextState.Body(text = "legacy body"))
                    FrnkText(FrnkTextState.BodyMedium(text = "legacy body medium"))
                    FrnkText(FrnkTextState.BodySmall(text = "legacy body small"))
                    FrnkText(FrnkTextState.Raw(text = "legacy raw", style = titleSmall))
                }
            }

            assertLegacyStyle("legacy title", 33.sp, FontWeight.SemiBold)
            assertLegacyStyle("legacy title medium", 34.sp, FontWeight.Medium)
            assertLegacyStyle("legacy headline", 35.sp, FontWeight.SemiBold)
            assertLegacyStyle("legacy body", 36.sp, FontWeight.Normal)
            assertLegacyStyle("legacy body medium", 37.sp, FontWeight.Normal)
            assertLegacyStyle("legacy body small", 38.sp, FontWeight.Normal)
            assertEquals(39.sp, textLayoutOf("legacy raw").layoutInput.style.fontSize)
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun singleLine_drawsOneLine_andTheDefaultWraps() =
        runComposeUiTest {
            val singleLine = "A long legacy sentence that cannot fit on one narrow line at all"
            val wrapping = "A second long legacy sentence that wraps when no single line is asked for"
            val brand = "A brand name that is long enough to need a line break here"
            setThemedContent {
                Column(modifier = Modifier.width(80.dp)) {
                    FrnkText(FrnkTextState.Title(text = singleLine, singleLine = true))
                    FrnkText(FrnkTextState.Title(text = wrapping))
                    FrnkText(FrnkTextState.AppName(annotated = AnnotatedString(brand)))
                }
            }

            assertEquals(1, textLayoutOf(singleLine).lineCount)
            assertTrue(textLayoutOf(wrapping).lineCount > 1)
            assertEquals(1, textLayoutOf(brand).lineCount)
        }

    @Test
    fun textAlign_isKeptFromTheState() =
        runComposeUiTest {
            setThemedContent {
                Column {
                    FrnkText(FrnkTextState.Body(text = "aligned end", textAlign = TextAlign.End))
                }
            }

            assertEquals(TextAlign.End, textLayoutOf("aligned end").layoutInput.style.textAlign)
        }

    @Test
    fun colorAlpha_replacesTheAmbientAlpha() =
        runComposeUiTest {
            setThemedContent {
                CompositionLocalProvider(LocalContentColor provides Color.Blue.copy(alpha = 0.4f)) {
                    Column {
                        FrnkText(FrnkTextState.Body(text = "alpha half", colorAlpha = 0.5f))
                        // Without a colorAlpha, a legacy state resets the ambient alpha to 1, as it always did.
                        FrnkText(FrnkTextState.Body(text = "alpha default"))
                    }
                }
            }

            // A Color stores its alpha in 8 bits, so 0.5f does not come back exactly.
            assertEquals(
                Color.Blue.copy(alpha = 0.5f).alpha,
                textLayoutOf("alpha half")
                    .layoutInput.style.color.alpha
            )
            assertEquals(
                1f,
                textLayoutOf("alpha default")
                    .layoutInput.style.color.alpha
            )
        }

    @Test
    fun colorToken_isStillUsed() =
        runComposeUiTest {
            setThemedContent(
                FrnkThemeConfig(
                    lightColorOverrides = mapOf(colorError to Color.Red),
                    darkColorOverrides = mapOf(colorError to Color.Red)
                )
            ) {
                FrnkText(FrnkTextState.Raw(text = "legacy colored", color = colorError))
            }

            assertEquals(Color.Red, textLayoutOf("legacy colored").layoutInput.style.color)
        }

    @Test
    fun appName_keepsItsSpans() =
        runComposeUiTest {
            val brand =
                buildAnnotatedString {
                    append("Frnk")
                    addStyle(SpanStyle(color = Color.Red), start = 0, end = 1)
                }
            setThemedContent { FrnkText(FrnkTextState.AppName(annotated = brand)) }

            val spans = textLayoutOf("Frnk").layoutInput.text.spanStyles
            assertTrue(spans.any { it.start == 0 && it.end == 1 && it.item.color == Color.Red })
        }

    @Test
    fun appName_isBoldAndCenteredByDefault() =
        runComposeUiTest {
            setThemedContent { FrnkText(FrnkTextState.AppName(annotated = AnnotatedString("legacy brand"))) }

            val style = textLayoutOf("legacy brand").layoutInput.style
            assertEquals(FontWeight.Bold, style.fontWeight)
            assertEquals(TextAlign.Center, style.textAlign)
        }

    @Test
    fun fontSize_overridesTheSizeOfTheStyle() =
        runComposeUiTest {
            setThemedContent(FrnkThemeConfig(textStyleOverrides = mapOf(bodyLarge to TextStyle(fontSize = 36.sp)))) {
                FrnkText(FrnkTextState.Body(text = "legacy sized", fontSize = 41.sp))
            }

            assertEquals(41.sp, textLayoutOf("legacy sized").layoutInput.style.fontSize)
        }

    @Test
    fun raw_inheritsTheAmbientStyle() =
        runComposeUiTest {
            setThemedContent {
                CompositionLocalProvider(LocalTextStyle provides TextStyle(fontSize = 27.sp, fontWeight = FontWeight.Black)) {
                    FrnkText(FrnkTextState.Raw(text = "legacy ambient"))
                }
            }

            val style = textLayoutOf("legacy ambient").layoutInput.style
            assertEquals(27.sp, style.fontSize)
            assertEquals(FontWeight.Black, style.fontWeight)
        }

    @Test
    fun enabledSkeleton_stillExposesTheText() =
        runComposeUiTest {
            setThemedContent {
                FrnkText(
                    state = FrnkTextState.Body(text = "legacy loading", skeleton = FrnkSkeleton(enabled = true)),
                    modifier = Modifier.testTag(SKELETON_TAG)
                )
            }

            // The skeleton only paints over the text, which keeps its place in the semantics tree.
            onNodeWithTag(SKELETON_TAG).assertTextEquals("legacy loading")
        }

    private fun ComposeUiTest.assertLegacyStyle(
        text: String,
        size: TextUnit,
        weight: FontWeight
    ) {
        val style = textLayoutOf(text).layoutInput.style
        assertEquals(size, style.fontSize, "font size of $text")
        assertEquals(weight, style.fontWeight, "font weight of $text")
        assertEquals(TextAlign.Start, style.textAlign, "alignment of $text")
    }
}