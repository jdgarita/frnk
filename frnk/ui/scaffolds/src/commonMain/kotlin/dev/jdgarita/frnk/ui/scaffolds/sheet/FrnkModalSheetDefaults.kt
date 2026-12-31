package dev.jdgarita.frnk.ui.scaffolds.sheet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import com.composeunstyled.theme.Theme
import dev.jdgarita.frnk.ui.theme.iconSizeMd
import dev.jdgarita.frnk.ui.theme.iconSizes
import dev.jdgarita.frnk.ui.theme.sizeTouchTarget
import dev.jdgarita.frnk.ui.theme.sizes
import dev.jdgarita.frnk.ui.theme.spacing
import dev.jdgarita.frnk.ui.theme.spacingMd
import dev.jdgarita.frnk.ui.theme.spacingModalGutter
import dev.jdgarita.frnk.ui.theme.spacingXs
import dev.jdgarita.frnk.ui.tokens.FrnkSize
import dev.jdgarita.frnk.ui.tokens.FrnkSpacing

/** Geometry shared by [FrnkModalSheet], its surface and [FrnkSheetHeader]. */
object FrnkModalSheetDefaults {
    /**
     * Widest any modal sheet gets. Below it a sheet spans the window edge to edge, which is every
     * phone; above it — tablets, and a phone-sized window is never this wide — the sheet holds this
     * measure centered so its content keeps phone proportions rather than stretching. Material's
     * bottom sheets cap at the same width, so a sheet sits where a tablet user already expects one.
     */
    val MaxWidth: Dp = 640.dp

    /**
     * What the sheet's surface adds around its content, top and bottom: the drag indicator's row
     * above it and the spacer under it. A content-height sheet's full height is its content's plus
     * this — what a caller measuring its content needs to know how much of the window the sheet takes.
     */
    val ChromeHeight: Dp
        @Composable get() = Theme[spacing][spacingMd] + IndicatorHeight + Theme[spacing][spacingXs] + Theme[spacing][spacingMd]

    /**
     * Every modal sheet's horizontal gutter. One value for the header and the body alike, so a
     * sheet's title, its controls and its ✕ all share one content edge ([CloseInsetEnd] is derived
     * from it).
     */
    val Gutter: Dp
        @Composable get() = Theme[spacing][spacingModalGutter]

    /**
     * How big the ✕'s square box is: the touch target, or the glyph and the padding around it when that
     * is more. It resolves the tokens the way `FrnkIconButton` does, 48dp by default.
     */
    internal val CloseBoxSize: Dp
        @Composable get() = max(Theme[sizes][sizeTouchTarget], Theme[iconSizes][iconSizeMd] + CloseGlyphPadding * 2)

    /**
     * How far the ✕'s box sits under the sheet's top edge, `spacingMd` by default. Its glyph is then
     * centred 40dp down — level with the eyebrow or headline a [FrnkSheetHeader] puts first — while the
     * box clears the grabber's row entirely on the side, so the two never contend for a touch. A box
     * bigger than the default touch target starts higher by half the difference, so the glyph's centre
     * stays put. Never below 0: past that the box stays inside the sheet and the glyph moves down.
     */
    internal val CloseInsetTop: Dp
        @Composable get() = (Theme[spacing][spacingMd] - (CloseBoxSize - FrnkSize.touchTarget) / 2).coerceAtLeast(0.dp)

    /**
     * How far the ✕'s box sits in from the sheet's end edge: the box overhangs the gutter so its
     * glyph, not its hit box, ends on the content edge. That is the [Gutter] less the room the box
     * leaves beside the glyph ([CloseGlyphInset]), and never below 0.
     */
    internal val CloseInsetEnd: Dp
        @Composable get() = (Gutter - CloseGlyphInset).coerceAtLeast(0.dp)

    /** The room between the edge of the ✕'s box and its centred glyph, 12dp by default. */
    private val CloseGlyphInset: Dp
        @Composable get() = (CloseBoxSize - Theme[iconSizes][iconSizeMd]) / 2

    /** The least a `FrnkIconButton` keeps around its glyph: its default `contentPadding`, which no token moves. */
    private val CloseGlyphPadding: Dp = FrnkSpacing.sm

    /** The drag indicator's height; its width is fixed at 32dp. */
    internal val IndicatorHeight: Dp = 4.dp
}

/**
 * Whether the hosting [FrnkModalSheet] has come to rest at its shown detent — false while it is
 * still sliding up (and again once it starts to leave or is dragged). Content that plays an
 * entrance of its own waits on this, so the sheet's slide and the content's motion never run at
 * once. `true` outside any sheet, so a preview or a screen plays straight away. Non-static: it
 * flips twice per presentation, and only its readers should pay for that.
 */
val LocalFrnkModalSheetSettled: ProvidableCompositionLocal<Boolean> = compositionLocalOf { true }