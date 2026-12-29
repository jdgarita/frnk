package dev.jdgarita.frnk.ui.scaffolds.onboarding.ext

import dev.jdgarita.frnk.ui.atoms.FrnkIconState
import dev.jdgarita.frnk.ui.atoms.FrnkTextState
import dev.jdgarita.frnk.ui.contract.FrnkTextRole
import dev.jdgarita.frnk.ui.scaffolds.onboarding.OnboardingPageModel
import dev.jdgarita.frnk.ui.scaffolds.onboarding.OnboardingPageState
import dev.jdgarita.frnk.ui.theme.colorPrimary
import dev.jdgarita.frnk.ui.tokens.FrnkIconSize

internal fun OnboardingPageModel.toUiState(): OnboardingPageState =
    OnboardingPageState(
        title = FrnkTextState.Content(content = this.title, role = FrnkTextRole.Title),
        description =
            FrnkTextState.Content(
                content = this.description,
                role = FrnkTextRole.Body
            ),
        icon =
            FrnkIconState.Content(
                icon = this.icon,
                contentDescription = null, // todo: revisit this later
                size = FrnkIconSize.xxl,
                tint = colorPrimary
            )
    )