@file:Suppress("DEPRECATION")

package dev.jdgarita.frnk.ui.atoms

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import com.composeunstyled.theme.ThemeToken
import dev.jdgarita.frnk.ui.contract.FrnkTextRole
import dev.jdgarita.frnk.ui.contract.FrnkTextTone
import dev.jdgarita.frnk.ui.contract.LocalFrnkComponents
import dev.jdgarita.frnk.ui.theme.FrnkStringSource
import dev.jdgarita.frnk.ui.theme.bodyLarge
import dev.jdgarita.frnk.ui.theme.bodyMedium
import dev.jdgarita.frnk.ui.theme.bodySmall
import dev.jdgarita.frnk.ui.theme.headlineSmall
import dev.jdgarita.frnk.ui.theme.titleLarge
import dev.jdgarita.frnk.ui.theme.titleMedium

private const val LOOK_ARGUMENTS_DROPPED =
    "The quick fix keeps only the text and textAlign: pass a tone for a color, and maxLines = 1 for singleLine. " +
        "Where skeleton was passed, use FrnkTextState.Skeleton while the text loads, or the placeholder string shows."

/**
 * The default loading-skeleton configuration shared by the `skeleton` parameter of every
 * [FrnkTextState.Legacy] state.
 */
@Deprecated("Only the deprecated text states use it. Use FrnkTextState.Skeleton while the text loads.")
val FrnkTextDefaultSkeleton: FrnkSkeleton = FrnkSkeleton()

/**
 * View state for [FrnkText]: [Content] says what the text is for, and [Skeleton] is its loading
 * placeholder. The registered text renderer decides how both look.
 *
 * The [Legacy] states name a look instead of a meaning. They are deprecated, are drawn as before, and
 * never reach the registered renderer.
 */
@Immutable
sealed interface FrnkTextState {
    /**
     * Text to draw. [content] resolves against the theme when it is drawn, so a ViewModel can author it
     * without composition. The secondary constructor takes a plain `String`.
     *
     * @property role what the text is for. It picks the style and the letter case.
     * @property tone what the color says. [FrnkTextTone.Inherit] keeps the ambient content color.
     * @property textAlign [TextAlign.Unspecified] keeps the alignment of the style.
     */
    @Immutable
    data class Content(
        val content: FrnkStringSource,
        val role: FrnkTextRole,
        val tone: FrnkTextTone = FrnkTextTone.Inherit,
        val textAlign: TextAlign = TextAlign.Unspecified,
        val maxLines: Int = Int.MAX_VALUE,
        val overflow: TextOverflow = TextOverflow.Clip
    ) : FrnkTextState {
        constructor(
            text: String,
            role: FrnkTextRole,
            tone: FrnkTextTone = FrnkTextTone.Inherit,
            textAlign: TextAlign = TextAlign.Unspecified,
            maxLines: Int = Int.MAX_VALUE,
            overflow: TextOverflow = TextOverflow.Clip
        ) : this(FrnkStringSource.Raw(text), role, tone, textAlign, maxLines, overflow)
    }

    /** Loading placeholder: a single bar that exposes no text. */
    data object Skeleton : FrnkTextState

    /**
     * The styling fields shared by the states that existed before [Content].
     *
     * State shape — **Category B** (`sealed class` of shared-field variants): the variants share stored
     * `open val` styling fields, which a sealed *interface* can't model. See the component-state taxonomy in
     * `docs/HOST_INTEGRATION.md` §9.
     */
    @Deprecated("Use FrnkTextState.Content, which takes a role and a tone.")
    @Immutable
    sealed class Legacy(
        open val color: ThemeToken<Color>? = null,
        open val colorAlpha: Float = 1f,
        open val fontSize: TextUnit = TextUnit.Unspecified,
        open val textAlign: TextAlign = TextAlign.Unspecified,
        open val singleLine: Boolean = false,
        open val fontWeight: FontWeight? = null,
        open val style: ThemeToken<TextStyle>? = null,
        open val skeleton: FrnkSkeleton = FrnkTextDefaultSkeleton
    ) : FrnkTextState

    /**
     * Text whose copy comes from a [FrnkStringSource] (token / raw / composite), resolved against the
     * theme at render time — so a ViewModel can author text without composition. Every semantic variant
     * below is a [Resolvable]; [AppName] is the one exception (it carries an [AnnotatedString] for
     * per-character brand styling, which a plain `String` can't represent). Each variant also offers a
     * `String` secondary constructor that wraps the literal in [FrnkStringSource.Raw], so the common
     * `FrnkTextState.Title(text = "…")` call site stays unchanged.
     */
    @Deprecated("Use FrnkTextState.Content, which takes a role and a tone.")
    @Immutable
    sealed class Resolvable(
        open val content: FrnkStringSource,
        color: ThemeToken<Color>?,
        colorAlpha: Float,
        fontSize: TextUnit,
        textAlign: TextAlign,
        singleLine: Boolean,
        fontWeight: FontWeight?,
        style: ThemeToken<TextStyle>?,
        skeleton: FrnkSkeleton
    ) : Legacy(color, colorAlpha, fontSize, textAlign, singleLine, fontWeight, style, skeleton)

    /** Inherits from ambient `LocalTextStyle` / `LocalContentColor` unless overridden. */
    @Deprecated(
        "Use FrnkTextState.Content with the role that says what the text is for, or with FrnkTextRole.Inherit to " +
            "keep the ambient style. A color becomes a tone."
    )
    data class Raw(
        override val content: FrnkStringSource,
        override val color: ThemeToken<Color>? = null,
        override val colorAlpha: Float = 1f,
        override val fontSize: TextUnit = TextUnit.Unspecified,
        override val textAlign: TextAlign = TextAlign.Unspecified,
        override val singleLine: Boolean = false,
        override val fontWeight: FontWeight? = null,
        override val style: ThemeToken<TextStyle>? = null,
        override val skeleton: FrnkSkeleton = FrnkTextDefaultSkeleton
    ) : Resolvable(content, color, colorAlpha, fontSize, textAlign, singleLine, fontWeight, style, skeleton) {
        constructor(
            text: String,
            color: ThemeToken<Color>? = null,
            colorAlpha: Float = 1f,
            fontSize: TextUnit = TextUnit.Unspecified,
            textAlign: TextAlign = TextAlign.Unspecified,
            singleLine: Boolean = false,
            fontWeight: FontWeight? = null,
            style: ThemeToken<TextStyle>? = null,
            skeleton: FrnkSkeleton = FrnkTextDefaultSkeleton
        ) : this(FrnkStringSource.Raw(text), color, colorAlpha, fontSize, textAlign, singleLine, fontWeight, style, skeleton)
    }

    @Deprecated("Use FrnkTextState.Content with the Title role. A color becomes a tone.")
    data class Title
        @Deprecated(
            message = "Use FrnkTextState.Content with the Title role. " + LOOK_ARGUMENTS_DROPPED,
            replaceWith =
                ReplaceWith(
                    "FrnkTextState.Content(content = content, role = FrnkTextRole.Title, textAlign = textAlign)",
                    "dev.jdgarita.frnk.ui.contract.FrnkTextRole"
                )
        )
        constructor(
            override val content: FrnkStringSource,
            override val textAlign: TextAlign = TextAlign.Start,
            override val style: ThemeToken<TextStyle>? = titleLarge,
            override val color: ThemeToken<Color>? = null,
            override val colorAlpha: Float = 1f,
            override val fontSize: TextUnit = TextUnit.Unspecified,
            override val singleLine: Boolean = false,
            override val fontWeight: FontWeight = FontWeight.SemiBold,
            override val skeleton: FrnkSkeleton = FrnkTextDefaultSkeleton
        ) : Resolvable(content, color, colorAlpha, fontSize, textAlign, singleLine, fontWeight, style, skeleton) {
            @Deprecated(
                message = "Use FrnkTextState.Content with the Title role. " + LOOK_ARGUMENTS_DROPPED,
                replaceWith =
                    ReplaceWith(
                        "FrnkTextState.Content(text = text, role = FrnkTextRole.Title, textAlign = textAlign)",
                        "dev.jdgarita.frnk.ui.contract.FrnkTextRole"
                    )
            )
            constructor(
                text: String,
                textAlign: TextAlign = TextAlign.Start,
                style: ThemeToken<TextStyle>? = titleLarge,
                color: ThemeToken<Color>? = null,
                colorAlpha: Float = 1f,
                fontSize: TextUnit = TextUnit.Unspecified,
                singleLine: Boolean = false,
                fontWeight: FontWeight = FontWeight.SemiBold,
                skeleton: FrnkSkeleton = FrnkTextDefaultSkeleton
            ) : this(FrnkStringSource.Raw(text), textAlign, style, color, colorAlpha, fontSize, singleLine, fontWeight, skeleton)
        }

    @Deprecated("Use FrnkTextState.Content with the CardTitle, RowTitle or Metric role. A color becomes a tone.")
    data class TitleMedium
        @Deprecated(
            message = "Use FrnkTextState.Content with the CardTitle, RowTitle or Metric role. " + LOOK_ARGUMENTS_DROPPED,
            replaceWith =
                ReplaceWith(
                    "FrnkTextState.Content(content = content, role = FrnkTextRole.CardTitle, textAlign = textAlign)",
                    "dev.jdgarita.frnk.ui.contract.FrnkTextRole"
                )
        )
        constructor(
            override val content: FrnkStringSource,
            override val textAlign: TextAlign = TextAlign.Start,
            override val style: ThemeToken<TextStyle>? = titleMedium,
            override val color: ThemeToken<Color>? = null,
            override val colorAlpha: Float = 1f,
            override val fontSize: TextUnit = TextUnit.Unspecified,
            override val singleLine: Boolean = false,
            override val fontWeight: FontWeight = FontWeight.Medium,
            override val skeleton: FrnkSkeleton = FrnkTextDefaultSkeleton
        ) : Resolvable(content, color, colorAlpha, fontSize, textAlign, singleLine, fontWeight, style, skeleton) {
            @Deprecated(
                message = "Use FrnkTextState.Content with the CardTitle, RowTitle or Metric role. " + LOOK_ARGUMENTS_DROPPED,
                replaceWith =
                    ReplaceWith(
                        "FrnkTextState.Content(text = text, role = FrnkTextRole.CardTitle, textAlign = textAlign)",
                        "dev.jdgarita.frnk.ui.contract.FrnkTextRole"
                    )
            )
            constructor(
                text: String,
                textAlign: TextAlign = TextAlign.Start,
                style: ThemeToken<TextStyle>? = titleMedium,
                color: ThemeToken<Color>? = null,
                colorAlpha: Float = 1f,
                fontSize: TextUnit = TextUnit.Unspecified,
                singleLine: Boolean = false,
                fontWeight: FontWeight = FontWeight.Medium,
                skeleton: FrnkSkeleton = FrnkTextDefaultSkeleton
            ) : this(FrnkStringSource.Raw(text), textAlign, style, color, colorAlpha, fontSize, singleLine, fontWeight, skeleton)
        }

    @Deprecated("Use FrnkTextState.Content with the ModalTitle role. A color becomes a tone.")
    data class HeadlineSmall
        @Deprecated(
            message = "Use FrnkTextState.Content with the ModalTitle role. " + LOOK_ARGUMENTS_DROPPED,
            replaceWith =
                ReplaceWith(
                    "FrnkTextState.Content(content = content, role = FrnkTextRole.ModalTitle, textAlign = textAlign)",
                    "dev.jdgarita.frnk.ui.contract.FrnkTextRole"
                )
        )
        constructor(
            override val content: FrnkStringSource,
            override val textAlign: TextAlign = TextAlign.Start,
            override val style: ThemeToken<TextStyle>? = headlineSmall,
            override val color: ThemeToken<Color>? = null,
            override val colorAlpha: Float = 1f,
            override val fontSize: TextUnit = TextUnit.Unspecified,
            override val singleLine: Boolean = false,
            override val fontWeight: FontWeight = FontWeight.SemiBold,
            override val skeleton: FrnkSkeleton = FrnkTextDefaultSkeleton
        ) : Resolvable(content, color, colorAlpha, fontSize, textAlign, singleLine, fontWeight, style, skeleton) {
            @Deprecated(
                message = "Use FrnkTextState.Content with the ModalTitle role. " + LOOK_ARGUMENTS_DROPPED,
                replaceWith =
                    ReplaceWith(
                        "FrnkTextState.Content(text = text, role = FrnkTextRole.ModalTitle, textAlign = textAlign)",
                        "dev.jdgarita.frnk.ui.contract.FrnkTextRole"
                    )
            )
            constructor(
                text: String,
                textAlign: TextAlign = TextAlign.Start,
                style: ThemeToken<TextStyle>? = headlineSmall,
                color: ThemeToken<Color>? = null,
                colorAlpha: Float = 1f,
                fontSize: TextUnit = TextUnit.Unspecified,
                singleLine: Boolean = false,
                fontWeight: FontWeight = FontWeight.SemiBold,
                skeleton: FrnkSkeleton = FrnkTextDefaultSkeleton
            ) : this(FrnkStringSource.Raw(text), textAlign, style, color, colorAlpha, fontSize, singleLine, fontWeight, skeleton)
        }

    @Deprecated("Use FrnkTextState.Content with the Body role. A color becomes a tone.")
    data class Body
        @Deprecated(
            message = "Use FrnkTextState.Content with the Body role. " + LOOK_ARGUMENTS_DROPPED,
            replaceWith =
                ReplaceWith(
                    "FrnkTextState.Content(content = content, role = FrnkTextRole.Body, textAlign = textAlign)",
                    "dev.jdgarita.frnk.ui.contract.FrnkTextRole"
                )
        )
        constructor(
            override val content: FrnkStringSource,
            override val textAlign: TextAlign = TextAlign.Start,
            override val style: ThemeToken<TextStyle>? = bodyLarge,
            override val color: ThemeToken<Color>? = null,
            override val colorAlpha: Float = 1f,
            override val fontSize: TextUnit = TextUnit.Unspecified,
            override val singleLine: Boolean = false,
            override val fontWeight: FontWeight = FontWeight.Normal,
            override val skeleton: FrnkSkeleton = FrnkTextDefaultSkeleton
        ) : Resolvable(content, color, colorAlpha, fontSize, textAlign, singleLine, fontWeight, style, skeleton) {
            @Deprecated(
                message = "Use FrnkTextState.Content with the Body role. " + LOOK_ARGUMENTS_DROPPED,
                replaceWith =
                    ReplaceWith(
                        "FrnkTextState.Content(text = text, role = FrnkTextRole.Body, textAlign = textAlign)",
                        "dev.jdgarita.frnk.ui.contract.FrnkTextRole"
                    )
            )
            constructor(
                text: String,
                textAlign: TextAlign = TextAlign.Start,
                style: ThemeToken<TextStyle>? = bodyLarge,
                color: ThemeToken<Color>? = null,
                colorAlpha: Float = 1f,
                fontSize: TextUnit = TextUnit.Unspecified,
                singleLine: Boolean = false,
                fontWeight: FontWeight = FontWeight.Normal,
                skeleton: FrnkSkeleton = FrnkTextDefaultSkeleton
            ) : this(FrnkStringSource.Raw(text), textAlign, style, color, colorAlpha, fontSize, singleLine, fontWeight, skeleton)
        }

    @Deprecated("Use FrnkTextState.Content with the BodySecondary role. A color becomes a tone.")
    data class BodyMedium
        @Deprecated(
            message = "Use FrnkTextState.Content with the BodySecondary role. " + LOOK_ARGUMENTS_DROPPED,
            replaceWith =
                ReplaceWith(
                    "FrnkTextState.Content(content = content, role = FrnkTextRole.BodySecondary, textAlign = textAlign)",
                    "dev.jdgarita.frnk.ui.contract.FrnkTextRole"
                )
        )
        constructor(
            override val content: FrnkStringSource,
            override val textAlign: TextAlign = TextAlign.Start,
            override val style: ThemeToken<TextStyle>? = bodyMedium,
            override val color: ThemeToken<Color>? = null,
            override val colorAlpha: Float = 1f,
            override val fontSize: TextUnit = TextUnit.Unspecified,
            override val singleLine: Boolean = false,
            override val fontWeight: FontWeight = FontWeight.Normal,
            override val skeleton: FrnkSkeleton = FrnkTextDefaultSkeleton
        ) : Resolvable(content, color, colorAlpha, fontSize, textAlign, singleLine, fontWeight, style, skeleton) {
            @Deprecated(
                message = "Use FrnkTextState.Content with the BodySecondary role. " + LOOK_ARGUMENTS_DROPPED,
                replaceWith =
                    ReplaceWith(
                        "FrnkTextState.Content(text = text, role = FrnkTextRole.BodySecondary, textAlign = textAlign)",
                        "dev.jdgarita.frnk.ui.contract.FrnkTextRole"
                    )
            )
            constructor(
                text: String,
                textAlign: TextAlign = TextAlign.Start,
                style: ThemeToken<TextStyle>? = bodyMedium,
                color: ThemeToken<Color>? = null,
                colorAlpha: Float = 1f,
                fontSize: TextUnit = TextUnit.Unspecified,
                singleLine: Boolean = false,
                fontWeight: FontWeight = FontWeight.Normal,
                skeleton: FrnkSkeleton = FrnkTextDefaultSkeleton
            ) : this(FrnkStringSource.Raw(text), textAlign, style, color, colorAlpha, fontSize, singleLine, fontWeight, skeleton)
        }

    @Deprecated("Use FrnkTextState.Content with the Caption role. A color becomes a tone.")
    data class BodySmall
        @Deprecated(
            message = "Use FrnkTextState.Content with the Caption role. " + LOOK_ARGUMENTS_DROPPED,
            replaceWith =
                ReplaceWith(
                    "FrnkTextState.Content(content = content, role = FrnkTextRole.Caption, textAlign = textAlign)",
                    "dev.jdgarita.frnk.ui.contract.FrnkTextRole"
                )
        )
        constructor(
            override val content: FrnkStringSource,
            override val textAlign: TextAlign = TextAlign.Start,
            override val style: ThemeToken<TextStyle>? = bodySmall,
            override val color: ThemeToken<Color>? = null,
            override val colorAlpha: Float = 1f,
            override val fontSize: TextUnit = TextUnit.Unspecified,
            override val singleLine: Boolean = false,
            override val fontWeight: FontWeight = FontWeight.Normal,
            override val skeleton: FrnkSkeleton = FrnkTextDefaultSkeleton
        ) : Resolvable(content, color, colorAlpha, fontSize, textAlign, singleLine, fontWeight, style, skeleton) {
            @Deprecated(
                message = "Use FrnkTextState.Content with the Caption role. " + LOOK_ARGUMENTS_DROPPED,
                replaceWith =
                    ReplaceWith(
                        "FrnkTextState.Content(text = text, role = FrnkTextRole.Caption, textAlign = textAlign)",
                        "dev.jdgarita.frnk.ui.contract.FrnkTextRole"
                    )
            )
            constructor(
                text: String,
                textAlign: TextAlign = TextAlign.Start,
                style: ThemeToken<TextStyle>? = bodySmall,
                color: ThemeToken<Color>? = null,
                colorAlpha: Float = 1f,
                fontSize: TextUnit = TextUnit.Unspecified,
                singleLine: Boolean = false,
                fontWeight: FontWeight = FontWeight.Normal,
                skeleton: FrnkSkeleton = FrnkTextDefaultSkeleton
            ) : this(FrnkStringSource.Raw(text), textAlign, style, color, colorAlpha, fontSize, singleLine, fontWeight, skeleton)
        }

    /** Renders an [AnnotatedString], so a brand name can style each character. */
    @Deprecated("Brand text is a look, not a role. Draw it in the host with its own composable.")
    data class AppName(
        val annotated: AnnotatedString,
        override val textAlign: TextAlign = TextAlign.Center,
        override val style: ThemeToken<TextStyle>? = titleLarge,
        override val color: ThemeToken<Color>? = null,
        override val colorAlpha: Float = 1f,
        override val fontSize: TextUnit = TextUnit.Unspecified,
        override val singleLine: Boolean = true,
        override val fontWeight: FontWeight = FontWeight.Bold,
        override val skeleton: FrnkSkeleton = FrnkTextDefaultSkeleton
    ) : Legacy(color, colorAlpha, fontSize, textAlign, singleLine, fontWeight, style, skeleton)
}

/**
 * Draws text. [FrnkTextState.Content] and [FrnkTextState.Skeleton] go to the text renderer registered with
 * [dev.jdgarita.frnk.ui.contract.ProvideFrnkComponents], which is [FrnkDefaultTextRenderer] unless the host
 * replaces it. [FrnkTextState.Legacy] states are always drawn by frnk.
 */
@Composable
fun FrnkText(
    state: FrnkTextState,
    modifier: Modifier = Modifier
) {
    when (state) {
        is FrnkTextState.Content,
        FrnkTextState.Skeleton -> LocalFrnkComponents.current.text.Render(state, modifier)

        is FrnkTextState.Legacy -> FrnkLegacyText(state, modifier)
    }
}