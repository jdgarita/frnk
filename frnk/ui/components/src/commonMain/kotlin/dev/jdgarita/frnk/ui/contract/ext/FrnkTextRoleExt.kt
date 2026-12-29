package dev.jdgarita.frnk.ui.contract.ext

import androidx.compose.ui.text.TextStyle
import com.composeunstyled.theme.ThemeToken
import dev.jdgarita.frnk.ui.contract.FrnkTextRole
import dev.jdgarita.frnk.ui.theme.textRoleBody
import dev.jdgarita.frnk.ui.theme.textRoleBodySecondary
import dev.jdgarita.frnk.ui.theme.textRoleButtonLabel
import dev.jdgarita.frnk.ui.theme.textRoleButtonLabelCompact
import dev.jdgarita.frnk.ui.theme.textRoleCaption
import dev.jdgarita.frnk.ui.theme.textRoleCardTitle
import dev.jdgarita.frnk.ui.theme.textRoleDisplay
import dev.jdgarita.frnk.ui.theme.textRoleEyebrow
import dev.jdgarita.frnk.ui.theme.textRoleFootnote
import dev.jdgarita.frnk.ui.theme.textRoleHeroTitle
import dev.jdgarita.frnk.ui.theme.textRoleMetric
import dev.jdgarita.frnk.ui.theme.textRoleModalTitle
import dev.jdgarita.frnk.ui.theme.textRoleRowTitle
import dev.jdgarita.frnk.ui.theme.textRoleScreenTitle
import dev.jdgarita.frnk.ui.theme.textRoleSectionTitle
import dev.jdgarita.frnk.ui.theme.textRoleSubtitle
import dev.jdgarita.frnk.ui.theme.textRoleTitle

/** The token that styles this role, or null for [FrnkTextRole.Inherit]. */
internal fun FrnkTextRole.styleToken(): ThemeToken<TextStyle>? =
    when (this) {
        FrnkTextRole.Inherit -> null
        FrnkTextRole.Display -> textRoleDisplay
        FrnkTextRole.HeroTitle -> textRoleHeroTitle
        FrnkTextRole.ScreenTitle -> textRoleScreenTitle
        FrnkTextRole.ModalTitle -> textRoleModalTitle
        FrnkTextRole.Title -> textRoleTitle
        FrnkTextRole.SectionTitle -> textRoleSectionTitle
        FrnkTextRole.CardTitle -> textRoleCardTitle
        FrnkTextRole.RowTitle -> textRoleRowTitle
        FrnkTextRole.Subtitle -> textRoleSubtitle
        FrnkTextRole.Body -> textRoleBody
        FrnkTextRole.BodySecondary -> textRoleBodySecondary
        FrnkTextRole.Caption -> textRoleCaption
        FrnkTextRole.Footnote -> textRoleFootnote
        FrnkTextRole.Eyebrow -> textRoleEyebrow
        FrnkTextRole.ButtonLabel -> textRoleButtonLabel
        FrnkTextRole.ButtonLabelCompact -> textRoleButtonLabelCompact
        FrnkTextRole.Metric -> textRoleMetric
    }