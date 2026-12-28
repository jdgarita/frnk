package dev.jdgarita.frnk.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composeunstyled.theme.ThemeToken
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ResolveRolesTest {
    private val rawTest = ThemeToken<Dp>("test_raw")
    private val otherRawTest = ThemeToken<Dp>("test_other_raw")
    private val roleTest = ThemeToken<Dp>("test_role")
    private val siblingTest = ThemeToken<Dp>("test_sibling")
    private val hostOnlyTest = ThemeToken<Dp>("test_host_only")
    private val base = mapOf(rawTest to 8.dp, otherRawTest to 4.dp)
    private val roles = mapOf(roleTest to rawTest, siblingTest to rawTest)
    private val hostOpacityTest = ThemeToken<Float>("test_host_opacity")

    @Test
    fun role_followsItsRawOverride() {
        val result = resolveRoles(base, roles, mapOf(rawTest to 20.dp))

        assertEquals(20.dp, result[rawTest])
        assertEquals(20.dp, result[roleTest])
        assertEquals(20.dp, result[siblingTest])
    }

    @Test
    fun role_ownOverrideWinsOverRawOverride() {
        val result = resolveRoles(base, roles, mapOf(rawTest to 20.dp, roleTest to 30.dp))

        assertEquals(30.dp, result[roleTest])
        assertEquals(20.dp, result[rawTest])
        assertEquals(20.dp, result[siblingTest])
    }

    @Test
    fun roleOverride_leavesSiblingsAndRawAlone() {
        val result = resolveRoles(base, roles, mapOf(roleTest to 30.dp))

        assertEquals(30.dp, result[roleTest])
        assertEquals(8.dp, result[rawTest])
        assertEquals(8.dp, result[siblingTest])
    }

    @Test
    fun rawOverrideOnOtherToken_doesNotMoveRole() {
        val result = resolveRoles(base, roles, mapOf(otherRawTest to 1.dp))

        assertEquals(8.dp, result[roleTest])
        assertEquals(1.dp, result[otherRawTest])
    }

    @Test
    fun hostOnlyToken_passesThroughUnchanged() {
        val result = resolveRoles(base, roles, mapOf(hostOnlyTest to 3.dp))

        assertEquals(3.dp, result[hostOnlyTest])
        assertEquals(8.dp, result[roleTest])
        assertEquals(8.dp, result[rawTest])
    }

    @Test
    fun noOverrides_defaultsUnchanged() {
        val result = resolveRoles(base, roles, emptyMap())

        assertEquals(8.dp, result[rawTest])
        assertEquals(4.dp, result[otherRawTest])
        assertEquals(8.dp, result[roleTest])
        assertEquals(8.dp, result[siblingTest])
        assertEquals(base.keys + roles.keys, result.keys)
    }

    @Test
    fun emptyInputs_giveEmptyMap() {
        val result = resolveRoles<Dp>(emptyMap(), emptyMap(), emptyMap())

        assertTrue(result.isEmpty())
    }

    @Test
    fun spacingRole_followsRawSpacingOverride() {
        val result = resolveRoles(DefaultSpacing, SpacingRoles, mapOf(spacingMd to 20.dp))

        assertEquals(20.dp, result[spacingScreenEdge])
        assertEquals(20.dp, result[spacingCardPadding])
        assertEquals(12.dp, result[spacingSm])
        assertEquals(12.dp, result[spacingItemGap])
    }

    @Test
    fun spacingRole_ownOverrideLeavesSiblingOnSameRaw() {
        val result = resolveRoles(DefaultSpacing, SpacingRoles, mapOf(spacingScreenEdge to 30.dp))

        assertEquals(30.dp, result[spacingScreenEdge])
        assertEquals(16.dp, result[spacingCardPadding])
        assertEquals(16.dp, result[spacingMd])
    }

    @Test
    fun resolveSizes_touchTarget40_isRaisedTo48() {
        assertEquals(48.dp, resolveSizes(mapOf(sizeTouchTarget to 40.dp))[sizeTouchTarget])
    }

    @Test
    fun resolveSizes_touchTarget47point9_isRaisedTo48() {
        assertEquals(48.dp, resolveSizes(mapOf(sizeTouchTarget to 47.9.dp))[sizeTouchTarget])
    }

    @Test
    fun resolveSizes_touchTarget48_staysAt48() {
        assertEquals(48.dp, resolveSizes(mapOf(sizeTouchTarget to 48.dp))[sizeTouchTarget])
    }

    @Test
    fun resolveSizes_touchTarget56_staysAt56() {
        assertEquals(56.dp, resolveSizes(mapOf(sizeTouchTarget to 56.dp))[sizeTouchTarget])
    }

    @Test
    fun resolveSizes_touchTargetUnspecified_becomes48() {
        assertEquals(48.dp, resolveSizes(mapOf(sizeTouchTarget to Dp.Unspecified))[sizeTouchTarget])
    }

    @Test
    fun resolveSizes_otherSizes_areNotClamped() {
        val result =
            resolveSizes(
                mapOf(
                    sizeControlHeight to 40.dp,
                    sizeControlHeightCompact to 30.dp,
                    sizeRowMinHeight to 10.dp,
                    sizeBorder to 0.5.dp
                )
            )

        assertEquals(40.dp, result[sizeControlHeight])
        assertEquals(30.dp, result[sizeControlHeightCompact])
        assertEquals(10.dp, result[sizeRowMinHeight])
        assertEquals(0.5.dp, result[sizeBorder])
    }

    @Test
    fun resolveLetterCases_everyTextRoleHasACase() {
        val cases = resolveLetterCases(emptyMap())

        assertEquals(TextStyleRoles.size, cases.size)
        TextStyleRoles.keys.forEach { role ->
            assertNotNull(cases[ThemeToken(role.name)], "missing letter case for ${role.name}")
        }
    }

    @Test
    fun resolveLetterCases_onlySectionTitleIsUppercase() {
        val cases = resolveLetterCases(emptyMap())

        val uppercase = cases.filterValues { it == FrnkLetterCase.Uppercase }.keys
        assertEquals(setOf(ThemeToken<FrnkLetterCase>(textRoleSectionTitle.name)), uppercase)
        assertEquals(FrnkLetterCase.Uppercase, cases[ThemeToken(textRoleSectionTitle.name)])
        assertEquals(FrnkLetterCase.AsWritten, cases[ThemeToken(textRoleBody.name)])
        assertEquals(FrnkLetterCase.AsWritten, cases[ThemeToken(textRoleTitle.name)])
    }

    @Test
    fun resolveLetterCases_overrideKeyedByRole_changesOnlyThatRole() {
        val cases = resolveLetterCases(mapOf(textRoleBody to FrnkLetterCase.Uppercase))

        assertEquals(FrnkLetterCase.Uppercase, cases[ThemeToken(textRoleBody.name)])
        assertEquals(FrnkLetterCase.Uppercase, cases[ThemeToken(textRoleSectionTitle.name)])
        assertEquals(FrnkLetterCase.AsWritten, cases[ThemeToken(textRoleTitle.name)])
        assertEquals(FrnkLetterCase.AsWritten, cases[ThemeToken(textRoleCaption.name)])
    }

    @Test
    fun resolveLetterCases_overrideCanTurnSectionTitleBackToAsWritten() {
        val cases = resolveLetterCases(mapOf(textRoleSectionTitle to FrnkLetterCase.AsWritten))

        assertEquals(FrnkLetterCase.AsWritten, cases[ThemeToken(textRoleSectionTitle.name)])
        assertEquals(FrnkLetterCase.AsWritten, cases[ThemeToken(textRoleBody.name)])
    }

    @Test
    fun resolveOpacities_belowZero_becomesZero() {
        assertEquals(0f, resolveOpacities(mapOf(opacityDisabled to -0.5f))[opacityDisabled])
    }

    @Test
    fun resolveOpacities_aboveOne_becomesOne() {
        assertEquals(1f, resolveOpacities(mapOf(opacityDisabled to 1.5f))[opacityDisabled])
    }

    @Test
    fun resolveOpacities_inRange_isUnchanged() {
        assertEquals(0.25f, resolveOpacities(mapOf(opacityDisabled to 0.25f))[opacityDisabled])
    }

    @Test
    fun resolveOpacities_boundsZeroAndOne_areKept() {
        val result = resolveOpacities(mapOf(opacityDisabled to 0f, hostOpacityTest to 1f))

        assertEquals(0f, result[opacityDisabled])
        assertEquals(1f, result[hostOpacityTest])
    }

    @Test
    fun resolveOpacities_nanOnDefaultToken_becomesDefault() {
        assertEquals(0.4f, resolveOpacities(mapOf(opacityDisabled to Float.NaN))[opacityDisabled])
    }

    @Test
    fun resolveOpacities_nanOnHostOnlyToken_becomesOpaque() {
        assertEquals(1f, resolveOpacities(mapOf(hostOpacityTest to Float.NaN))[hostOpacityTest])
    }

    @Test
    fun resolveOpacities_validHostOnlyToken_passesThrough() {
        assertEquals(0.3f, resolveOpacities(mapOf(hostOpacityTest to 0.3f))[hostOpacityTest])
    }
}