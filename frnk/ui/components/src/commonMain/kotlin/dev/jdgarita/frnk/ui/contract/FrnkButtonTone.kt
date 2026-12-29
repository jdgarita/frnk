package dev.jdgarita.frnk.ui.contract

/**
 * What the color of a button says about its action.
 *
 * In frnk's default light palette some labels miss the 4.5:1 contrast of WCAG AA: [Success] and [Destructive]
 * in every emphasis, [Warning] in all but [FrnkButtonEmphasis.High].
 *
 * To fix that, override the token that draws the label. High draws it in the on-color (`colorOnSuccess`,
 * `colorOnError`) over the tone color. Medium and Low draw it in the tone color itself (`colorSuccess`,
 * `colorError`, `colorWarning`), so overriding an on-color helps only High.
 */
enum class FrnkButtonTone {
    Accent,
    Neutral,
    Destructive,
    Warning,
    Success
}