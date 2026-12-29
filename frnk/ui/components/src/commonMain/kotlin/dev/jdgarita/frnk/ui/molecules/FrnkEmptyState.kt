package dev.jdgarita.frnk.ui.molecules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.composeunstyled.theme.Theme
import dev.jdgarita.frnk.ui.atoms.FrnkButton
import dev.jdgarita.frnk.ui.atoms.FrnkButtonState
import dev.jdgarita.frnk.ui.atoms.FrnkIcon
import dev.jdgarita.frnk.ui.atoms.FrnkIconState
import dev.jdgarita.frnk.ui.atoms.FrnkText
import dev.jdgarita.frnk.ui.atoms.FrnkTextState
import dev.jdgarita.frnk.ui.contract.FrnkButtonEmphasis
import dev.jdgarita.frnk.ui.contract.FrnkButtonTone
import dev.jdgarita.frnk.ui.contract.FrnkTextRole
import dev.jdgarita.frnk.ui.contract.FrnkTextTone
import dev.jdgarita.frnk.ui.theme.spacing
import dev.jdgarita.frnk.ui.theme.spacingLg
import dev.jdgarita.frnk.ui.theme.spacingSm
import dev.jdgarita.frnk.ui.theme.spacingXs

/**
 * View state for [FrnkEmptyState] — a centered icon + title + optional subtitle + optional action
 * button, composed from the [FrnkIcon], [FrnkText], and [FrnkButton] atoms. Use it for empty lists,
 * zero search results, or error placeholders.
 *
 * **No skeleton field — by design.** An empty state is a *terminal* (zero-content) state, not a
 * loading state: while content is loading you render a skeleton of the *eventual* content (a list of
 * [FrnkListRow]s, say), and only fall back to an empty state once loading has finished with nothing
 * to show. A skeleton *of* an empty state would never be displayed, so there is nothing to skeletonize.
 *
 * @property icon the illustrative glyph (caller picks size/tint, e.g. [FrnkIconState] with a large size).
 * @property title the headline (rendered centered as `Title`).
 * @property subtitle optional supporting line (rendered centered, muted); omitted when `null`.
 * @property actionLabel optional CTA label; the action button renders only when this **and** an
 *   `onActionClick` are both supplied.
 *
 * State shape — **Category C** (single-state `data class`, no `Skeleton`): a terminal zero-content
 * state (see the no-skeleton rationale above). See the component-state taxonomy in
 * `docs/HOST_INTEGRATION.md` §9.
 */
@Immutable
data class FrnkEmptyStateState(
    val icon: FrnkIconState,
    val title: String,
    val subtitle: String? = null,
    val actionLabel: String? = null
)

/**
 * A centered empty/zero-state block. Supply [onActionClick] together with
 * [FrnkEmptyStateState.actionLabel] to show a CTA — the [FrnkButton] brings its own ripple + haptic.
 */
@Composable
fun FrnkEmptyState(
    state: FrnkEmptyStateState,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(Theme[spacing][spacingLg]),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Theme[spacing][spacingSm])
    ) {
        FrnkIcon(state = state.icon)
        FrnkText(
            state =
                FrnkTextState.Content(
                    text = state.title,
                    role = FrnkTextRole.Title,
                    textAlign = TextAlign.Center
                )
        )
        state.subtitle?.let {
            FrnkText(
                state =
                    FrnkTextState.Content(
                        text = it,
                        role = FrnkTextRole.Body,
                        tone = FrnkTextTone.Muted,
                        textAlign = TextAlign.Center
                    )
            )
        }
        if (state.actionLabel != null && onActionClick != null) {
            FrnkButton(
                state =
                    FrnkButtonState.Content(
                        text = state.actionLabel,
                        emphasis = FrnkButtonEmphasis.High,
                        tone = FrnkButtonTone.Accent
                    ),
                onClick = onActionClick,
                modifier = Modifier.padding(top = Theme[spacing][spacingXs])
            )
        }
    }
}