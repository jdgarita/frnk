package dev.jdgarita.frnk.monetization.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.composeunstyled.ProvideContentColor
import dev.jdgarita.frnk.monetization.ProPlan
import dev.jdgarita.frnk.monetization.ProProduct
import dev.jdgarita.frnk.ui.contract.ButtonSpy
import dev.jdgarita.frnk.ui.contract.FrnkButtonEmphasis
import dev.jdgarita.frnk.ui.contract.FrnkComponents
import dev.jdgarita.frnk.ui.contract.FrnkTextRole
import dev.jdgarita.frnk.ui.contract.FrnkTextTone
import dev.jdgarita.frnk.ui.contract.ProvideFrnkComponents
import dev.jdgarita.frnk.ui.contract.SKELETON_TAG
import dev.jdgarita.frnk.ui.contract.TextSpy
import dev.jdgarita.frnk.ui.contract.assertSite
import dev.jdgarita.frnk.ui.theme.FrnkLanguage
import dev.jdgarita.frnk.ui.theme.FrnkTheme
import dev.jdgarita.frnk.ui.theme.FrnkThemeConfig
import dev.jdgarita.frnk.ui.theme.colorOnSurface
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * [PaywallScreenContent] hands its texts and buttons to a replaced renderer with the role, tone and emphasis the
 * plan gives each one. It also keeps its behaviour: the disabled purchase and restore buttons send nothing, a plan
 * card is one clickable node, and the legal links are buttons with their names.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
@Config(sdk = [34], qualifiers = "w390dp-h844dp")
class PaywallScreenContentComponentsTest {
    private val theme = FrnkThemeConfig(language = FrnkLanguage.En)

    private val monthly = ProProduct("monthly", ProPlan.Monthly, "Monthly", "\$4.99", "\$4.99")
    private val lifetime = ProProduct("lifetime", ProPlan.Lifetime, "Lifetime", "\$99.99")
    private val loaded =
        PaywallScreenState(title = "Title", subtitle = "Subtitle", products = listOf(monthly, lifetime), isLoading = false)

    private fun ComposeUiTest.setPaywall(
        components: FrnkComponents,
        state: () -> PaywallScreenState,
        intents: MutableList<PaywallIntent> = mutableListOf(),
        features: List<String> = emptyList(),
        legalLinks: PaywallLegalLinks? = null
    ) {
        setContent {
            FrnkTheme(config = theme) {
                ProvideFrnkComponents(components = components) {
                    PaywallScreenContent(
                        state = state(),
                        features = features,
                        onIntent = { intents += it },
                        legalLinks = legalLinks
                    )
                }
            }
        }
        waitForIdle()
    }

    @Test
    fun theHeading_isModalTitleInherit_thePlanNames_areCardTitles_andThePrices_areMetric() =
        runComposeUiTest {
            val text = TextSpy()
            setPaywall(FrnkComponents(text = text), { loaded })

            val heading = text.seen.values.single { it.role == FrnkTextRole.ModalTitle }
            assertEquals(FrnkTextTone.Inherit, heading.tone)
            text.seen.assertSite("Monthly", FrnkTextRole.CardTitle, FrnkTextTone.Inherit)
            text.seen.assertSite("Lifetime", FrnkTextRole.CardTitle, FrnkTextTone.Inherit)
            text.seen.assertSite("\$4.99", FrnkTextRole.Metric, FrnkTextTone.Inherit)
            text.seen.assertSite("\$99.99", FrnkTextRole.Metric, FrnkTextTone.Inherit)
        }

    @Test
    fun aPlanCard_drawsItsNameAndPriceInColorOnSurface_underAnotherContentColor() =
        runComposeUiTest {
            val text = TextSpy()
            val onSurface = mapOf(colorOnSurface to Color.Green)
            setContent {
                FrnkTheme(config = theme.copy(lightColorOverrides = onSurface, darkColorOverrides = onSurface)) {
                    ProvideContentColor(Color.Red) {
                        ProvideFrnkComponents(components = FrnkComponents(text = text)) {
                            PaywallScreenContent(state = loaded, features = listOf("Feature one"), onIntent = {})
                        }
                    }
                }
            }
            waitForIdle()

            listOf("Monthly", "\$4.99", "Lifetime", "\$99.99").forEach { label ->
                assertEquals(Color.Green, text.contentColors[label], "content color of \"$label\"")
            }
            // Outside a card the ambient color still applies, so the test really runs under another one.
            assertEquals(Color.Red, text.contentColors["Feature one"])
        }

    @Test
    fun thePerMonthLine_isCaptionMuted() =
        runComposeUiTest {
            val text = TextSpy()
            setPaywall(FrnkComponents(text = text), { loaded })

            // The per-month line is the monthly price with the suffix, so its text is not the bare price.
            val perMonth = text.seen.keys.single { it.startsWith("\$4.99") && it != "\$4.99" }
            text.seen.assertSite(perMonth, FrnkTextRole.Caption, FrnkTextTone.Muted)
        }

    @Test
    fun anExplicitBadge_isFootnoteAccent_andReplacesTheFreeTrialFallback() =
        runComposeUiTest {
            val text = TextSpy()
            val yearly = ProProduct("yearly", ProPlan.Monthly, "Yearly", "\$39.99", hasFreeTrial = true, badge = "Best value")
            setPaywall(FrnkComponents(text = text), { loaded.copy(products = listOf(yearly)) })

            text.seen.assertSite("Best value", FrnkTextRole.Footnote, FrnkTextTone.Accent)
            assertEquals(1, text.seen.values.count { it.role == FrnkTextRole.Footnote && it.tone == FrnkTextTone.Accent })
        }

    @Test
    fun aFreeTrialWithNoBadge_drawsTheTrialBadge_asFootnoteAccent() =
        runComposeUiTest {
            val text = TextSpy()
            val trial = ProProduct("trial", ProPlan.Monthly, "Trial", "\$4.99", hasFreeTrial = true)
            setPaywall(FrnkComponents(text = text), { loaded.copy(products = listOf(trial), selectedProductId = "trial") })

            val badges = text.seen.filterValues { it.role == FrnkTextRole.Footnote && it.tone == FrnkTextTone.Accent }
            assertEquals(1, badges.size, "the free-trial badge is drawn once")
        }

    @Test
    fun theFeatures_areBodyInherit_andTheEmptyMessage_isBodyMuted() =
        runComposeUiTest {
            val text = TextSpy()
            setPaywall(
                FrnkComponents(text = text),
                { loaded.copy(products = emptyList()) },
                features = listOf("Feature one")
            )

            text.seen.assertSite("Feature one", FrnkTextRole.Body, FrnkTextTone.Inherit)
            val mutedBodies = text.seen.values.count { it.role == FrnkTextRole.Body && it.tone == FrnkTextTone.Muted }
            assertEquals(1, mutedBodies, "the empty message is the one muted body text")
        }

    @Test
    fun withoutLinks_theFinePrint_isFootnoteMuted() =
        runComposeUiTest {
            val text = TextSpy()
            setPaywall(FrnkComponents(text = text), { loaded })

            text.seen.assertSite("Terms · Privacy", FrnkTextRole.Footnote, FrnkTextTone.Muted)
        }

    @Test
    fun withLinks_termsAndPrivacyAreFootnoteAccent_andTheSeparatorIsMuted() =
        runComposeUiTest {
            val text = TextSpy()
            setPaywall(FrnkComponents(text = text), { loaded }, legalLinks = links())

            text.seen.assertSite("Terms", FrnkTextRole.Footnote, FrnkTextTone.Accent)
            text.seen.assertSite("Privacy", FrnkTextRole.Footnote, FrnkTextTone.Accent)
            text.seen.assertSite("·", FrnkTextRole.Footnote, FrnkTextTone.Muted)
        }

    @Test
    fun retry_isMedium_andAsksTheViewModelToLoadAgain() =
        runComposeUiTest {
            val buttons = ButtonSpy()
            val intents = mutableListOf<PaywallIntent>()
            setPaywall(FrnkComponents(button = buttons), { loaded.copy(products = emptyList()) }, intents)

            assertEquals(FrnkButtonEmphasis.Medium, buttons.seen.getValue("Retry").emphasis)
            onNodeWithText("replaced Retry").performClick()

            runOnIdle { assertEquals(listOf<PaywallIntent>(PaywallIntent.Retry), intents) }
        }

    @Test
    fun purchase_isHigh_andDisabledWithNoPlanSelected_soATapSendsNothing() =
        runComposeUiTest {
            val buttons = ButtonSpy()
            val intents = mutableListOf<PaywallIntent>()
            setPaywall(FrnkComponents(button = buttons), { loaded }, intents)

            val cta = buttons.seen.entries.single { it.value.emphasis == FrnkButtonEmphasis.High }
            assertFalse(cta.value.enabled, "no plan is selected, so the purchase is disabled")
            onNodeWithText("replaced ${cta.key}").performClick()

            runOnIdle { assertEquals(emptyList<PaywallIntent>(), intents) }
        }

    @Test
    fun purchase_isEnabledOnceAPlanIsSelected_andSendsPurchase() =
        runComposeUiTest {
            val buttons = ButtonSpy()
            val intents = mutableListOf<PaywallIntent>()
            setPaywall(FrnkComponents(button = buttons), { loaded.copy(selectedProductId = "monthly") }, intents)

            val cta = buttons.seen.entries.single { it.value.emphasis == FrnkButtonEmphasis.High }
            assertTrue(cta.value.enabled)
            onNodeWithText("replaced ${cta.key}").performClick()

            runOnIdle { assertEquals(listOf<PaywallIntent>(PaywallIntent.Purchase), intents) }
        }

    @Test
    fun purchase_isDisabledWhileAPurchaseIsRunning_soATapSendsNothing() =
        runComposeUiTest {
            val buttons = ButtonSpy()
            val intents = mutableListOf<PaywallIntent>()
            setPaywall(
                FrnkComponents(button = buttons),
                { loaded.copy(selectedProductId = "monthly", isPurchasing = true) },
                intents
            )

            val cta = buttons.seen.entries.single { it.value.emphasis == FrnkButtonEmphasis.High }
            assertFalse(cta.value.enabled)
            onNodeWithText("replaced ${cta.key}").performClick()

            runOnIdle { assertEquals(emptyList<PaywallIntent>(), intents) }
        }

    @Test
    fun aFreeTrialPlan_offersATrialCallToAction_notContinue() =
        runComposeUiTest {
            val buttons = ButtonSpy()
            val trial = ProProduct("trial", ProPlan.Monthly, "Trial", "\$4.99", hasFreeTrial = true)
            setPaywall(
                FrnkComponents(button = buttons),
                { loaded.copy(products = listOf(trial), selectedProductId = "trial") }
            )

            val cta = buttons.seen.entries.single { it.value.emphasis == FrnkButtonEmphasis.High }
            assertNotEquals("Continue", cta.key)
        }

    @Test
    fun restore_isLow_andWhileRestoringIsDisabledAndRelabelled() =
        runComposeUiTest {
            val buttons = ButtonSpy()
            val intents = mutableListOf<PaywallIntent>()
            val restoring = mutableStateOf(false)
            setPaywall(FrnkComponents(button = buttons), { loaded.copy(isRestoring = restoring.value) }, intents)

            val idle = buttons.seen.entries.single { it.value.emphasis == FrnkButtonEmphasis.Low }
            assertTrue(idle.value.enabled)
            onNodeWithText("replaced ${idle.key}").performClick()
            runOnIdle { assertEquals(listOf<PaywallIntent>(PaywallIntent.Restore), intents) }

            runOnIdle { restoring.value = true }
            waitForIdle()

            // The map keeps the idle label too, so the restoring one is the Low entry that is not the idle label.
            val busy = buttons.seen.entries.single { it.value.emphasis == FrnkButtonEmphasis.Low && it.key != idle.key }
            assertNotEquals(idle.key, busy.key, "the label changes while restoring")
            assertFalse(busy.value.enabled, "restore is disabled while restoring")
            onNodeWithText("replaced ${busy.key}").performClick()

            runOnIdle { assertEquals(1, intents.count { it == PaywallIntent.Restore }, "no second restore is sent") }
        }

    @Test
    fun loading_drawsTwoSkeletons_withNoText_andEachIs24dpHigh() =
        runComposeUiTest {
            setPaywall(FrnkComponents(text = TextSpy()), { PaywallScreenState(title = "Title", subtitle = "Subtitle") })

            onAllNodes(hasTestTag(SKELETON_TAG)).assertCountEquals(2)
            onAllNodes(hasTestTag(SKELETON_TAG))[0].assertHeightIsEqualTo(24.dp)
            onAllNodes(hasTestTag(SKELETON_TAG))[1].assertHeightIsEqualTo(24.dp)
            onAllNodes(hasTestTag(SKELETON_TAG))[0].assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
            onAllNodes(hasTestTag(SKELETON_TAG))[1].assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
        }

    @Test
    fun aPlanCard_isOneClickableNode_namedByThePlanAndShowingItsPrice() =
        runComposeUiTest {
            val intents = mutableListOf<PaywallIntent>()
            setPaywall(FrnkComponents(text = TextSpy()), { loaded }, intents)

            onNode(hasClickAction() and hasText("Monthly"))
                .assertTextContains("\$4.99", substring = true)
                .performClick()

            runOnIdle { assertEquals(listOf<PaywallIntent>(PaywallIntent.ProductSelected("monthly")), intents) }
        }

    @Test
    fun theLegalLinks_areButtons_namedTermsAndPrivacy_andOpenTheirUrls() =
        runComposeUiTest {
            val opened = mutableListOf<String>()
            val tapped = mutableListOf<PaywallLegalLink>()
            val uriHandler =
                object : UriHandler {
                    override fun openUri(uri: String) {
                        opened += uri
                    }
                }
            setContent {
                FrnkTheme(config = theme) {
                    CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                        ProvideFrnkComponents(components = FrnkComponents(text = TextSpy())) {
                            PaywallScreenContent(
                                state = loaded,
                                features = emptyList(),
                                onIntent = {},
                                legalLinks = links(),
                                onLegalLinkClick = { tapped += it }
                            )
                        }
                    }
                }
            }
            waitForIdle()

            onNode(hasText("Terms") and hasClickAction())
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .assertTextEquals("Terms")
            onNode(hasText("Privacy") and hasClickAction())
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .assertTextEquals("Privacy")
            onNode(hasText("Terms") and hasClickAction()).performClick()
            onNode(hasText("Privacy") and hasClickAction()).performClick()

            runOnIdle {
                assertEquals(listOf(PaywallLegalLink.Terms, PaywallLegalLink.Privacy), tapped)
                assertEquals(listOf(TERMS_URL, PRIVACY_URL), opened)
            }
        }

    private fun links() = PaywallLegalLinks(termsUrl = TERMS_URL, privacyUrl = PRIVACY_URL)

    private companion object {
        const val TERMS_URL = "https://example.com/terms"
        const val PRIVACY_URL = "https://example.com/privacy"
    }
}