package dev.jdgarita.frnk.ui.organisms

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.composeunstyled.theme.Theme
import dev.jdgarita.frnk.ui.atoms.FrnkDivider
import dev.jdgarita.frnk.ui.atoms.FrnkDividerState
import dev.jdgarita.frnk.ui.atoms.FrnkText
import dev.jdgarita.frnk.ui.atoms.FrnkTextState
import dev.jdgarita.frnk.ui.contract.FrnkTextRole
import dev.jdgarita.frnk.ui.contract.FrnkTextTone
import dev.jdgarita.frnk.ui.theme.colorSurface
import dev.jdgarita.frnk.ui.theme.colors
import dev.jdgarita.frnk.ui.theme.shapeCard
import dev.jdgarita.frnk.ui.theme.shapes
import dev.jdgarita.frnk.ui.theme.spacing
import dev.jdgarita.frnk.ui.theme.spacingSectionHeaderGap

/**
 * Shared section-card chrome: an optional [title] in the [FrnkTextRole.SectionTitle] role (uppercase by
 * default) over a `shapeCard`/`colorSurface` card that stacks [rows] separated by [FrnkDivider]s
 * (`animateContentSize()` so a row appearing/disappearing settles smoothly), with an optional [footnote]
 * caption below. Each row is rendered by the [row] slot, which receives the item's `index` (for per-row
 * callbacks) and the item itself. The title is a heading for screen readers.
 *
 * This is the single source of the titled-card layout shared by the public [FrnkListSection] organism
 * (homogeneous [FrnkListRow][dev.jdgarita.frnk.ui.molecules.FrnkListRow] rows, same `:ui-components`
 * module) and the Settings scaffold's private `SettingsSection` (a heterogeneous sealed row hierarchy,
 * in `:ui-scaffolds`) — the card chrome lives here once; only the row rendering differs per caller.
 *
 * **Public** because the Settings scaffold uses it from another module (`:ui-scaffolds`). It remains a
 * low-level building block — hosts normally compose sections via the higher-level [FrnkListSection] /
 * Settings entry points, not this directly.
 *
 * Caller contract: [rows] is expected non-empty. An empty list still paints the surface/title/footnote
 * chrome around zero rows (a near-zero-height card), which reads as a stray gap — render a
 * [FrnkEmptyState][dev.jdgarita.frnk.ui.molecules.FrnkEmptyState] for the zero-content case instead.
 */
@Composable
fun <T> FrnkSectionCard(
    rows: List<T>,
    modifier: Modifier = Modifier,
    title: String? = null,
    footnote: String? = null,
    row: @Composable (index: Int, item: T) -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Theme[spacing][spacingSectionHeaderGap])
    ) {
        title?.let {
            FrnkText(
                state =
                    FrnkTextState.Content(
                        text = it,
                        role = FrnkTextRole.SectionTitle,
                        tone = FrnkTextTone.Muted
                    ),
                modifier = Modifier.semantics { heading() }
            )
        }
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(Theme[shapes][shapeCard])
                    .background(Theme[colors][colorSurface])
                    // Animate height when rows are added/removed (e.g. the Subscription section
                    // swapping Free → Pro) so the change settles smoothly instead of popping.
                    .animateContentSize()
        ) {
            rows.forEachIndexed { index, item ->
                if (index > 0) FrnkDivider(state = FrnkDividerState.Horizontal())
                row(index, item)
            }
        }
        footnote?.let {
            FrnkText(
                state =
                    FrnkTextState.Content(
                        text = it,
                        role = FrnkTextRole.Footnote,
                        tone = FrnkTextTone.Muted
                    )
            )
        }
    }
}