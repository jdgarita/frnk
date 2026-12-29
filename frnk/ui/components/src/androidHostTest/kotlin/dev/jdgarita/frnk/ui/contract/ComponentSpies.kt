package dev.jdgarita.frnk.ui.contract

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import dev.jdgarita.frnk.ui.atoms.FrnkButtonState
import dev.jdgarita.frnk.ui.atoms.FrnkTextState
import dev.jdgarita.frnk.ui.theme.ext.resolve
import kotlin.test.assertEquals

/**
 * Records every [FrnkTextState.Content] it is given, keyed by the text it draws. It draws that text as it was
 * given, so a test sees the role and the tone of each site, and whether the text was transformed on the way.
 */
internal class TextSpy : FrnkTextRenderer {
    val seen = mutableMapOf<String, FrnkTextState.Content>()

    @Composable
    override fun Render(
        state: FrnkTextState,
        modifier: Modifier
    ) {
        if (state is FrnkTextState.Content) {
            val text = state.content.resolve()
            seen[text] = state
            BasicText(text = text, modifier = modifier)
        }
    }
}

/**
 * Records every [FrnkButtonState.Content] it is given, keyed by its label. It draws "replaced <label>" as a
 * clickable, so a test can find the button and tap it. A skeleton is an empty block.
 */
internal class ButtonSpy : FrnkButtonRenderer {
    val seen = mutableMapOf<String, FrnkButtonState.Content>()

    @Composable
    override fun Render(
        state: FrnkButtonState,
        onClick: () -> Unit,
        modifier: Modifier
    ) {
        when (state) {
            is FrnkButtonState.Content -> {
                val label = state.label.resolve()
                seen[label] = state
                BasicText(
                    text = "replaced $label",
                    modifier = modifier.clickable(role = Role.Button, onClick = onClick)
                )
            }

            FrnkButtonState.Skeleton -> Box(modifier = modifier) {}
        }
    }
}

/**
 * Asserts that the text [text] reached the renderer with [role], [tone] and [maxLines]. The line limit is always
 * checked, and the default is no limit. [textAlign] is checked when it is given. [where] names the case in a failure.
 */
internal fun Map<String, FrnkTextState.Content>.assertSite(
    text: String,
    role: FrnkTextRole,
    tone: FrnkTextTone,
    where: String = "",
    maxLines: Int = Int.MAX_VALUE,
    textAlign: TextAlign? = null
) {
    val state = checkNotNull(this[text]) { "no text \"$text\" reached the renderer $where" }
    assertEquals(role, state.role, "role of \"$text\" $where")
    assertEquals(tone, state.tone, "tone of \"$text\" $where")
    assertEquals(maxLines, state.maxLines, "maxLines of \"$text\" $where")
    if (textAlign != null) assertEquals(textAlign, state.textAlign, "textAlign of \"$text\" $where")
}

/** Asserts that the button [label] reached the renderer with [emphasis] and [tone]. [where] names the case. */
internal fun Map<String, FrnkButtonState.Content>.assertButton(
    label: String,
    emphasis: FrnkButtonEmphasis,
    tone: FrnkButtonTone,
    where: String = ""
) {
    val state = checkNotNull(this[label]) { "no button \"$label\" reached the renderer $where" }
    assertEquals(emphasis, state.emphasis, "emphasis of \"$label\" $where")
    assertEquals(tone, state.tone, "tone of \"$label\" $where")
}