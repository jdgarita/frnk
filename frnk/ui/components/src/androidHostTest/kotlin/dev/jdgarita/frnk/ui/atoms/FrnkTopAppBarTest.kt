package dev.jdgarita.frnk.ui.atoms

import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import com.composables.icons.lucide.House
import com.composables.icons.lucide.Lucide
import dev.jdgarita.frnk.ui.theme.FrnkIconSource
import dev.jdgarita.frnk.ui.theme.FrnkStringSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class FrnkTopAppBarTest : RobolectricComposeTest() {
    private val searchAction = FrnkTopAppBarAction(icon = FrnkIconSource.Vector(Lucide.House), contentDescription = "Search")
    private val placeholder = "Search notes"

    @Test
    fun titleMode_showsTitleAndAction() =
        runComposeUiTest {
            setFrnkContent {
                FrnkTopAppBar(
                    state =
                        FrnkTopAppBarState(
                            title = FrnkStringSource.Raw("Settings"),
                            actions = listOf(searchAction),
                            applyStatusBarPadding = false
                        )
                )
            }
            onNodeWithText("Settings").assertIsDisplayed()
            onNodeWithContentDescription("Search").assertIsDisplayed()
        }

    @Test
    fun searchMode_replacesTitleWithSearchAffordances() =
        runComposeUiTest {
            setFrnkContent {
                FrnkTopAppBar(
                    state =
                        FrnkTopAppBarState(
                            title = FrnkStringSource.Raw("Settings"),
                            actions = listOf(searchAction),
                            isSearchActive = true,
                            searchPlaceholder = placeholder,
                            applyStatusBarPadding = false
                        )
                )
            }
            // Title + the trigger action are swapped out for the search field chrome.
            onNodeWithText("Settings").assertDoesNotExist()
            onNodeWithContentDescription("Search").assertDoesNotExist()
            onNodeWithContentDescription("Close search").assertIsDisplayed()
            onNodeWithText(placeholder).assertIsDisplayed()
        }

    @Test
    fun searchMode_emptyQuery_hidesClearButton() =
        runComposeUiTest {
            setFrnkContent {
                FrnkTopAppBar(
                    state =
                        FrnkTopAppBarState(
                            title = FrnkStringSource.Raw("Settings"),
                            isSearchActive = true,
                            searchQuery = "",
                            searchPlaceholder = placeholder,
                            applyStatusBarPadding = false
                        )
                )
            }
            // Assert we're actually in search mode (not silently fallen back to the title layout),
            // then that the clear button is absent for an empty query.
            onNodeWithContentDescription("Close search").assertIsDisplayed()
            onNodeWithContentDescription("Clear search").assertDoesNotExist()
        }

    @Test
    fun searchMode_nonEmptyQuery_showsClearButtonAndHidesPlaceholder() =
        runComposeUiTest {
            setFrnkContent {
                FrnkTopAppBar(
                    state =
                        FrnkTopAppBarState(
                            title = FrnkStringSource.Raw("Settings"),
                            isSearchActive = true,
                            searchQuery = "kotlin",
                            searchPlaceholder = placeholder,
                            applyStatusBarPadding = false
                        )
                )
            }
            onNodeWithContentDescription("Clear search").assertIsDisplayed()
            onNodeWithText(placeholder).assertDoesNotExist()
        }

    @Test
    fun searchField_withText_keepsThePlaceholderAsItsNameAndStillReadsTheText() =
        runComposeUiTest {
            lateinit var view: View
            setFrnkContent {
                view = LocalView.current
                FrnkTopAppBar(
                    state =
                        FrnkTopAppBarState(
                            title = FrnkStringSource.Raw("Settings"),
                            isSearchActive = true,
                            searchQuery = "kotlin",
                            searchPlaceholder = placeholder,
                            applyStatusBarPadding = false
                        )
                )
            }

            val field = onNode(hasSetTextAction()).assertContentDescriptionEquals(placeholder).fetchSemanticsNode()
            assertEquals("kotlin", field.config.getOrNull(SemanticsProperties.EditableText)?.text)

            // TalkBack reads a field's contentDescription instead of its text, so the name must be a child.
            val child = onNodeWithContentDescription(placeholder, useUnmergedTree = true).fetchSemanticsNode()
            runOnIdle {
                val fieldInfo = assertNotNull(view.accessibilityNodeFor(field))
                assertEquals("kotlin", fieldInfo.text.toString())
                assertNull(fieldInfo.contentDescription)
                assertEquals(true, fieldInfo.isEditable)
                assertEquals(placeholder, assertNotNull(view.accessibilityNodeFor(child)).contentDescription)
            }
        }

    @Test
    fun searchField_empty_hasThePlaceholderAsItsNameOnce() =
        runComposeUiTest {
            setFrnkContent {
                FrnkTopAppBar(
                    state =
                        FrnkTopAppBarState(
                            title = FrnkStringSource.Raw("Settings"),
                            isSearchActive = true,
                            searchPlaceholder = placeholder,
                            applyStatusBarPadding = false
                        )
                )
            }

            val field = onNode(hasSetTextAction()).fetchSemanticsNode()
            assertEquals(listOf(placeholder), field.config.getOrNull(SemanticsProperties.Text)?.map { it.text })
            assertNull(field.config.getOrNull(SemanticsProperties.ContentDescription))
        }

    @Test
    fun typingInSearchField_streamsQueryChange() =
        runComposeUiTest {
            var lastQuery = ""
            setFrnkContent {
                // A genuinely controlled field: the state updates from onSearchQueryChange, mirroring
                // real host usage. This keeps the test correct whether the test runtime executes input
                // immediately (v1 runComposeUiTest) or queues it (v2) — it doesn't rely on a static value.
                var query by remember { mutableStateOf("") }
                FrnkTopAppBar(
                    state =
                        FrnkTopAppBarState(
                            title = FrnkStringSource.Raw("Settings"),
                            isSearchActive = true,
                            searchQuery = query,
                            searchPlaceholder = placeholder,
                            applyStatusBarPadding = false
                        ),
                    onSearchQueryChange = {
                        query = it
                        lastQuery = it
                    }
                )
            }

            onNode(hasSetTextAction()).performTextInput("abc")

            assertEquals("abc", lastQuery)
        }

    @Test
    fun clearButton_emitsEmptyQuery() =
        runComposeUiTest {
            var lastQuery: String? = null
            setFrnkContent {
                FrnkTopAppBar(
                    state =
                        FrnkTopAppBarState(
                            title = FrnkStringSource.Raw("Settings"),
                            isSearchActive = true,
                            searchQuery = "kotlin",
                            searchPlaceholder = placeholder,
                            applyStatusBarPadding = false
                        ),
                    onSearchQueryChange = { lastQuery = it }
                )
            }

            onNodeWithContentDescription("Clear search").performClick()

            assertEquals("", lastQuery)
        }

    @Test
    fun closeButton_invokesOnSearchClose() =
        runComposeUiTest {
            var closed = false
            setFrnkContent {
                FrnkTopAppBar(
                    state =
                        FrnkTopAppBarState(
                            title = FrnkStringSource.Raw("Settings"),
                            isSearchActive = true,
                            searchPlaceholder = placeholder,
                            applyStatusBarPadding = false
                        ),
                    onSearchClose = { closed = true }
                )
            }

            onNodeWithContentDescription("Close search").performClick()

            assertEquals(true, closed)
        }
}