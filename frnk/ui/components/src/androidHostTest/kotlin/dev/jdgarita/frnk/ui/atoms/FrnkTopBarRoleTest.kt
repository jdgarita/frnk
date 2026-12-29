package dev.jdgarita.frnk.ui.atoms

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import com.composeunstyled.LocalContentColor
import dev.jdgarita.frnk.ui.theme.FrnkIconSource
import dev.jdgarita.frnk.ui.theme.FrnkStringSource
import dev.jdgarita.frnk.ui.theme.FrnkThemeConfig
import dev.jdgarita.frnk.ui.theme.colorOnBackground
import dev.jdgarita.frnk.ui.theme.colorOnPrimary
import dev.jdgarita.frnk.ui.theme.iconSearch
import dev.jdgarita.frnk.ui.theme.textRoleBody
import dev.jdgarita.frnk.ui.theme.textRoleScreenTitle
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The top bars' search text and placeholder read the same text role, and their titles and badge take their colors
 * from the bar's roles, not from the ambient content color.
 */
@OptIn(ExperimentalTestApi::class)
class FrnkTopBarRoleTest : RobolectricComposeTest() {
    private val pro =
        FrnkHeadlineBadge(
            key = "pro",
            label = FrnkStringSource.Raw("PRO"),
            contentDescription = FrnkStringSource.Raw("Upgrade to Pro")
        )

    @Test
    fun overridingTextRoleBody_changesTheTopAppBarPlaceholderAndTheTypedText() =
        runComposeUiTest {
            val query = mutableStateOf("")
            setThemedContent(FrnkThemeConfig(textStyleOverrides = mapOf(textRoleBody to TextStyle(fontSize = 21.sp)))) {
                FrnkTopAppBar(
                    state =
                        FrnkTopAppBarState(
                            title = FrnkStringSource.Raw("Bar"),
                            isSearchActive = true,
                            searchQuery = query.value,
                            searchPlaceholder = "Find things"
                        ),
                    onSearchQueryChange = { query.value = it }
                )
            }
            assertEquals(21.sp, textLayoutOf("Find things").layoutInput.style.fontSize, "placeholder")

            runOnIdle { query.value = "typed words" }
            waitForIdle()

            assertEquals(21.sp, typedTextLayout().layoutInput.style.fontSize, "typed text")
        }

    @Test
    fun overridingTextRoleScreenTitle_changesTheHeadlineSearchPlaceholderAndTheTypedText() =
        runComposeUiTest {
            val query = mutableStateOf("")
            setThemedContent(FrnkThemeConfig(textStyleOverrides = mapOf(textRoleScreenTitle to TextStyle(fontSize = 23.sp)))) {
                FrnkHeadlineTopBar(
                    state = headline(title = "Head placeholder", query = query.value, searching = true),
                    onActionClick = {},
                    onSearchQueryChange = { query.value = it }
                )
            }
            assertEquals(23.sp, textLayoutOf("Head placeholder").layoutInput.style.fontSize, "placeholder")

            runOnIdle { query.value = "typed words" }
            waitForIdle()

            assertEquals(23.sp, typedTextLayout().layoutInput.style.fontSize, "typed text")
        }

    @Test
    fun topAppBarTitle_usesColorOnBackground_underAnotherContentColor() =
        runComposeUiTest {
            setThemedContent(colorConfig()) {
                CompositionLocalProvider(LocalContentColor provides Color.Magenta) {
                    FrnkTopAppBar(state = FrnkTopAppBarState(title = FrnkStringSource.Raw("Bar title")))
                }
            }

            assertEquals(Color.Red, textLayoutOf("Bar title").layoutInput.style.color)
        }

    @Test
    fun headlineTitle_usesColorOnBackground_andBadge_usesColorOnPrimary_underAnotherContentColor() =
        runComposeUiTest {
            setThemedContent(colorConfig()) {
                CompositionLocalProvider(LocalContentColor provides Color.Magenta) {
                    FrnkHeadlineTopBar(state = headline(title = "Head bar", badge = pro), onActionClick = {})
                }
            }

            assertEquals(Color.Red, textLayoutOf("Head bar").layoutInput.style.color, "title")
            assertEquals(Color.Green, textLayoutOf("PRO").layoutInput.style.color, "badge")
        }

    /** The layout of the search field's typed text, found by its set-text action (the field has no text to find it by). */
    private fun ComposeUiTest.typedTextLayout(): TextLayoutResult {
        val action =
            onNode(hasSetTextAction())
                .fetchSemanticsNode()
                .config
                .getOrNull(SemanticsActions.GetTextLayoutResult)
                ?.action
        val getLayout = checkNotNull(action) { "The search field has no text layout" }
        val layouts = mutableListOf<TextLayoutResult>()
        getLayout(layouts)
        return layouts.single()
    }

    private fun colorConfig(): FrnkThemeConfig {
        val palette = mapOf(colorOnBackground to Color.Red, colorOnPrimary to Color.Green)
        return FrnkThemeConfig(lightColorOverrides = palette, darkColorOverrides = palette)
    }

    private fun headline(
        title: String,
        query: String = "",
        badge: FrnkHeadlineBadge? = null,
        searching: Boolean = false
    ) = FrnkHeadlineTopBarState(
        title = FrnkStringSource.Raw(title),
        leading =
            FrnkHeadlineAction(
                key = "menu",
                icon = FrnkIconSource.Token(iconSearch),
                contentDescription = FrnkStringSource.Raw("Menu")
            ),
        badge = badge,
        trailing =
            FrnkHeadlineTrailing.Search(
                isActive = searching,
                query = query,
                openContentDescription = FrnkStringSource.Raw("Search"),
                closeContentDescription = FrnkStringSource.Raw("Close search")
            )
    )
}