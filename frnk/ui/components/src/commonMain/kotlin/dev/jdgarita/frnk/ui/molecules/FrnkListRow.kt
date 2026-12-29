package dev.jdgarita.frnk.ui.molecules

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import com.composeunstyled.theme.Theme
import com.composeunstyled.theme.ThemeToken
import dev.jdgarita.frnk.ui.atoms.FrnkIcon
import dev.jdgarita.frnk.ui.atoms.FrnkIconState
import dev.jdgarita.frnk.ui.atoms.FrnkSkeletonBox
import dev.jdgarita.frnk.ui.atoms.FrnkText
import dev.jdgarita.frnk.ui.atoms.FrnkTextState
import dev.jdgarita.frnk.ui.contract.FrnkTextRole
import dev.jdgarita.frnk.ui.contract.FrnkTextTone
import dev.jdgarita.frnk.ui.haptics.HapticType
import dev.jdgarita.frnk.ui.haptics.LocalFrnkHaptics
import dev.jdgarita.frnk.ui.molecules.ext.frnkSwipeActions
import dev.jdgarita.frnk.ui.theme.colorBackground
import dev.jdgarita.frnk.ui.theme.shapeMedium
import dev.jdgarita.frnk.ui.theme.shapes
import dev.jdgarita.frnk.ui.theme.sizeRowMinHeight
import dev.jdgarita.frnk.ui.theme.sizes
import dev.jdgarita.frnk.ui.theme.spacing
import dev.jdgarita.frnk.ui.theme.spacingMd
import dev.jdgarita.frnk.ui.theme.spacingSm
import dev.jdgarita.frnk.ui.theme.spacingTitleDetailGap

/**
 * Sealed visual state for [FrnkListRow] — the workhorse molecule for settings-style lists, menus, and
 * detail rows (a leading icon + title/subtitle column + trailing slot). [Content] holds the
 * title/subtitle/optional leading icon; [Skeleton] (an `object`) collapses the whole row to a single
 * placeholder block. Toolkit-standard sealed-state + `Skeleton`-object shape.
 */
sealed interface FrnkListRowState {
    @Immutable
    data class Content(
        val title: String,
        val subtitle: String? = null,
        val icon: FrnkIconState? = null
    ) : FrnkListRowState

    data object Skeleton : FrnkListRowState
}

/**
 * A single list row: `[icon]  title / subtitle  [trailing]`. Pass [onClick] to make the whole row
 * tappable — press feedback (ripple) and a [HapticType.Click] fire automatically, both gated off
 * while the skeleton is showing. [trailing] is an optional slot for a chevron, switch, badge, etc.
 *
 * **Optional swipe actions.** Pass a [swipe] state to wrap the row in [FrnkSwipeable], revealing or
 * dismissing to action buttons (delete/archive/…). Swipe is **off by default** (`null`) — when null
 * the row renders exactly as before — and is suppressed while the skeleton shows. Action taps are
 * reported through [onSwipeAction]. While swiping, the sliding row paints an opaque [surfaceColor] so
 * the action panel only shows once dragged aside; set [surfaceColor] to the host's backdrop when the
 * row sits on a non-default surface (e.g. a `colorSurface` card) — it defaults to [colorBackground].
 * A screen reader gets the same actions on the row itself, so give each one a different name (see
 * [FrnkSwipeable]). They sit on the row's button, or without [onClick] on the element that takes
 * [modifier], together with the row's text and a control the modifier adds, such as `combinedClickable` or
 * `toggleable`. `customActions` set in [modifier] then replace them. While the panel is open, a tap between
 * its buttons still reaches a control in [modifier].
 *
 * A row that offers actions is one stop for a screen reader, and a control in [trailing] stays a stop of its
 * own. Do not wrap the row in a clickable parent: the parent would have no name. A row without [onClick] that
 * offers no action, because [swipe] is disabled or no action has a name, is read text by text, as without
 * [swipe].
 *
 * **A switch in [trailing] needs a name.** The row's title does not name it, because the switch is a
 * control of its own. Choose one:
 * - Name the switch: `FrnkSwitch(…, modifier = Modifier.semantics { contentDescription = title })`. The
 *   row can keep its own [onClick].
 * - Make the row the switch, so a tap anywhere on it toggles. Pass
 *   `Modifier.toggleable(value, role = Role.Switch) { … }` as [modifier] and a display-only
 *   `FrnkSwitch(onCheckedChange = null)` as [trailing]. Leave [onClick] `null`, and perform
 *   `HapticType.Selection` in the callback, because neither the row nor the switch does it then. Do not use
 *   [onClick] for this: it makes the row a button that never says whether it is on. This works with [swipe].
 */
@Composable
fun FrnkListRow(
    state: FrnkListRowState,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    swipe: FrnkSwipeableState? = null,
    onSwipeAction: (FrnkSwipeAction) -> Unit = {},
    surfaceColor: ThemeToken<Color> = colorBackground
) {
    if (swipe == null || state !is FrnkListRowState.Content) {
        FrnkListRowContent(state = state, onClick = onClick, trailing = trailing, modifier = modifier)
    } else {
        val controller = rememberFrnkSwipeController()
        val swipeActions = rememberFrnkSwipeActions(swipe, controller, onSwipeAction)
        // The actions sit on the row's control. Without onClick that is the caller's modifier, which may hold
        // a combinedClickable of its own, so the text and the actions join that node.
        val clickable = onClick != null
        val openName = rememberNameWhileOpen(state, controller)
        FrnkSwipeableLayout(
            state = swipe,
            onAction = onSwipeAction,
            modifier =
                if (clickable) {
                    modifier
                } else {
                    modifier.frnkSwipeActions(swipeActions, openName)
                },
            controller = controller,
            contentBackground = surfaceColor,
            describeIdlePanel = clickable
        ) {
            FrnkListRowContent(
                state = state,
                onClick = onClick,
                trailing = trailing,
                swipeActions = if (clickable) swipeActions else emptyList(),
                openName = openName
            )
        }
    }
}

/**
 * The row's text while its panel is open or settling open, `null` otherwise. The text is then covered or off
 * the screen, so a screen reader can drop it, and a row it still reaches would lose its name. During a drag
 * the text is still there, and a name would make it read twice.
 */
@Composable
private fun rememberNameWhileOpen(
    state: FrnkListRowState.Content,
    controller: FrnkSwipeController
): State<String?> =
    remember(state, controller) {
        derivedStateOf {
            if (controller.isRevealed) {
                listOfNotNull(state.title, state.subtitle).joinToString()
            } else {
                null
            }
        }
    }

/** The row body shared by the plain and swipe-wrapped paths. */
@Composable
private fun FrnkListRowContent(
    state: FrnkListRowState,
    onClick: (() -> Unit)?,
    trailing: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    swipeActions: List<CustomAccessibilityAction> = emptyList(),
    openName: State<String?>? = null
) {
    val content =
        when (state) {
            is FrnkListRowState.Content -> state
            FrnkListRowState.Skeleton -> {
                FrnkSkeletonBox(modifier.fillMaxWidth().height(Theme[sizes][sizeRowMinHeight]), shape = shapeMedium)
                return
            }
        }

    val haptics = LocalFrnkHaptics.current
    val interactive = onClick != null

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(Theme[shapes][shapeMedium])
                .let {
                    if (interactive) {
                        it.clickable(role = Role.Button) {
                            haptics.perform(HapticType.Click)
                            onClick()
                        }
                    } else {
                        it
                    }
                }.frnkSwipeActions(swipeActions, openName)
                .padding(horizontal = Theme[spacing][spacingMd], vertical = Theme[spacing][spacingSm]),
        horizontalArrangement = Arrangement.spacedBy(Theme[spacing][spacingMd]),
        verticalAlignment = Alignment.CenterVertically
    ) {
        content.icon?.let { FrnkIcon(state = it) }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Theme[spacing][spacingTitleDetailGap])
        ) {
            FrnkText(state = FrnkTextState.Content(text = content.title, role = FrnkTextRole.RowTitle))
            content.subtitle?.let {
                FrnkText(
                    state = FrnkTextState.Content(text = it, role = FrnkTextRole.Caption, tone = FrnkTextTone.Muted)
                )
            }
        }
        trailing?.invoke()
    }
}