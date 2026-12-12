package dev.jdgarita.frnk.ui.bottomnav

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/** Verifies the height behind [FrnkNavBarDefaults.reservedHeight]. 88 dp is what the native iOS 26+ bar needs. */
class ReservedBarHeightTest {
    @Test
    fun without_minimum_it_is_the_bar_plus_the_system_inset() {
        assertEquals(80.dp, reservedBarHeight(bottomSystemInset = 0.dp, minReservedHeight = 0.dp))
        assertEquals(114.dp, reservedBarHeight(bottomSystemInset = 34.dp, minReservedHeight = 0.dp))
    }

    @Test
    fun minimum_applies_without_a_system_inset() {
        assertEquals(88.dp, reservedBarHeight(bottomSystemInset = 0.dp, minReservedHeight = 88.dp))
    }

    @Test
    fun minimum_is_not_added_when_the_system_inset_already_clears_the_bar() {
        assertEquals(100.dp, reservedBarHeight(bottomSystemInset = 20.dp, minReservedHeight = 88.dp))
        assertEquals(114.dp, reservedBarHeight(bottomSystemInset = 34.dp, minReservedHeight = 88.dp))
    }
}