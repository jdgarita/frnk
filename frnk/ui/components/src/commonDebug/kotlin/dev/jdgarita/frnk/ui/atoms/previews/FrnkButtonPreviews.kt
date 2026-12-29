package dev.jdgarita.frnk.ui.atoms.previews

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.jdgarita.frnk.ui.atoms.FrnkButton
import dev.jdgarita.frnk.ui.atoms.FrnkButtonState
import dev.jdgarita.frnk.ui.contract.FrnkButtonEmphasis
import dev.jdgarita.frnk.ui.contract.FrnkButtonSize
import dev.jdgarita.frnk.ui.contract.FrnkButtonTone
import dev.jdgarita.frnk.ui.theme.Appearance
import dev.jdgarita.frnk.ui.theme.FrnkIconSource
import dev.jdgarita.frnk.ui.theme.iconCheck
import dev.jdgarita.frnk.ui.theme.iconInfo
import dev.jdgarita.frnk.ui.tokens.FrnkSpacing

@Preview
@Composable
private fun FrnkButton_Skeleton_Light() {
    PreviewSurface(appearance = Appearance.Light) {
        FrnkButton(state = FrnkButtonState.Skeleton, onClick = {})
    }
}

@Preview
@Composable
private fun FrnkButton_Tones_Light() {
    PreviewSurface(appearance = Appearance.Light) { AllTones(enabled = true) }
}

@Preview
@Composable
private fun FrnkButton_Tones_Dark() {
    PreviewSurface(appearance = Appearance.Dark) { AllTones(enabled = true) }
}

@Preview
@Composable
private fun FrnkButton_Disabled_Light() {
    PreviewSurface(appearance = Appearance.Light) { AllTones(enabled = false) }
}

@Preview
@Composable
private fun FrnkButton_Disabled_Dark() {
    PreviewSurface(appearance = Appearance.Dark) { AllTones(enabled = false) }
}

@Preview
@Composable
private fun FrnkButton_Sizes_Light() {
    PreviewSurface(appearance = Appearance.Light) {
        FrnkButtonSize.entries.forEach { size ->
            Row(horizontalArrangement = Arrangement.spacedBy(FrnkSpacing.sm)) {
                FrnkButtonEmphasis.entries.forEach { emphasis ->
                    FrnkButton(
                        state = FrnkButtonState.Content(text = size.name, emphasis = emphasis, size = size),
                        onClick = {}
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun FrnkButton_Icons_Light() {
    PreviewSurface(appearance = Appearance.Light) {
        listOf(true, false).forEach { enabled ->
            FrnkButton(
                state =
                    FrnkButtonState.Content(
                        text = "Both icons",
                        enabled = enabled,
                        leadingIcon = FrnkIconSource.Token(iconCheck),
                        trailingIcon = FrnkIconSource.Token(iconInfo)
                    ),
                onClick = {}
            )
        }
    }
}

@Preview
@Composable
private fun FrnkButton_WrappedLabel_Light() {
    PreviewSurface(appearance = Appearance.Light) {
        FrnkButton(
            state =
                FrnkButtonState.Content(
                    text = "A long label that wraps",
                    trailingIcon = FrnkIconSource.Token(iconInfo)
                ),
            onClick = {},
            modifier = Modifier.width(160.dp)
        )
    }
}

@Composable
private fun AllTones(enabled: Boolean) {
    FrnkButtonTone.entries.forEach { tone ->
        Row(horizontalArrangement = Arrangement.spacedBy(FrnkSpacing.sm)) {
            FrnkButtonEmphasis.entries.forEach { emphasis ->
                FrnkButton(
                    state =
                        FrnkButtonState.Content(
                            text = tone.name,
                            emphasis = emphasis,
                            tone = tone,
                            enabled = enabled
                        ),
                    onClick = {}
                )
            }
        }
    }
}