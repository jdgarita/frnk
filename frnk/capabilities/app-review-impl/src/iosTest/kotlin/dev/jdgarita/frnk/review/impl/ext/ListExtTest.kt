package dev.jdgarita.frnk.review.impl.ext

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The scene choice of `StoreKitAppReviewGateway`. A test cannot create a `UIWindowScene`. */
class ListExtTest {
    @Test
    fun a_preferred_element_wins_over_an_earlier_one() {
        assertEquals("key", listOf("first", "key").preferring { it == "key" })
    }

    @Test
    fun without_a_preferred_element_it_is_the_first() {
        assertEquals("first", listOf("first", "second").preferring { false })
    }

    @Test
    fun an_empty_list_has_none() {
        assertNull(emptyList<String>().preferring { true })
    }
}