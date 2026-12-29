package dev.jdgarita.frnk.ui.contract

/** How much a button stands out from the other actions around it. */
enum class FrnkButtonEmphasis {
    /** The main action. frnk draws a filled button. */
    High,

    /** A secondary action. frnk draws an outline. */
    Medium,

    /** An action that stays in the background. frnk draws only the label. */
    Low
}