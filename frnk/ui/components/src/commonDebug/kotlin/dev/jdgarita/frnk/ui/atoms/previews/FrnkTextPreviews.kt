package dev.jdgarita.frnk.ui.atoms.previews

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import dev.jdgarita.frnk.ui.atoms.FrnkText
import dev.jdgarita.frnk.ui.atoms.FrnkTextState
import dev.jdgarita.frnk.ui.contract.FrnkTextRole
import dev.jdgarita.frnk.ui.contract.FrnkTextTone
import dev.jdgarita.frnk.ui.theme.Appearance

@Preview
@Composable
private fun FrnkText_Skeleton_Light() {
    PreviewSurface(appearance = Appearance.Light) {
        FrnkText(state = FrnkTextState.Skeleton)
    }
}

@Preview
@Composable
private fun FrnkText_Roles_Light() {
    PreviewSurface(appearance = Appearance.Light) { AllRoles() }
}

@Preview
@Composable
private fun FrnkText_Roles_Dark() {
    PreviewSurface(appearance = Appearance.Dark) { AllRoles() }
}

@Preview
@Composable
private fun FrnkText_Tones_Light() {
    PreviewSurface(appearance = Appearance.Light) { AllTones() }
}

@Preview
@Composable
private fun FrnkText_Tones_Dark() {
    PreviewSurface(appearance = Appearance.Dark) { AllTones() }
}

@Composable
private fun AllRoles() {
    FrnkTextRole.entries.forEach { role ->
        FrnkText(state = FrnkTextState.Content(text = role.name, role = role))
    }
}

@Composable
private fun AllTones() {
    FrnkTextTone.entries.forEach { tone ->
        FrnkText(state = FrnkTextState.Content(text = tone.name, role = FrnkTextRole.Body, tone = tone))
    }
}