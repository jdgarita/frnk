package dev.jdgarita.frnk.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.takeOrElse
import com.composeunstyled.theme.ThemeToken

/** The smallest touch target the theme accepts. A host can raise `sizeTouchTarget`, not lower it. */
internal val MinTouchTarget: Dp = 48.dp

/**
 * Builds the values of one theme axis: [base] with [overrides] on top, plus one entry per role in [roles]
 * (role token to raw token). A role takes its own override, or else the value of its raw token after
 * overrides. Tokens that only exist in [overrides] pass through.
 */
internal fun <T> resolveRoles(
    base: Map<ThemeToken<T>, T>,
    roles: Map<ThemeToken<T>, ThemeToken<T>>,
    overrides: Map<ThemeToken<T>, T>
): Map<ThemeToken<T>, T> {
    val raw = base + overrides
    return raw + roles.mapValues { (role, target) -> overrides[role] ?: raw.getValue(target) }
}

/** The `sizes` axis: defaults with [overrides] on top, and `sizeTouchTarget` never below [MinTouchTarget]. */
internal fun resolveSizes(overrides: Map<ThemeToken<Dp>, Dp>): Map<ThemeToken<Dp>, Dp> {
    val sizes = DefaultSizes + overrides
    val touchTarget = sizes.getValue(sizeTouchTarget).takeOrElse { MinTouchTarget }
    return sizes + (sizeTouchTarget to touchTarget.coerceAtLeast(MinTouchTarget))
}

/**
 * The `opacities` axis: defaults with [overrides] on top, each clamped to 0..1. A NaN override becomes the
 * token's default, or 1 (opaque) for a token that only the host declares.
 */
internal fun resolveOpacities(overrides: Map<ThemeToken<Float>, Float>): Map<ThemeToken<Float>, Float> =
    DefaultOpacities +
        overrides.mapValues { (token, value) ->
            if (value.isNaN()) DefaultOpacities[token] ?: 1f else value.coerceIn(0f, 1f)
        }

/**
 * The `letterCases` axis. Hosts key [overrides] by text role token, but an axis needs tokens of its own
 * value type, so each key becomes the token with the same name.
 */
internal fun resolveLetterCases(overrides: Map<ThemeToken<TextStyle>, FrnkLetterCase>): Map<ThemeToken<FrnkLetterCase>, FrnkLetterCase> =
    (DefaultLetterCases + overrides).mapKeys { (role, _) -> ThemeToken(role.name) }