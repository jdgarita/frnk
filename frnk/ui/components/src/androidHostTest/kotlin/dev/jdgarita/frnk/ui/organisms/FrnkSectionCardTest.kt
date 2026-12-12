package dev.jdgarita.frnk.ui.organisms

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.runComposeUiTest
import dev.jdgarita.frnk.ui.atoms.FrnkText
import dev.jdgarita.frnk.ui.atoms.FrnkTextState
import dev.jdgarita.frnk.ui.atoms.RobolectricComposeTest
import dev.jdgarita.frnk.ui.atoms.setFrnkContent
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class FrnkSectionCardTest : RobolectricComposeTest() {
    @Test
    fun onlyTheTitleIsAHeading() =
        runComposeUiTest {
            setFrnkContent {
                FrnkSectionCard(rows = listOf("Row"), title = "Account", footnote = "Footnote") { _, item ->
                    FrnkText(FrnkTextState.Body(text = item))
                }
            }

            // `onNode` fails unless exactly one node matches.
            onNode(isHeading()).assertTextEquals("ACCOUNT")
        }
}