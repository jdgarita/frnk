package dev.jdgarita.frnk.ui.tokens

import androidx.compose.ui.unit.dp

object FrnkSpacing {
    val none = 0.dp
    val spacing2 = 2.dp
    val xxs = 4.dp
    val spacing6 = 6.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val spacing20 = 20.dp
    val lg = 24.dp
    val xl = 32.dp
    val xxl = 48.dp

    @Deprecated(
        message =
            "Read the spacingScreenEdge role from the theme, so host overrides apply. " +
                "The replacement works only inside a composable.",
        replaceWith =
            ReplaceWith(
                "Theme[spacing][spacingScreenEdge]",
                "com.composeunstyled.theme.Theme",
                "dev.jdgarita.frnk.ui.theme.spacing",
                "dev.jdgarita.frnk.ui.theme.spacingScreenEdge"
            )
    )
    val screenPadding = md

    @Deprecated(
        message =
            "Read the spacingInlineIconGap role from the theme, so host overrides apply. " +
                "The replacement works only inside a composable.",
        replaceWith =
            ReplaceWith(
                "Theme[spacing][spacingInlineIconGap]",
                "com.composeunstyled.theme.Theme",
                "dev.jdgarita.frnk.ui.theme.spacing",
                "dev.jdgarita.frnk.ui.theme.spacingInlineIconGap"
            )
    )
    val iconPadding = xs

    @Deprecated(
        message =
            "Read the spacingCardPadding role from the theme, so host overrides apply. " +
                "The replacement works only inside a composable.",
        replaceWith =
            ReplaceWith(
                "Theme[spacing][spacingCardPadding]",
                "com.composeunstyled.theme.Theme",
                "dev.jdgarita.frnk.ui.theme.spacing",
                "dev.jdgarita.frnk.ui.theme.spacingCardPadding"
            )
    )
    val listItemPadding = md

    @Deprecated(
        message =
            "Read the spacingSectionGap role from the theme, so host overrides apply. " +
                "The replacement works only inside a composable.",
        replaceWith =
            ReplaceWith(
                "Theme[spacing][spacingSectionGap]",
                "com.composeunstyled.theme.Theme",
                "dev.jdgarita.frnk.ui.theme.spacing",
                "dev.jdgarita.frnk.ui.theme.spacingSectionGap"
            )
    )
    val sectionSpacing = lg
}