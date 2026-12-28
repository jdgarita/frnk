package dev.jdgarita.frnk.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composeunstyled.theme.ThemeToken
import dev.jdgarita.frnk.ui.tokens.FrnkIconSize
import dev.jdgarita.frnk.ui.tokens.FrnkShapes
import dev.jdgarita.frnk.ui.tokens.FrnkSpacing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FrnkRoleTokensTest {
    @Test
    fun textRoles_targetsExistInDefaultTextStyles() {
        TextStyleRoles.forEach { (role, target) ->
            assertTrue(DefaultTextStyles.containsKey(target), "${role.name} follows missing ${target.name}")
        }
    }

    @Test
    fun spacingRoles_targetsExistInDefaultSpacing() {
        SpacingRoles.forEach { (role, target) ->
            assertTrue(DefaultSpacing.containsKey(target), "${role.name} follows missing ${target.name}")
        }
    }

    @Test
    fun shapeRoles_targetsExistInDefaultShapes() {
        ShapeRoles.forEach { (role, target) ->
            assertTrue(DefaultShapes.containsKey(target), "${role.name} follows missing ${target.name}")
        }
    }

    @Test
    fun iconSizeRoles_targetsExistInDefaultIconSizes() {
        IconSizeRoles.forEach { (role, target) ->
            assertTrue(DefaultIconSizes.containsKey(target), "${role.name} follows missing ${target.name}")
        }
    }

    @Test
    fun textRoles_followThePlanTable() {
        val expected =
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

        assertEquals(expected, TextStyleRoles)
    }

    @Test
    fun textRoles_fontSizesMatchThePlanTable() {
        val styles = resolveRoles(DefaultTextStyles, TextStyleRoles, emptyMap())
        val expectedSp: Map<ThemeToken<TextStyle>, Int> =
            mapOf(
                textRoleDisplay to 57,
                textRoleHeroTitle to 28,
                textRoleScreenTitle to 32,
                textRoleModalTitle to 24,
                textRoleTitle to 22,
                textRoleSectionTitle to 12,
                textRoleCardTitle to 16,
                textRoleRowTitle to 16,
                textRoleSubtitle to 14,
                textRoleBody to 16,
                textRoleBodySecondary to 14,
                textRoleCaption to 12,
                textRoleFootnote to 11,
                textRoleEyebrow to 11,
                textRoleButtonLabel to 14,
                textRoleButtonLabelCompact to 12,
                textRoleMetric to 16
            )

        expectedSp.forEach { (role, sp) ->
            assertEquals(sp.sp, styles.getValue(role).fontSize, "font size of ${role.name}")
        }
    }

    @Test
    fun spacingRoles_followThePlanTable() {
        val expected =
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

        assertEquals(expected, SpacingRoles)
    }

    @Test
    fun spacingRoles_valuesMatchThePlanTable() {
        val values = resolveRoles(DefaultSpacing, SpacingRoles, emptyMap())

        assertEquals(16.dp, values[spacingScreenEdge])
        assertEquals(16.dp, values[spacingCardPadding])
        assertEquals(24.dp, values[spacingModalGutter])
        assertEquals(24.dp, values[spacingSectionGap])
        assertEquals(12.dp, values[spacingItemGap])
        assertEquals(12.dp, values[spacingRowIconGap])
        assertEquals(8.dp, values[spacingSectionHeaderGap])
        assertEquals(8.dp, values[spacingInlineIconGap])
        assertEquals(4.dp, values[spacingTitleDetailGap])
    }

    @Test
    fun spacingRawSteps_newStepsHaveTheirValues() {
        val expected: Map<ThemeToken<Dp>, Dp> =
            mapOf(
                spacing2 to 2.dp,
                spacing6 to 6.dp,
                spacing20 to 20.dp
            )

        expected.forEach { (token, dp) ->
            assertEquals(dp, DefaultSpacing[token], "value of ${token.name}")
        }
    }

    @Test
    fun shapeRoles_keepTheirEarlierValues() {
        val values = resolveRoles(DefaultShapes, ShapeRoles, emptyMap())

        assertEquals(RoundedCornerShape(12.dp), values[shapeButton])
        assertEquals(RoundedCornerShape(12.dp), values[shapeCard])
        assertEquals(RoundedCornerShape(8.dp), values[shapeTextField])
        assertEquals(RoundedCornerShape(16.dp), values[shapeBottomSheet])
    }

    @Test
    fun iconSizeRoles_keepTheirEarlierValues() {
        val values = resolveRoles(DefaultIconSizes, IconSizeRoles, emptyMap())

        assertEquals(20.dp, values[iconSizeButton])
        assertEquals(24.dp, values[iconSizeFab])
        assertEquals(24.dp, values[iconSizeAppBar])
        assertEquals(48.dp, values[iconSizeEmptyState])
    }

    @Test
    fun sizes_defaultsMatchThePlanTable() {
        val sizes = resolveSizes(emptyMap())

        assertEquals(48.dp, sizes[sizeControlHeight])
        assertEquals(44.dp, sizes[sizeControlHeightCompact])
        assertEquals(56.dp, sizes[sizeRowMinHeight])
        assertEquals(48.dp, sizes[sizeTouchTarget])
        assertEquals(1.dp, sizes[sizeBorder])
    }

    @Test
    fun opacities_disabledDefaultIs0point4() {
        assertEquals(0.4f, DefaultOpacities[opacityDisabled])
    }

    @Test
    @Suppress("DEPRECATION")
    fun deprecatedSpacingScreenPadding_overrideChangesSpacingScreenEdge() {
        val values = resolveRoles(DefaultSpacing, SpacingRoles, mapOf(spacingScreenPadding to 20.dp))

        assertEquals(spacingScreenEdge, spacingScreenPadding)
        assertEquals(20.dp, values[spacingScreenEdge])
    }

    @Test
    @Suppress("DEPRECATION")
    fun deprecatedSpacingIconPadding_overrideChangesSpacingInlineIconGap() {
        val values = resolveRoles(DefaultSpacing, SpacingRoles, mapOf(spacingIconPadding to 20.dp))

        assertEquals(spacingInlineIconGap, spacingIconPadding)
        assertEquals(20.dp, values[spacingInlineIconGap])
    }

    @Test
    @Suppress("DEPRECATION")
    fun deprecatedSpacingListItemPadding_overrideChangesSpacingCardPadding() {
        val values = resolveRoles(DefaultSpacing, SpacingRoles, mapOf(spacingListItemPadding to 20.dp))

        assertEquals(spacingCardPadding, spacingListItemPadding)
        assertEquals(20.dp, values[spacingCardPadding])
    }

    @Test
    @Suppress("DEPRECATION")
    fun deprecatedSpacingSectionSpacing_overrideChangesSpacingSectionGap() {
        val values = resolveRoles(DefaultSpacing, SpacingRoles, mapOf(spacingSectionSpacing to 20.dp))

        assertEquals(spacingSectionGap, spacingSectionSpacing)
        assertEquals(20.dp, values[spacingSectionGap])
    }

    @Test
    fun shapeRoleDefaults_equalTheirPublicConstants() {
        val values = resolveRoles(DefaultShapes, ShapeRoles, emptyMap())

        assertEquals(FrnkShapes.button, values[shapeButton])
        assertEquals(FrnkShapes.card, values[shapeCard])
        assertEquals(FrnkShapes.textField, values[shapeTextField])
        assertEquals(FrnkShapes.bottomSheet, values[shapeBottomSheet])
    }

    @Test
    fun iconSizeRoleDefaults_equalTheirPublicConstants() {
        val values = resolveRoles(DefaultIconSizes, IconSizeRoles, emptyMap())

        assertEquals(FrnkIconSize.button, values[iconSizeButton])
        assertEquals(FrnkIconSize.fab, values[iconSizeFab])
        assertEquals(FrnkIconSize.appBar, values[iconSizeAppBar])
        assertEquals(FrnkIconSize.emptyState, values[iconSizeEmptyState])
    }

    @Test
    @Suppress("DEPRECATION")
    fun spacingRoleDefaults_equalTheDeprecatedSpacingConstants() {
        val values = resolveRoles(DefaultSpacing, SpacingRoles, emptyMap())

        assertEquals(FrnkSpacing.screenPadding, values[spacingScreenEdge])
        assertEquals(FrnkSpacing.listItemPadding, values[spacingCardPadding])
        assertEquals(FrnkSpacing.sectionSpacing, values[spacingSectionGap])
        assertEquals(FrnkSpacing.iconPadding, values[spacingInlineIconGap])
    }
}