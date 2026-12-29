package dev.jdgarita.frnk.monetization.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.composeunstyled.ProvideContentColor
import com.composeunstyled.theme.Theme
import dev.jdgarita.frnk.monetization.ProProduct
import dev.jdgarita.frnk.ui.atoms.FrnkButton
import dev.jdgarita.frnk.ui.atoms.FrnkButtonState
import dev.jdgarita.frnk.ui.atoms.FrnkIcon
import dev.jdgarita.frnk.ui.atoms.FrnkIconState
import dev.jdgarita.frnk.ui.atoms.FrnkText
import dev.jdgarita.frnk.ui.atoms.FrnkTextState
import dev.jdgarita.frnk.ui.contract.FrnkButtonEmphasis
import dev.jdgarita.frnk.ui.contract.FrnkTextRole
import dev.jdgarita.frnk.ui.contract.FrnkTextTone
import dev.jdgarita.frnk.ui.mvi.CommonUiEffect
import dev.jdgarita.frnk.ui.mvi.FrnkScreen
import dev.jdgarita.frnk.ui.scaffolds.FrnkFullScreenScaffold
import dev.jdgarita.frnk.ui.theme.colorOnSurface
import dev.jdgarita.frnk.ui.theme.colorOutline
import dev.jdgarita.frnk.ui.theme.colorPrimary
import dev.jdgarita.frnk.ui.theme.colorSurface
import dev.jdgarita.frnk.ui.theme.colors
import dev.jdgarita.frnk.ui.theme.iconCheck
import dev.jdgarita.frnk.ui.theme.iconSizeLg
import dev.jdgarita.frnk.ui.theme.iconSizeSm
import dev.jdgarita.frnk.ui.theme.iconSizes
import dev.jdgarita.frnk.ui.theme.iconUpgrade
import dev.jdgarita.frnk.ui.theme.icons
import dev.jdgarita.frnk.ui.theme.shapeCard
import dev.jdgarita.frnk.ui.theme.shapes
import dev.jdgarita.frnk.ui.theme.sizeBorder
import dev.jdgarita.frnk.ui.theme.sizes
import dev.jdgarita.frnk.ui.theme.spacing
import dev.jdgarita.frnk.ui.theme.spacingCardPadding
import dev.jdgarita.frnk.ui.theme.spacingItemGap
import dev.jdgarita.frnk.ui.theme.spacingLg
import dev.jdgarita.frnk.ui.theme.spacingMd
import dev.jdgarita.frnk.ui.theme.spacingRowIconGap
import dev.jdgarita.frnk.ui.theme.spacingSectionGap
import dev.jdgarita.frnk.ui.theme.spacingSm
import dev.jdgarita.frnk.ui.theme.spacingTitleDetailGap
import dev.jdgarita.frnk.ui.theme.spacingXs
import dev.jdgarita.frnk.ui.theme.spacingXxs
import dev.jdgarita.frnk.ui.theme.stringAppName
import dev.jdgarita.frnk.ui.theme.stringPaywallContinue
import dev.jdgarita.frnk.ui.theme.stringPaywallEmpty
import dev.jdgarita.frnk.ui.theme.stringPaywallFreeTrialBadge
import dev.jdgarita.frnk.ui.theme.stringPaywallPrivacy
import dev.jdgarita.frnk.ui.theme.stringPaywallRestoring
import dev.jdgarita.frnk.ui.theme.stringPaywallStartTrial
import dev.jdgarita.frnk.ui.theme.stringPaywallTerms
import dev.jdgarita.frnk.ui.theme.stringPaywallTitlePrefix
import dev.jdgarita.frnk.ui.theme.stringPerMonthSuffix
import dev.jdgarita.frnk.ui.theme.stringProName
import dev.jdgarita.frnk.ui.theme.stringRestorePurchases
import dev.jdgarita.frnk.ui.theme.stringRetry
import dev.jdgarita.frnk.ui.theme.strings
import org.koin.compose.viewmodel.koinViewModel

/**
 * The toolkit's basic paywall — a full screen of stacked, selectable plan cards over a frnk-owned
 * [PaywallViewModel]. Hosts can ship their own paywall instead; this is mounted via
 * [frnkPaywallNavigation] so the toolkit owns the route.
 *
 * @param source analytics source (where the paywall was opened from).
 * @param features short benefit bullets shown above the plans (host-supplied).
 * @param dismissible `false` presents a **hard paywall**: no ✕, system back (and the iOS back swipe) is
 * swallowed — even under a `FrnkNavDisplay`, whose pop it pre-empts — and [PaywallIntent.Close] is
 * ignored, so only a purchase, a restore or the silent receipt sync that finds Pro emits
 * [PaywallEffect.Dismiss]. With `ObserveProStatusUseCase` bound (`monetizationModule`) it also closes as soon
 * as the customer becomes Pro any other way; a pending purchase keeps it up with a "pending" message. Read
 * once per presentation (it travels in [PaywallArguments]); a hard presentation gets its own ViewModel key.
 * @param legalLinks the host's Terms / Privacy URLs: when set, the footer's "Terms · Privacy" become
 * links opened through `LocalUriHandler`; when `null` the footer stays plain text.
 * @param onLegalLinkClick called when a legal link is tapped, before it opens (and even if opening then fails) —
 * the host's analytics hook, so record it as "tapped".
 * @param planDisclosure the host's line under the CTA for the selected plan (trial / renewal terms, e.g.
 * "7 days free, then $4.99/month. Cancel anytime."), composed only while a plan is selected; `null`
 * renders nothing there.
 */
@Composable
fun PaywallScreen(
    source: String,
    features: List<String>,
    modifier: Modifier = Modifier,
    vmKey: String? = null,
    dismissible: Boolean = true,
    legalLinks: PaywallLegalLinks? = null,
    onLegalLinkClick: (PaywallLegalLink) -> Unit = {},
    planDisclosure: (@Composable (ProProduct) -> Unit)? = null,
    onEffect: (PaywallEffect) -> Unit = {}
) {
    // The mode is read once per ViewModel (PaywallArguments attach once), so a hard and a soft presentation
    // never share one: the ✕ the screen shows and the Close the ViewModel honours always agree.
    val vm: PaywallViewModel = koinViewModel(key = if (dismissible) vmKey else "${vmKey ?: "frnk-paywall"}#hard")
    PaywallScreen(
        viewModel = vm,
        source = source,
        features = features,
        modifier = modifier,
        dismissible = dismissible,
        legalLinks = legalLinks,
        onLegalLinkClick = onLegalLinkClick,
        planDisclosure = planDisclosure,
        onEffect = onEffect
    )
}

/** [PaywallScreen] over a given [viewModel] — the public overload resolves it from Koin. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun PaywallScreen(
    viewModel: PaywallViewModel,
    source: String,
    features: List<String>,
    modifier: Modifier = Modifier,
    dismissible: Boolean = true,
    legalLinks: PaywallLegalLinks? = null,
    onLegalLinkClick: (PaywallLegalLink) -> Unit = {},
    planDisclosure: (@Composable (ProProduct) -> Unit)? = null,
    onEffect: (PaywallEffect) -> Unit = {}
) {
    FrnkScreen(
        viewModel = viewModel,
        arguments = PaywallArguments(source = source, dismissible = dismissible),
        onEffect = { effect ->
            when (effect) {
                is PaywallEffect -> onEffect(effect)
                // FrnkScreen installs a BackHandler that routes system back to CommonUiEffect.DidPressBack;
                // treat it as a close so the paywall dismisses on back, mirroring the ✕ (the ViewModel
                // ignores it on a hard paywall).
                is CommonUiEffect.DidPressBack -> viewModel.send(PaywallIntent.Close)
                else -> Unit
            }
        }
    ) { state ->
        // A hard paywall swallows back. Registered inside the screen, it outranks the handlers above it —
        // a FrnkNavDisplay's pop, FrnkScreen's own — on Android and on iOS (the back swipe) alike.
        BackHandler(enabled = !dismissible) {}
        FrnkFullScreenScaffold(
            onCloseClick = { viewModel.send(PaywallIntent.Close) },
            modifier = modifier,
            contentPadding = PaddingValues(Theme[spacing][spacingLg]),
            showCloseButton = dismissible
        ) { padding ->
            // The scaffold folds safe-area insets + the close-button band into `padding`; applying it as
            // the scroll's contentPadding makes the header clear the ✕ and the list scroll under it.
            PaywallScreenContent(
                state = state,
                features = features,
                onIntent = viewModel::send,
                contentPadding = padding,
                legalLinks = legalLinks,
                onLegalLinkClick = onLegalLinkClick,
                planDisclosure = planDisclosure
            )
        }
    }
}

/**
 * Stateless paywall body — header, feature checklist, plan cards, CTA, the host's [planDisclosure],
 * restore + legal. [legalLinks], [onLegalLinkClick] and [planDisclosure] are as on [PaywallScreen].
 */
@Composable
fun PaywallScreenContent(
    state: PaywallScreenState,
    features: List<String>,
    onIntent: (PaywallIntent) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(Theme[spacing][spacingLg]),
    legalLinks: PaywallLegalLinks? = null,
    onLegalLinkClick: (PaywallLegalLink) -> Unit = {},
    planDisclosure: (@Composable (ProProduct) -> Unit)? = null
) {
    val title = "${Theme[strings][stringPaywallTitlePrefix]} ${Theme[strings][stringAppName]} ${Theme[strings][stringProName]}"
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(Theme[spacing][spacingSectionGap])
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Theme[spacing][spacingSm]),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FrnkIcon(
                state =
                    FrnkIconState.Content(
                        imageVector = Theme[icons][iconUpgrade],
                        contentDescription = null,
                        size = Theme[iconSizes][iconSizeLg],
                        tint = colorPrimary
                    )
            )
            FrnkText(state = FrnkTextState.Content(text = title, role = FrnkTextRole.ModalTitle))
        }

        if (features.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(Theme[spacing][spacingItemGap])) {
                features.forEach { FeatureRow(text = it) }
            }
        }

        when {
            state.isLoading -> repeat(2) { SkeletonCard() }
            state.products.isEmpty() ->
                Column(verticalArrangement = Arrangement.spacedBy(Theme[spacing][spacingItemGap])) {
                    FrnkText(
                        state =
                            FrnkTextState.Content(
                                text = Theme[strings][stringPaywallEmpty],
                                role = FrnkTextRole.Body,
                                tone = FrnkTextTone.Muted
                            )
                    )
                    // Never a dead end — a hard paywall has no other way past failed offerings.
                    FrnkButton(
                        state =
                            FrnkButtonState.Content(
                                text = Theme[strings][stringRetry],
                                emphasis = FrnkButtonEmphasis.Medium
                            ),
                        onClick = { onIntent(PaywallIntent.Retry) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            else ->
                Column(verticalArrangement = Arrangement.spacedBy(Theme[spacing][spacingItemGap])) {
                    state.products.forEach { product ->
                        PaywallProductCard(
                            product = product,
                            selected = product.id == state.selectedProductId,
                            onClick = { onIntent(PaywallIntent.ProductSelected(product.id)) }
                        )
                    }
                }
        }

        val ctaText =
            if (state.selectedProduct?.hasFreeTrial == true) {
                Theme[strings][stringPaywallStartTrial]
            } else {
                Theme[strings][stringPaywallContinue]
            }
        FrnkButton(
            state =
                FrnkButtonState.Content(
                    text = ctaText,
                    emphasis = FrnkButtonEmphasis.High,
                    enabled = state.selectedProductId != null && !state.isPurchasing
                ),
            onClick = { onIntent(PaywallIntent.Purchase) },
            modifier = Modifier.fillMaxWidth()
        )

        val selected = state.selectedProduct
        if (planDisclosure != null && selected != null) planDisclosure(selected)

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Theme[spacing][spacingXxs])
        ) {
            FrnkButton(
                state =
                    FrnkButtonState.Content(
                        text =
                            if (state.isRestoring) {
                                Theme[strings][stringPaywallRestoring]
                            } else {
                                Theme[strings][stringRestorePurchases]
                            },
                        emphasis = FrnkButtonEmphasis.Low,
                        enabled = !state.isRestoring
                    ),
                onClick = { onIntent(PaywallIntent.Restore) }
            )
            PaywallLegalFooter(links = legalLinks, onLegalLinkClick = onLegalLinkClick)
        }
    }
}

/** "Terms · Privacy": plain text, or — given the host's [links] — two links opened via `LocalUriHandler`. */
@Composable
private fun PaywallLegalFooter(
    links: PaywallLegalLinks?,
    onLegalLinkClick: (PaywallLegalLink) -> Unit
) {
    val terms = Theme[strings][stringPaywallTerms]
    val privacy = Theme[strings][stringPaywallPrivacy]
    if (links == null) {
        FrnkText(
            state =
                FrnkTextState.Content(text = "$terms · $privacy", role = FrnkTextRole.Footnote, tone = FrnkTextTone.Muted)
        )
        return
    }
    val uriHandler = LocalUriHandler.current
    val open = { link: PaywallLegalLink ->
        onLegalLinkClick(link)
        // AndroidUriHandler throws when nothing can open the URL; a host that wants to say so provides
        // its own UriHandler. The paywall itself must never crash on a legal link.
        runCatching { uriHandler.openUri(links.urlFor(link)) }
        Unit
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        PaywallLegalLinkText(text = terms, onClick = { open(PaywallLegalLink.Terms) })
        FrnkText(state = FrnkTextState.Content(text = "·", role = FrnkTextRole.Footnote, tone = FrnkTextTone.Muted))
        PaywallLegalLinkText(text = privacy, onClick = { open(PaywallLegalLink.Privacy) })
    }
}

@Composable
private fun PaywallLegalLinkText(
    text: String,
    onClick: () -> Unit
) {
    FrnkText(
        state = FrnkTextState.Content(text = text, role = FrnkTextRole.Footnote, tone = FrnkTextTone.Accent),
        modifier =
            Modifier
                .clip(Theme[shapes][shapeCard])
                .clickable(role = Role.Button, onClick = onClick)
                .padding(Theme[spacing][spacingXs])
    )
}

@Composable
private fun FeatureRow(text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Theme[spacing][spacingRowIconGap]),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FrnkIcon(
            state =
                FrnkIconState.Content(
                    imageVector = Theme[icons][iconCheck],
                    contentDescription = null,
                    size = Theme[iconSizes][iconSizeSm],
                    tint = colorPrimary
                )
        )
        FrnkText(state = FrnkTextState.Content(text = text, role = FrnkTextRole.Body))
    }
}

@Composable
private fun PaywallProductCard(
    product: ProProduct,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(Theme[shapes][shapeCard])
                .border(
                    width = if (selected) 2.dp else Theme[sizes][sizeBorder],
                    color = if (selected) Theme[colors][colorPrimary] else Theme[colors][colorOutline],
                    shape = Theme[shapes][shapeCard]
                ).background(Theme[colors][colorSurface])
                .clickable { onClick() }
                .padding(Theme[spacing][spacingCardPadding]),
        horizontalArrangement = Arrangement.spacedBy(Theme[spacing][spacingMd]),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // The card paints its own fill, so its text takes the color that goes with it.
        ProvideContentColor(Theme[colors][colorOnSurface]) {
            RadioDot(selected = selected)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Theme[spacing][spacingTitleDetailGap])) {
                FrnkText(state = FrnkTextState.Content(text = product.title, role = FrnkTextRole.CardTitle))
                product.pricePerMonthFormatted?.let { perMonth ->
                    FrnkText(
                        state =
                            FrnkTextState.Content(
                                text = "$perMonth${Theme[strings][stringPerMonthSuffix]}",
                                role = FrnkTextRole.Caption,
                                tone = FrnkTextTone.Muted
                            )
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(Theme[spacing][spacingTitleDetailGap])) {
                FrnkText(state = FrnkTextState.Content(text = product.priceFormatted, role = FrnkTextRole.Metric))
                val badge = product.badge ?: if (product.hasFreeTrial) Theme[strings][stringPaywallFreeTrialBadge] else null
                badge?.let {
                    FrnkText(state = FrnkTextState.Content(text = it, role = FrnkTextRole.Footnote, tone = FrnkTextTone.Accent))
                }
            }
        }
    }
}

@Composable
private fun RadioDot(selected: Boolean) {
    Box(
        modifier =
            Modifier
                .size(20.dp)
                .clip(CircleShape)
                .border(
                    width = 2.dp,
                    color = if (selected) Theme[colors][colorPrimary] else Theme[colors][colorOutline],
                    shape = CircleShape
                ),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Theme[colors][colorPrimary]))
        }
    }
}

@Composable
private fun SkeletonCard() {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(Theme[shapes][shapeCard])
                .border(width = Theme[sizes][sizeBorder], color = Theme[colors][colorOutline], shape = Theme[shapes][shapeCard])
                .padding(Theme[spacing][spacingCardPadding])
    ) {
        // As tall as the plan name it stands for at the default font scale. It does not grow with larger text.
        FrnkText(state = FrnkTextState.Skeleton, modifier = Modifier.height(24.dp))
    }
}