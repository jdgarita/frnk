package dev.jdgarita.frnk.ui.bottomnav

import androidx.compose.ui.unit.dp
import dev.jdgarita.frnk.ui.bottomnav.vendor.NativeBarMinReservedHeight
import dev.jdgarita.frnk.ui.bottomnav.vendor.isNativeTabBarAvailable
import kotlin.test.Test
import kotlin.test.assertEquals

/** Verifies the iOS minimum behind [FrnkNavBarDefaults.reservedHeight]. */
class MinReservedBarHeightTest {
    @Test
    fun native_minimum_is_the_bar_height_plus_its_bottom_margin() {
        assertEquals(68.dp + 20.dp, NativeBarMinReservedHeight)
    }

    @Test
    fun minimum_applies_only_where_the_native_bar_is_drawn() {
        val expected = if (isNativeTabBarAvailable()) NativeBarMinReservedHeight else 0.dp
        assertEquals(expected, MinReservedBarHeight)
    }
}