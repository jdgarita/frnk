package dev.jdgarita.frnk.ui.theme

import com.composeunstyled.theme.ThemeToken
import java.lang.reflect.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Finds the role tokens by reflection on the `FrnkRoleTokensKt` file class, so a role that is declared
 * but missing from its role map fails here. Reading such a role throws at runtime, so without this test
 * the gap shows only when the theme is used.
 */
class FrnkRoleMapCompletenessTest {
    private val roleTokensClass = Class.forName("dev.jdgarita.frnk.ui.theme.FrnkRoleTokensKt")

    /** The public static no-arg getters of the file class that return a [ThemeToken] and start with [prefix]. */
    private fun declaredRoleTokens(prefix: String): Set<ThemeToken<*>> =
        roleTokensClass.declaredMethods
            .filter { Modifier.isStatic(it.modifiers) && it.parameterCount == 0 }
            .filter { it.returnType == ThemeToken::class.java && it.name.startsWith(prefix) }
            .map { it.invoke(null) as ThemeToken<*> }
            .toSet()

    @Test
    fun textRoleGetters_matchTheTextStyleRoleMap() {
        val tokens = declaredRoleTokens("getTextRole")

        assertEquals(17, tokens.size, "number of text role tokens found")
        assertEquals(TextStyleRoles.keys, tokens)
    }

    @Test
    fun spacingGetters_matchTheSpacingRoleMap() {
        val tokens = declaredRoleTokens("getSpacing")

        assertEquals(9, tokens.size, "number of spacing role tokens found")
        assertEquals(SpacingRoles.keys, tokens)
    }
}