package dev.jdgarita.frnk.ui.scaffolds.sheet

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.jdgarita.frnk.ui.atoms.RobolectricComposeTest
import dev.jdgarita.frnk.ui.atoms.setFrnkContent
import dev.jdgarita.frnk.ui.contract.FrnkComponents
import dev.jdgarita.frnk.ui.contract.FrnkTextRole
import dev.jdgarita.frnk.ui.contract.FrnkTextTone
import dev.jdgarita.frnk.ui.contract.ProvideFrnkComponents
import dev.jdgarita.frnk.ui.contract.TextSpy
import dev.jdgarita.frnk.ui.contract.assertSite
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The sheet header hands its eyebrow, title and body to a replaced text renderer in each of its shapes: leading
 * (the default), centred, title only, and with a picture above. The eyebrow is the accent Eyebrow role, the title
 * is ModalTitle, and the body is BodySecondary.
 */
@OptIn(ExperimentalTestApi::class)
class FrnkSheetHeaderContractTest : RobolectricComposeTest() {
    @Test
    fun leadingHeader_hasAnAccentEyebrow_aModalTitle_andASecondaryBody_allStartAligned() =
        runComposeUiTest {
            val text = TextSpy()
            setFrnkContent {
                ProvideFrnkComponents(components = FrnkComponents(text = text)) {
                    FrnkSheetHeader(title = "Sheet title", eyebrow = "Sheet eyebrow", body = "Sheet body")
                }
            }
            waitForIdle()

            text.seen.assertSite("Sheet eyebrow", FrnkTextRole.Eyebrow, FrnkTextTone.Accent, textAlign = TextAlign.Start)
            text.seen.assertSite("Sheet title", FrnkTextRole.ModalTitle, FrnkTextTone.Strong, textAlign = TextAlign.Start)
            text.seen.assertSite("Sheet body", FrnkTextRole.BodySecondary, FrnkTextTone.Muted, textAlign = TextAlign.Start)
        }

    @Test
    fun centredHeader_centresEveryLine_andKeepsTheSameRolesAndTones() =
        runComposeUiTest {
            val text = TextSpy()
            setFrnkContent {
                ProvideFrnkComponents(components = FrnkComponents(text = text)) {
                    FrnkSheetHeader(
                        eyebrow = "Centred eyebrow",
                        title = "Centred title",
                        body = "Centred body",
                        centered = true
                    )
                }
            }
            waitForIdle()

            text.seen.assertSite("Centred eyebrow", FrnkTextRole.Eyebrow, FrnkTextTone.Accent, textAlign = TextAlign.Center)
            text.seen.assertSite("Centred title", FrnkTextRole.ModalTitle, FrnkTextTone.Strong, textAlign = TextAlign.Center)
            text.seen.assertSite("Centred body", FrnkTextRole.BodySecondary, FrnkTextTone.Muted, textAlign = TextAlign.Center)
        }

    @Test
    fun titleOnly_drawsOnlyTheTitle() =
        runComposeUiTest {
            val text = TextSpy()
            setFrnkContent {
                ProvideFrnkComponents(components = FrnkComponents(text = text)) {
                    FrnkSheetHeader(title = "Only title")
                }
            }
            waitForIdle()

            assertEquals(setOf("Only title"), text.seen.keys)
            text.seen.assertSite("Only title", FrnkTextRole.ModalTitle, FrnkTextTone.Strong, textAlign = TextAlign.Start)
        }

    @Test
    fun aHeaderWithNoText_drawsNothing() =
        runComposeUiTest {
            val text = TextSpy()
            setFrnkContent {
                ProvideFrnkComponents(components = FrnkComponents(text = text)) {
                    FrnkSheetHeader()
                }
            }
            waitForIdle()

            assertTrue(text.seen.isEmpty(), "no eyebrow, title or body means no text reaches the renderer")
        }

    @Test
    fun above_isDrawnBeforeTheEyebrow() =
        runComposeUiTest {
            val text = TextSpy()
            setFrnkContent {
                ProvideFrnkComponents(components = FrnkComponents(text = text)) {
                    FrnkSheetHeader(
                        eyebrow = "Under picture",
                        title = "Picture title",
                        above = { Box(modifier = Modifier.testTag(PICTURE_TAG).size(8.dp)) {} }
                    )
                }
            }
            waitForIdle()

            val pictureTop = onNodeWithTag(PICTURE_TAG).fetchSemanticsNode().positionInRoot.y
            val eyebrowTop = onNodeWithText("Under picture").fetchSemanticsNode().positionInRoot.y
            assertTrue(pictureTop < eyebrowTop, "the picture sits above the eyebrow")
            text.seen.assertSite("Under picture", FrnkTextRole.Eyebrow, FrnkTextTone.Accent, textAlign = TextAlign.Start)
        }

    private companion object {
        const val PICTURE_TAG = "FrnkSheetHeaderContractTest.picture"
    }
}