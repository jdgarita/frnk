package dev.jdgarita.frnk.ui.theme

import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import com.composeunstyled.theme.ThemeToken

// Role tokens name what a value is for. Each one follows a raw scale token, so overriding the raw token
// moves its roles too, and overriding the role moves only that role. FrnkTheme resolves them with
// resolveRoles, because compose-unstyled has no aliases.
//
// This file reads the raw tokens declared in FrnkTheme.kt while it initializes. No top-level value in
// FrnkTheme.kt may read this file while it initializes, or one of the two sees nulls.

// region Text roles, on the `textStyles` axis. Override them with FrnkThemeConfig.textStyleOverrides.
val textRoleDisplay = ThemeToken<TextStyle>("text_role_display")
val textRoleHeroTitle = ThemeToken<TextStyle>("text_role_hero_title")
val textRoleScreenTitle = ThemeToken<TextStyle>("text_role_screen_title")
val textRoleModalTitle = ThemeToken<TextStyle>("text_role_modal_title")
val textRoleTitle = ThemeToken<TextStyle>("text_role_title")
val textRoleSectionTitle = ThemeToken<TextStyle>("text_role_section_title")
val textRoleCardTitle = ThemeToken<TextStyle>("text_role_card_title")
val textRoleRowTitle = ThemeToken<TextStyle>("text_role_row_title")
val textRoleSubtitle = ThemeToken<TextStyle>("text_role_subtitle")
val textRoleBody = ThemeToken<TextStyle>("text_role_body")
val textRoleBodySecondary = ThemeToken<TextStyle>("text_role_body_secondary")
val textRoleCaption = ThemeToken<TextStyle>("text_role_caption")
val textRoleFootnote = ThemeToken<TextStyle>("text_role_footnote")
val textRoleEyebrow = ThemeToken<TextStyle>("text_role_eyebrow")
val textRoleButtonLabel = ThemeToken<TextStyle>("text_role_button_label")
val textRoleButtonLabelCompact = ThemeToken<TextStyle>("text_role_button_label_compact")
val textRoleMetric = ThemeToken<TextStyle>("text_role_metric")
// endregion

// region Spacing roles, on the `spacing` axis. Override them with FrnkThemeConfig.spacingOverrides.
val spacingScreenEdge = ThemeToken<Dp>("spacing_screen_edge")
val spacingCardPadding = ThemeToken<Dp>("spacing_card_padding")
val spacingModalGutter = ThemeToken<Dp>("spacing_modal_gutter")
val spacingSectionGap = ThemeToken<Dp>("spacing_section_gap")
val spacingItemGap = ThemeToken<Dp>("spacing_item_gap")
val spacingRowIconGap = ThemeToken<Dp>("spacing_row_icon_gap")
val spacingSectionHeaderGap = ThemeToken<Dp>("spacing_section_header_gap")
val spacingInlineIconGap = ThemeToken<Dp>("spacing_inline_icon_gap")
val spacingTitleDetailGap = ThemeToken<Dp>("spacing_title_detail_gap")
// endregion

// region Role to raw token
internal val TextStyleRoles: Map<ThemeToken<TextStyle>, ThemeToken<TextStyle>> =
    mapOf(
        textRoleDisplay to displayLarge,
        textRoleHeroTitle to headlineMedium,
        textRoleScreenTitle to headlineLarge,
        textRoleModalTitle to headlineSmall,
        textRoleTitle to titleLarge,
        textRoleSectionTitle to labelMedium,
        textRoleCardTitle to titleMedium,
        textRoleRowTitle to titleMedium,
        textRoleSubtitle to titleSmall,
        textRoleBody to bodyLarge,
        textRoleBodySecondary to bodyMedium,
        textRoleCaption to bodySmall,
        textRoleFootnote to labelSmall,
        textRoleEyebrow to labelSmall,
        textRoleButtonLabel to labelLarge,
        textRoleButtonLabelCompact to labelMedium,
        textRoleMetric to titleMedium
    )

internal val SpacingRoles: Map<ThemeToken<Dp>, ThemeToken<Dp>> =
    mapOf(
        spacingScreenEdge to spacingMd,
        spacingCardPadding to spacingMd,
        spacingModalGutter to spacingLg,
        spacingSectionGap to spacingLg,
        spacingItemGap to spacingSm,
        spacingRowIconGap to spacingSm,
        spacingSectionHeaderGap to spacingXs,
        spacingInlineIconGap to spacingXs,
        spacingTitleDetailGap to spacingXxs
    )

internal val ShapeRoles: Map<ThemeToken<Shape>, ThemeToken<Shape>> =
    mapOf(
        shapeButton to shapeMedium,
        shapeCard to shapeMedium,
        shapeTextField to shapeSmall,
        shapeBottomSheet to shapeLarge
    )

internal val IconSizeRoles: Map<ThemeToken<Dp>, ThemeToken<Dp>> =
    mapOf(
        iconSizeButton to iconSizeSm,
        iconSizeFab to iconSizeMd,
        iconSizeAppBar to iconSizeMd,
        iconSizeEmptyState to iconSizeXxl
    )
// endregion

internal val DefaultLetterCases: Map<ThemeToken<TextStyle>, FrnkLetterCase> =
    TextStyleRoles.mapValues { (role, _) ->
        if (role == textRoleSectionTitle) FrnkLetterCase.Uppercase else FrnkLetterCase.AsWritten
    }