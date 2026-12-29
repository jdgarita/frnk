@file:Suppress("DEPRECATION")

package dev.jdgarita.frnk.ui.atoms

import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.composeunstyled.theme.Theme
import dev.jdgarita.frnk.ui.atoms.ext.toEmphasis
import dev.jdgarita.frnk.ui.contract.FrnkButtonEmphasis
import dev.jdgarita.frnk.ui.contract.FrnkButtonSize
import dev.jdgarita.frnk.ui.contract.FrnkButtonTone
import dev.jdgarita.frnk.ui.contract.LocalFrnkComponents
import dev.jdgarita.frnk.ui.haptics.HapticType
import dev.jdgarita.frnk.ui.haptics.LocalFrnkHaptics
import dev.jdgarita.frnk.ui.theme.FrnkIconSource
import dev.jdgarita.frnk.ui.theme.FrnkStringSource
import dev.jdgarita.frnk.ui.theme.sizeTouchTarget
import dev.jdgarita.frnk.ui.theme.sizes

@Deprecated(
    "Use FrnkButtonEmphasis: Filled is High, Outlined is Medium and Ghost is Low. " +
        "Pass it as the emphasis of FrnkButtonState.Content."
)
enum class FrnkButtonVariant {
    Filled,
    Outlined,
    Ghost
}

/**
 * View state for [FrnkButton]: [Content] says what the action means, and [Skeleton] is its loading
 * placeholder. The registered button renderer decides how both look.
 */
@Immutable
sealed interface FrnkButtonState {
    /**
     * A button. [label] and the icons resolve against the theme when they are drawn, so a ViewModel can
     * author them without composition. The secondary constructor takes a plain `String`.
     *
     * @property label the text of the button, and its name for screen readers.
     * @property emphasis how much the button stands out.
     * @property tone what the color says about the action.
     * @property leadingIcon a decorative icon before the label.
     * @property trailingIcon a decorative icon after the label.
     */
    @Immutable
    data class Content(
        val label: FrnkStringSource,
        val emphasis: FrnkButtonEmphasis = FrnkButtonEmphasis.High,
        val tone: FrnkButtonTone = FrnkButtonTone.Accent,
        val size: FrnkButtonSize = FrnkButtonSize.Regular,
        val enabled: Boolean = true,
        val leadingIcon: FrnkIconSource? = null,
        val trailingIcon: FrnkIconSource? = null
    ) : FrnkButtonState {
        constructor(
            text: String,
            emphasis: FrnkButtonEmphasis = FrnkButtonEmphasis.High,
            tone: FrnkButtonTone = FrnkButtonTone.Accent,
            size: FrnkButtonSize = FrnkButtonSize.Regular,
            enabled: Boolean = true,
            leadingIcon: FrnkIconSource? = null,
            trailingIcon: FrnkIconSource? = null
        ) : this(FrnkStringSource.Raw(text), emphasis, tone, size, enabled, leadingIcon, trailingIcon)

        // variant has no default: with one, Content("Save") would be ambiguous.
        @Deprecated(
            "Pass an emphasis instead of a variant: Filled is High, Outlined is Medium and Ghost is Low. " +
                "Wrap an icon in FrnkIconSource.Vector."
        )
        constructor(
            text: String,
            enabled: Boolean = true,
            variant: FrnkButtonVariant,
            leadingIcon: ImageVector? = null
        ) : this(
            label = FrnkStringSource.Raw(text),
            emphasis = variant.toEmphasis(),
            enabled = enabled,
            leadingIcon = leadingIcon?.let { FrnkIconSource.Vector(it) }
        )

        // leadingIcon has no default, for the same reason.
        @Deprecated(
            message = "Wrap the icon in FrnkIconSource.Vector.",
            replaceWith =
                ReplaceWith(
                    "FrnkButtonState.Content(text = text, enabled = enabled, " +
                        "leadingIcon = FrnkIconSource.Vector(leadingIcon))",
                    "dev.jdgarita.frnk.ui.theme.FrnkIconSource"
                )
        )
        constructor(
            text: String,
            enabled: Boolean = true,
            leadingIcon: ImageVector
        ) : this(
            label = FrnkStringSource.Raw(text),
            enabled = enabled,
            leadingIcon = FrnkIconSource.Vector(leadingIcon)
        )
    }

    /** Loading placeholder: a block without text or a click action. */
    data object Skeleton : FrnkButtonState
}

/**
 * A button, drawn by the registered [FrnkButtonRenderer][dev.jdgarita.frnk.ui.contract.FrnkButtonRenderer].
 *
 * Whatever the renderer draws, a disabled button or a skeleton never calls [onClick], and each accepted
 * click fires one `HapticType.Click` before it.
 *
 * The button is at least 48 x 48 dp. A size in [modifier] that fixes a smaller one still wins.
 */
@Composable
fun FrnkButton(
    state: FrnkButtonState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val touchTarget = Theme[sizes][sizeTouchTarget]
    // A renderer may keep the first lambda it gets, so that one must read the current values.
    val currentHaptics by rememberUpdatedState(LocalFrnkHaptics.current)
    val currentState by rememberUpdatedState(state)
    val currentOnClick by rememberUpdatedState(onClick)

    LocalFrnkComponents.current.button.Render(
        state = state,
        onClick = {
            if ((currentState as? FrnkButtonState.Content)?.enabled == true) {
                currentHaptics.perform(HapticType.Click)
                currentOnClick()
            }
        },
        // sizeIn and not defaultMinSize: only the first defaultMinSize in a chain has an effect, and the
        // renderer adds its own minimum after this one.
        modifier = modifier.sizeIn(minWidth = touchTarget, minHeight = touchTarget)
    )
}