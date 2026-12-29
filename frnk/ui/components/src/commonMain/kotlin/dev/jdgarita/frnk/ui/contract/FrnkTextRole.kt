package dev.jdgarita.frnk.ui.contract

/**
 * What a text is for. Each role except [Inherit] reads its style from the `textRole*` token of the same
 * name, so a host restyles a role with
 * [textStyleOverrides][dev.jdgarita.frnk.ui.theme.FrnkThemeConfig.textStyleOverrides] and changes its
 * letter case with [letterCaseOverrides][dev.jdgarita.frnk.ui.theme.FrnkThemeConfig.letterCaseOverrides].
 */
enum class FrnkTextRole {
    /** Keeps the ambient text style and draws the text as written. For text inside a host's own slot. */
    Inherit,
    Display,
    HeroTitle,
    ScreenTitle,
    ModalTitle,
    Title,
    SectionTitle,
    CardTitle,
    RowTitle,
    Subtitle,
    Body,
    BodySecondary,
    Caption,
    Footnote,
    Eyebrow,
    ButtonLabel,
    ButtonLabelCompact,
    Metric
}