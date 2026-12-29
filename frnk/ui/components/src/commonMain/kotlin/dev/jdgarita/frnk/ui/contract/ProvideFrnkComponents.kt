package dev.jdgarita.frnk.ui.contract

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf

/** The registry in use. Without a [ProvideFrnkComponents] above, frnk draws its own components. */
internal val LocalFrnkComponents = compositionLocalOf { FrnkComponents.Default }

/**
 * Makes frnk draw its components with [components] inside [content]. Call it inside
 * [FrnkTheme][dev.jdgarita.frnk.ui.theme.FrnkTheme], because the renderers read the theme.
 */
@Composable
fun ProvideFrnkComponents(
    components: FrnkComponents,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalFrnkComponents provides components, content = content)
}