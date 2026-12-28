package dev.jdgarita.frnk.ui.theme

/**
 * How a text role draws its letters. Hosts set it per role with [FrnkThemeConfig.letterCaseOverrides].
 */
enum class FrnkLetterCase {
    /** Draws the text exactly as the caller wrote it. */
    AsWritten,

    /** Draws the text in capital letters. */
    Uppercase
}