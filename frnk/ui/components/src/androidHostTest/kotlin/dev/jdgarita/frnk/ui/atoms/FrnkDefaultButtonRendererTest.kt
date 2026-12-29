package dev.jdgarita.frnk.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.composeunstyled.theme.ThemeToken
import dev.jdgarita.frnk.ui.contract.FrnkButtonEmphasis
import dev.jdgarita.frnk.ui.contract.FrnkButtonSize
import dev.jdgarita.frnk.ui.contract.FrnkButtonTone
import dev.jdgarita.frnk.ui.contract.FrnkComponents
import dev.jdgarita.frnk.ui.contract.FrnkTextRenderer
import dev.jdgarita.frnk.ui.contract.ProvideFrnkComponents
import dev.jdgarita.frnk.ui.theme.FrnkIconSource
import dev.jdgarita.frnk.ui.theme.FrnkThemeConfig
import dev.jdgarita.frnk.ui.theme.colorOnPrimary
import dev.jdgarita.frnk.ui.theme.colorOnSurface
import dev.jdgarita.frnk.ui.theme.colorOutline
import dev.jdgarita.frnk.ui.theme.colorPrimary
import dev.jdgarita.frnk.ui.theme.colorSurface
import dev.jdgarita.frnk.ui.theme.ext.resolve
import dev.jdgarita.frnk.ui.theme.opacityDisabled
import dev.jdgarita.frnk.ui.theme.sizeControlHeight
import dev.jdgarita.frnk.ui.theme.sizeTouchTarget
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val TAG = "default-button"
private const val PARENT_TAG = "default-button-parent"
private const val ICON_LABEL = "Icons"

/** Two 8-bit steps: the layer that fades and the blend over white each round once. */
private const val CHANNEL_TOLERANCE = 2.5f / 255f

/**
 * frnk's own drawing of [FrnkButtonState.Content]: the fade, the overridable sizes, the Compact touch area,
 * the outline, and the layout of its icons and label.
 *
 * A test that depends on the height of a label or on drawn pixels needs `GraphicsMode.NATIVE`. The LEGACY fonts
 * are taller than real ones and stretch a button past 48 dp.
 */
@OptIn(ExperimentalTestApi::class)
class FrnkDefaultButtonRendererTest : RobolectricComposeTest() {
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun disabledHigh_fadesItsFillLabelAndIconsAsOneLayer_andEnabledIsOpaque() =
        runComposeUiTest {
            val enabled = mutableStateOf(true)
            setThemedContent(paletteConfig()) {
                WhiteBackground { IconButtonUnderTest(enabled = enabled.value) }
            }

            val opaque = buttonPixels()
            opaque.boundsOf(Color.Blue)
            opaque.boundsOf(Color.Red, columns = labelColumns())
            val (leading, trailing) = iconCenterColors()
            assertColorEquals(Color.Red, leading, "enabled leading icon")
            assertColorEquals(Color.Red, trailing, "enabled trailing icon")

            runOnIdle { enabled.value = false }
            waitForIdle()

            assertOneFadedLayer(opaque, buttonPixels(), opacity = 0.4f)
            // Said again without the enabled capture: the red parts blend with the white behind the button, not with its fill.
            val fadedRed = Color.Red.copy(alpha = 0.4f).compositeOver(Color.White)
            buttonPixels().boundsOf(fadedRed, columns = labelColumns())
            val (disabledLeading, disabledTrailing) = iconCenterColors()
            assertColorEquals(fadedRed, disabledLeading, "disabled leading icon")
            assertColorEquals(fadedRed, disabledTrailing, "disabled trailing icon")
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun disabledMediumAndLow_fadeTheirLabelAndIcons() =
        runComposeUiTest {
            val emphasis = mutableStateOf(FrnkButtonEmphasis.Medium)
            val enabled = mutableStateOf(true)
            setThemedContent(paletteConfig()) {
                WhiteBackground { IconButtonUnderTest(enabled = enabled.value, emphasis = emphasis.value) }
            }

            listOf(FrnkButtonEmphasis.Medium, FrnkButtonEmphasis.Low).forEach { each ->
                runOnIdle {
                    emphasis.value = each
                    enabled.value = true
                }
                waitForIdle()
                val opaque = buttonPixels()
                opaque.boundsOf(Color.Blue, columns = labelColumns())

                runOnIdle { enabled.value = false }
                waitForIdle()

                assertOneFadedLayer(opaque, buttonPixels(), opacity = 0.4f)
            }
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun opacityDisabledOverride_takesEffect() =
        runComposeUiTest {
            val enabled = mutableStateOf(true)
            setThemedContent(paletteConfig(opacityOverrides = mapOf(opacityDisabled to 0.25f))) {
                WhiteBackground { IconButtonUnderTest(enabled = enabled.value) }
            }
            val opaque = buttonPixels()

            runOnIdle { enabled.value = false }
            waitForIdle()

            assertOneFadedLayer(opaque, buttonPixels(), opacity = 0.25f)
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun disabled_fadesALabelWhoseReplacedRendererIgnoresTheContentColor() =
        runComposeUiTest {
            val enabled = mutableStateOf(true)
            setThemedContent(paletteConfig()) {
                ProvideFrnkComponents(FrnkComponents(text = GreenTextRenderer)) {
                    WhiteBackground { IconButtonUnderTest(enabled = enabled.value) }
                }
            }
            val opaque = buttonPixels()
            opaque.boundsOf(Color.Green, columns = labelColumns())

            runOnIdle { enabled.value = false }
            waitForIdle()

            assertOneFadedLayer(opaque, buttonPixels(), opacity = 0.4f)
            buttonPixels().boundsOf(Color.Green.copy(alpha = 0.4f).compositeOver(Color.White), columns = labelColumns())
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun translucentContentColor_reachesTheIcons() =
        runComposeUiTest {
            val translucentRed = Color.Red.copy(alpha = 0.5f)
            setThemedContent(paletteConfig(onPrimary = translucentRed)) {
                WhiteBackground { IconButtonUnderTest(enabled = true) }
            }

            val (leading, trailing) = iconCenterColors()
            val expected = translucentRed.compositeOver(Color.Blue)
            assertColorEquals(expected, leading, "leading icon")
            assertColorEquals(expected, trailing, "trailing icon")
        }

    @Test
    fun sizeControlHeightOverride_takesEffect() =
        runComposeUiTest {
            setThemedContent(FrnkThemeConfig(sizeOverrides = mapOf(sizeControlHeight to 60.dp))) {
                FrnkButton(
                    state = FrnkButtonState.Content(text = "Tall"),
                    onClick = {},
                    modifier = Modifier.testTag(TAG)
                )
            }

            onNodeWithTag(TAG).assertHeightIsEqualTo(60.dp)
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun sizeTouchTargetOverride_takesEffect() =
        runComposeUiTest {
            setThemedContent(FrnkThemeConfig(sizeOverrides = mapOf(sizeTouchTarget to 56.dp))) {
                FrnkButton(
                    state = FrnkButtonState.Content(text = "Roomy"),
                    onClick = {},
                    modifier = Modifier.testTag(TAG)
                )
            }

            // Regular is 48 dp tall, so the 56 dp target adds 4 dp of clickable space above and below.
            onNodeWithTag(TAG).assertHeightIsEqualTo(56.dp)
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun compact_clickableNodeIs48dpTall() =
        runComposeUiTest {
            setThemedContent {
                FrnkButton(
                    state = FrnkButtonState.Content(text = "Compact", size = FrnkButtonSize.Compact),
                    onClick = {},
                    modifier = Modifier.testTag(TAG)
                )
            }

            // Compact draws 44 dp. A tap above it proves nothing, because Compose widens small touch areas.
            // boundsInRoot are the bounds of the clickable itself, not of the caller's modifier around it.
            val clickable = onNodeWithTag(TAG).assertHasClickAction().fetchSemanticsNode().boundsInRoot
            assertEquals(with(density) { 48.dp.toPx() }, clickable.height)
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun longLabel_wrapsCentered_andKeepsBothIconsBesideIt() =
        runComposeUiTest {
            val icon = testIcon()
            val label = "Long wrapping label for the button"
            var density: Density? = null
            setThemedContent {
                density = LocalDensity.current
                Box(modifier = Modifier.width(120.dp)) {
                    FrnkButton(
                        state =
                            FrnkButtonState.Content(
                                text = label,
                                leadingIcon = FrnkIconSource.Vector(icon),
                                trailingIcon = FrnkIconSource.Vector(icon)
                            ),
                        onClick = {},
                        modifier = Modifier.testTag(TAG)
                    )
                }
            }
            val px = checkNotNull(density)

            val layout = textLayoutOf(label)
            assertTrue(layout.lineCount > 1, "the label wraps onto several lines")
            assertEquals(TextAlign.Center, layout.layoutInput.style.textAlign)

            val button = onNodeWithTag(TAG).fetchSemanticsNode().boundsInRoot
            val text = onNodeWithText(label, ignoreCase = true, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            // Padding 16 dp, then an icon of 20 dp and an 8 dp gap, on each side of the text.
            val sideSpace = with(px) { (16 + 20 + 8).dp.toPx() }
            assertTrue(button.width <= with(px) { 120.dp.toPx() } + 1f, "the button stays within its 120 dp box")
            assertTrue(text.left >= button.left + sideSpace - 1f, "the leading icon and its gap keep their space")
            assertTrue(text.right <= button.right - sideSpace + 1f, "the trailing icon and its gap keep their space")
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun icons_are20dp_and8dpFromTheLabel() =
        runComposeUiTest {
            setThemedContent(paletteConfig()) {
                WhiteBackground { IconButtonUnderTest(enabled = true) }
            }
            val iconSize = with(density) { 20.dp.roundToPx() }
            val gap = with(density) { 8.dp.roundToPx() }

            val pixels = onNodeWithTag(TAG).captureToImage().toPixelMap()
            val label = labelBoundsInButton()
            // The label has the color of the icons, so look for each icon on its own side of the label.
            val leading = pixels.boundsOf(Color.Red, columns = 0 until label.left.roundToInt())
            val trailing = pixels.boundsOf(Color.Red, columns = label.right.roundToInt() until pixels.width)

            assertEquals(iconSize, leading.width.roundToInt(), "leading icon width")
            assertEquals(iconSize, leading.height.roundToInt(), "leading icon height")
            assertEquals(iconSize, trailing.width.roundToInt(), "trailing icon width")
            assertEquals(iconSize, trailing.height.roundToInt(), "trailing icon height")
            assertEquals(gap, (label.left - leading.right).roundToInt(), "gap between leading icon and label")
            assertEquals(gap, (trailing.left - label.right).roundToInt(), "gap between label and trailing icon")
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun compactFill_covers44dpOfIts48dpNode_andRegularFillCoversAll() =
        runComposeUiTest {
            val size = mutableStateOf(FrnkButtonSize.Compact)
            setThemedContent(paletteConfig()) {
                WhiteBackground {
                    FrnkButton(
                        state = FrnkButtonState.Content(text = "Fill", size = size.value),
                        onClick = {},
                        modifier = Modifier.testTag(TAG)
                    )
                }
            }

            onNodeWithTag(TAG).assertHeightIsEqualTo(48.dp)
            val compact = onNodeWithTag(TAG).captureToImage().toPixelMap().boundsOf(Color.Blue)
            assertEquals(with(density) { 2.dp.roundToPx() }, compact.top.roundToInt(), "top of the Compact fill")
            assertEquals(with(density) { 46.dp.roundToPx() }, compact.bottom.roundToInt(), "bottom of the Compact fill")

            runOnIdle { size.value = FrnkButtonSize.Regular }
            waitForIdle()

            onNodeWithTag(TAG).assertHeightIsEqualTo(48.dp)
            val regular = onNodeWithTag(TAG).captureToImage().toPixelMap().boundsOf(Color.Blue)
            assertEquals(0, regular.top.roundToInt(), "top of the Regular fill")
            assertEquals(with(density) { 48.dp.roundToPx() }, regular.bottom.roundToInt(), "bottom of the Regular fill")
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun horizontallyScrollingParent_keepsTheWidthOfAButtonWithIcons() =
        runComposeUiTest {
            val scrolling = mutableStateOf(false)
            setThemedContent {
                val scroll = rememberScrollState()
                Row(modifier = if (scrolling.value) Modifier.horizontalScroll(scroll) else Modifier) {
                    IconButtonUnderTest(enabled = true)
                }
            }
            val bounded = onNodeWithTag(TAG).fetchSemanticsNode().size

            runOnIdle { scrolling.value = true }
            waitForIdle()

            assertEquals(bounded, onNodeWithTag(TAG).fetchSemanticsNode().size)
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun rightToLeft_putsTheLeadingIconOnTheRight() =
        runComposeUiTest {
            setThemedContent(paletteConfig()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    WhiteBackground {
                        IconButtonUnderTest(enabled = true, trailingIcon = solidIcon(height = 12f))
                    }
                }
            }
            val iconSize = with(density) { 20.dp.roundToPx() }
            val gap = with(density) { 8.dp.roundToPx() }

            val pixels = onNodeWithTag(TAG).captureToImage().toPixelMap()
            val label = labelBoundsInButton()
            val left = pixels.boundsOf(Color.Red, columns = 0 until label.left.roundToInt())
            val right = pixels.boundsOf(Color.Red, columns = label.right.roundToInt() until pixels.width)

            // The trailing icon fills only the top half of its box, which tells the two apart.
            assertEquals(iconSize, right.height.roundToInt(), "height of the icon on the right")
            assertEquals(iconSize / 2, left.height.roundToInt(), "height of the icon on the left")
            assertEquals(gap, (right.left - label.right).roundToInt(), "gap between label and leading icon")
            assertEquals(gap, (label.left - left.right).roundToInt(), "gap between trailing icon and label")
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun largerButton_centersItsContent() =
        runComposeUiTest {
            setThemedContent(paletteConfig()) {
                WhiteBackground { IconButtonUnderTest(enabled = true, modifier = Modifier.size(240.dp, 100.dp)) }
            }

            val pixels = onNodeWithTag(TAG).captureToImage().toPixelMap()
            val label = labelBoundsInButton()
            val leading = pixels.boundsOf(Color.Red, columns = 0 until label.left.roundToInt())
            val trailing = pixels.boundsOf(Color.Red, columns = label.right.roundToInt() until pixels.width)

            assertEquals(leading.left, pixels.width - trailing.right, 1f, "space on both sides")
            assertEquals(pixels.height / 2f, leading.center.y, 1f, "middle of the leading icon")
            assertEquals(pixels.height / 2f, label.center.y, 1f, "middle of the label")
            assertEquals(pixels.height / 2f, trailing.center.y, 1f, "middle of the trailing icon")
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun intrinsicWidthParent_isAsWideAsTheContentNeeds() =
        runComposeUiTest {
            val parent = mutableStateOf<Modifier>(Modifier)
            setThemedContent {
                Column(modifier = parent.value) {
                    IconButtonUnderTest(enabled = true, label = "Two words")
                }
            }
            val natural = onNodeWithTag(TAG).fetchSemanticsNode().size

            runOnIdle { parent.value = Modifier.width(IntrinsicSize.Max) }
            waitForIdle()
            assertEquals(natural, onNodeWithTag(TAG).fetchSemanticsNode().size, "size in IntrinsicSize.Max")

            runOnIdle { parent.value = Modifier.width(IntrinsicSize.Min) }
            waitForIdle()
            // The narrowest button breaks the label between its words, never inside one.
            assertTrue(onNodeWithTag(TAG).fetchSemanticsNode().size.width < natural.width)
            assertEquals(2, textLayoutOf("Two words").lineCount, "lines in IntrinsicSize.Min")
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun intrinsicHeightParent_isAsTallAsTheWrappedLabel() =
        runComposeUiTest {
            val parent = mutableStateOf<Modifier>(Modifier)
            setThemedContent {
                Row(modifier = Modifier.width(160.dp).then(parent.value).testTag(PARENT_TAG)) {
                    IconButtonUnderTest(enabled = true, label = "Long wrapping label for the button")
                }
            }
            val natural = onNodeWithTag(PARENT_TAG).fetchSemanticsNode().size
            assertTrue(natural.height > with(density) { 48.dp.roundToPx() }, "the label wraps")

            listOf(IntrinsicSize.Min, IntrinsicSize.Max).forEach { intrinsicSize ->
                runOnIdle { parent.value = Modifier.height(intrinsicSize) }
                waitForIdle()
                assertEquals(natural, onNodeWithTag(PARENT_TAG).fetchSemanticsNode().size, "size in $intrinsicSize")
            }
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun mediumOutline_hasTheToneColor_andFadesWhenDisabled() =
        runComposeUiTest {
            val tone = mutableStateOf(FrnkButtonTone.Accent)
            val enabled = mutableStateOf(true)
            setThemedContent(paletteConfig()) {
                WhiteBackground {
                    FrnkButton(
                        state =
                            FrnkButtonState.Content(
                                text = "Outline",
                                emphasis = FrnkButtonEmphasis.Medium,
                                tone = tone.value,
                                enabled = enabled.value
                            ),
                        onClick = {},
                        modifier = Modifier.testTag(TAG)
                    )
                }
            }

            // Neutral has an outline color of its own. The other tones draw it in the color of the label.
            listOf(FrnkButtonTone.Accent to Color.Blue, FrnkButtonTone.Neutral to Color.Green).forEach { (each, color) ->
                listOf(true to color, false to color.copy(alpha = 0.4f).compositeOver(Color.White))
                    .forEach { (isEnabled, outline) ->
                        runOnIdle {
                            tone.value = each
                            enabled.value = isEnabled
                        }
                        waitForIdle()

                        val pixels = onNodeWithTag(TAG).captureToImage().toPixelMap()
                        val y = pixels.height / 2
                        val inside = with(density) { 4.dp.roundToPx() }
                        assertColorEquals(outline, pixels[0, y], "$each outline, enabled = $isEnabled")
                        assertColorEquals(Color.White, pixels[inside, y], "$each inside, enabled = $isEnabled")
                    }
            }
        }

    @Test
    fun label_hasTheOnColorInHigh_andTheToneColorInMediumAndLow() =
        runComposeUiTest {
            val expected =
                mapOf(
                    (FrnkButtonEmphasis.High to FrnkButtonTone.Accent) to Color.Red,
                    (FrnkButtonEmphasis.Medium to FrnkButtonTone.Accent) to Color.Blue,
                    (FrnkButtonEmphasis.Low to FrnkButtonTone.Accent) to Color.Blue,
                    (FrnkButtonEmphasis.High to FrnkButtonTone.Neutral) to Color.Yellow,
                    (FrnkButtonEmphasis.Medium to FrnkButtonTone.Neutral) to Color.Magenta,
                    (FrnkButtonEmphasis.Low to FrnkButtonTone.Neutral) to Color.Magenta
                )
            setThemedContent(paletteConfig()) {
                Column {
                    expected.keys.forEach { (emphasis, tone) ->
                        FrnkButton(
                            state = FrnkButtonState.Content(text = "$emphasis $tone", emphasis = emphasis, tone = tone),
                            onClick = {}
                        )
                    }
                }
            }

            assertEquals(
                expected,
                expected.keys.associateWith { (emphasis, tone) -> labelColorOf("$emphasis $tone") }
            )
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun low_drawsNoFillAndNoOutline() =
        runComposeUiTest {
            setThemedContent(paletteConfig()) {
                WhiteBackground {
                    FrnkButton(
                        state = FrnkButtonState.Content(text = ICON_LABEL, emphasis = FrnkButtonEmphasis.Low),
                        onClick = {},
                        modifier = Modifier.testTag(TAG)
                    )
                }
            }

            val pixels = onNodeWithTag(TAG).captureToImage().toPixelMap()
            // One pixel of room for the smoothed edges of the glyphs.
            val label = labelBoundsInButton().inflate(1f)
            for (x in 0 until pixels.width) {
                for (y in 0 until pixels.height) {
                    val inLabel = x + 1f > label.left && x < label.right && y + 1f > label.top && y < label.bottom
                    if (!inLabel) assertColorEquals(Color.White, pixels[x, y], "pixel $x, $y around the label")
                }
            }
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun buttonNarrowerThanItsIcons_doesNotCrash() =
        runComposeUiTest {
            val width = mutableStateOf(48.dp)
            setThemedContent {
                IconButtonUnderTest(enabled = true, modifier = Modifier.width(width.value))
            }
            onNodeWithTag(TAG).assertWidthIsEqualTo(48.dp)

            runOnIdle { width.value = 0.dp }
            waitForIdle()

            onNodeWithTag(TAG).assertWidthIsEqualTo(0.dp)
        }

    private fun ComposeUiTest.labelColorOf(text: String): Color =
        textLayoutOf(text)
            .layoutInput
            .style
            .color

    @Composable
    private fun WhiteBackground(content: @Composable () -> Unit) {
        Box(modifier = Modifier.background(Color.White)) { content() }
    }

    /** A button with a solid square icon on each side of its label. */
    @Composable
    private fun IconButtonUnderTest(
        enabled: Boolean,
        modifier: Modifier = Modifier,
        label: String = ICON_LABEL,
        trailingIcon: ImageVector = solidIcon(),
        emphasis: FrnkButtonEmphasis = FrnkButtonEmphasis.High
    ) {
        FrnkButton(
            state =
                FrnkButtonState.Content(
                    text = label,
                    emphasis = emphasis,
                    enabled = enabled,
                    leadingIcon = FrnkIconSource.Vector(solidIcon()),
                    trailingIcon = FrnkIconSource.Vector(trailingIcon)
                ),
            onClick = {},
            modifier = modifier.testTag(TAG)
        )
    }

    private fun ComposeUiTest.buttonPixels(): PixelMap = onNodeWithTag(TAG).captureToImage().toPixelMap()

    private fun ComposeUiTest.labelColumns(): IntRange = labelBoundsInButton().let { it.left.roundToInt() until it.right.roundToInt() }

    /** Every pixel of [faded] is the same pixel of [opaque] at [opacity] over the white behind the button. */
    private fun assertOneFadedLayer(
        opaque: PixelMap,
        faded: PixelMap,
        opacity: Float
    ) {
        assertEquals(opaque.width to opaque.height, faded.width to faded.height, "size of the button")
        for (x in 0 until opaque.width) {
            for (y in 0 until opaque.height) {
                val expected = opaque[x, y].copy(alpha = opacity).compositeOver(Color.White)
                assertColorEquals(expected, faded[x, y], "pixel $x, $y at opacity $opacity")
            }
        }
    }

    /** The bounds of the label inside the button, in the coordinates of a capture of the button. */
    private fun ComposeUiTest.labelBoundsInButton(): Rect {
        val button = onNodeWithTag(TAG).fetchSemanticsNode().boundsInRoot
        val label = onNodeWithText(ICON_LABEL, ignoreCase = true, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        return label.translate(-button.topLeft)
    }

    /** The drawn colors in the middle of the leading and the trailing icon: past the 8 dp gap, half of 20 dp in. */
    private fun ComposeUiTest.iconCenterColors(): Pair<Color, Color> {
        val pixels = onNodeWithTag(TAG).captureToImage().toPixelMap()
        val label = labelBoundsInButton()
        val distance = with(density) { 18.dp.toPx() }
        val y = pixels.height / 2
        return pixels[(label.left - distance).roundToInt(), y] to pixels[(label.right + distance).roundToInt(), y]
    }

    /** The smallest rectangle that holds every pixel of [color] within [columns]. */
    private fun PixelMap.boundsOf(
        color: Color,
        columns: IntRange = 0 until width
    ): Rect {
        val matches =
            columns.flatMap { x ->
                (0 until height).filter { y -> this[x, y].isCloseTo(color) }.map { y -> x to y }
            }
        assertTrue(matches.isNotEmpty(), "no pixel of $color in columns $columns")
        return Rect(
            left = matches.minOf { it.first }.toFloat(),
            top = matches.minOf { it.second }.toFloat(),
            right = matches.maxOf { it.first } + 1f,
            bottom = matches.maxOf { it.second } + 1f
        )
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

    /**
     * A config where every color a button uses is different, the same in light and dark. Accent is a blue fill
     * with a red label. Neutral is a magenta fill with a yellow label and a green outline.
     */
    private fun paletteConfig(
        opacityOverrides: Map<ThemeToken<Float>, Float> = emptyMap(),
        onPrimary: Color = Color.Red
    ): FrnkThemeConfig {
        val palette =
            mapOf(
                colorPrimary to Color.Blue,
                colorOnPrimary to onPrimary,
                colorOnSurface to Color.Magenta,
                colorSurface to Color.Yellow,
                colorOutline to Color.Green
            )
        return FrnkThemeConfig(
            lightColorOverrides = palette,
            darkColorOverrides = palette,
            opacityOverrides = opacityOverrides
        )
    }

    private fun testIcon(): ImageVector = iconBuilder().build()

    /** An icon that fills the top [height] of its 24 units, so every pixel there has the tint color. */
    private fun solidIcon(height: Float = 24f): ImageVector =
        iconBuilder()
            .path(fill = SolidColor(Color.Black)) {
                moveTo(0f, 0f)
                horizontalLineTo(24f)
                verticalLineTo(height)
                horizontalLineTo(0f)
                close()
            }.build()

    private fun iconBuilder(): ImageVector.Builder =
        ImageVector.Builder(
            name = "test-icon",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        )
}

/** Draws every text in green, whatever the content color is, as a host's own renderer may. */
private object GreenTextRenderer : FrnkTextRenderer {
    @Composable
    override fun Render(
        state: FrnkTextState,
        modifier: Modifier
    ) {
        if (state is FrnkTextState.Content) {
            BasicText(text = state.content.resolve(), modifier = modifier, style = TextStyle(color = Color.Green))
        }
    }
}