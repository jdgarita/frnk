package dev.jdgarita.frnk.demo.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.jdgarita.frnk.monetization.FeatureGate
import dev.jdgarita.frnk.ui.atoms.FrnkButton
import dev.jdgarita.frnk.ui.atoms.FrnkButtonState
import dev.jdgarita.frnk.ui.atoms.FrnkDivider
import dev.jdgarita.frnk.ui.atoms.FrnkDividerState
import dev.jdgarita.frnk.ui.atoms.FrnkText
import dev.jdgarita.frnk.ui.atoms.FrnkTextState
import dev.jdgarita.frnk.ui.contract.FrnkButtonEmphasis
import dev.jdgarita.frnk.ui.contract.FrnkTextRole
import dev.jdgarita.frnk.ui.contract.FrnkTextTone
import dev.jdgarita.frnk.ui.molecules.FrnkLabeledValue
import dev.jdgarita.frnk.ui.molecules.FrnkLabeledValueState
import dev.jdgarita.frnk.ui.mvi.FrnkScreen
import dev.jdgarita.frnk.ui.mvi.UiEffect
import dev.jdgarita.frnk.ui.scaffolds.LocalFrnkBottomBarInset
import dev.jdgarita.frnk.ui.scaffolds.home.FrnkHomeScreen
import dev.jdgarita.frnk.ui.scaffolds.home.HomeArguments
import dev.jdgarita.frnk.ui.theme.FrnkStringSource
import dev.jdgarita.frnk.ui.tokens.FrnkSpacing
import org.koin.compose.viewmodel.koinViewModel

/**
 * The demo's Home tab.
 *
 * Two ViewModels meet here, each with its own effect channel (single-consumer, so exactly one collector
 * apiece): the toolkit's pass-through `HomeViewModel` inside [FrnkHomeScreen] re-emits top-bar
 * interactions to [onEffect], while [DemoHomeViewModel] — the demo's own logic — is bound by
 * [FrnkScreen], which attaches it, collects its state lifecycle-aware, and consumes its
 * [DemoHomeEffect]s. Wiring only the first is what previously dropped every [DemoHomeEffect]: the
 * "Open Paywall" button navigated nowhere and no toast ever appeared.
 *
 * @param onOpenPaywall opens the paywall — the destination behind [DemoHomeEffect.Navigate].
 * @param onEffect receives the *toolkit* scaffold's [HomeEffect][dev.jdgarita.frnk.ui.scaffolds.home.HomeEffect]s.
 */
@Composable
fun HomeScreen(
    onOpenPaywall: () -> Unit,
    onEffect: (uiEffect: UiEffect) -> Unit
) {
    val homeViewModel: DemoHomeViewModel = koinViewModel()
    var message by remember { mutableStateOf<DemoMessage?>(null) }
    var messageCount by remember { mutableStateOf(0L) }

    FrnkScreen(
        viewModel = homeViewModel,
        arguments = DemoHomeArguments,
        onEffect = { uiEffect ->
            when (uiEffect) {
                is DemoHomeEffect.Navigate ->
                    // FeatureGate hands back a route *key* rather than a route so :monetization-api
                    // stays Compose- and nav-free; the host maps it onto its own graph.
                    if (uiEffect.routeKey == FeatureGate.PAYWALL_ROUTE_KEY) onOpenPaywall()

                is DemoHomeEffect.Toast -> {
                    messageCount += 1
                    message = DemoMessage(id = messageCount, text = uiEffect.message)
                }

                else -> Unit
            }
        }
    ) { state ->
        Box(modifier = Modifier.fillMaxSize()) {
            FrnkHomeScreen(
                frnkHomeArguments = HomeArguments(topBarTitle = FrnkStringSource.Raw("Frnk")),
                onEffect = onEffect
            ) {
                Section(title = "1. FeatureGate (Pro = ${state.isPro} via ${state.proSource})") {
                    Column(verticalArrangement = Arrangement.spacedBy(FrnkSpacing.sm)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(FrnkSpacing.sm)) {
                            // Entry point #1 mirror: open the toolkit paywall (also reachable from the
                            // top-right crown action).
                            FrnkButton(
                                state = FrnkButtonState.Content(text = "Open Paywall"),
                                onClick = { homeViewModel.send(DemoHomeIntent.RequestUpgrade) }
                            )
                            FrnkButton(
                                state =
                                    FrnkButtonState.Content(
                                        text = "Restore",
                                        emphasis = FrnkButtonEmphasis.Medium
                                    ),
                                onClick = { homeViewModel.send(DemoHomeIntent.RestorePurchases) }
                            )
                        }
                        // God mode: a frnk-level Pro override (independent of RevenueCat). The toolkit can
                        // reveal a Settings developer section after 7 taps on the version, when the host
                        // supplies a developerSection. This demo does not, so it uses this button.
                        FrnkButton(
                            state =
                                FrnkButtonState.Content(
                                    text = if (state.isGodMode) "God mode: ON" else "God mode: OFF",
                                    emphasis = FrnkButtonEmphasis.Medium
                                ),
                            onClick = { homeViewModel.send(DemoHomeIntent.ToggleGodMode) }
                        )
                    }
                }

                FrnkDivider(state = FrnkDividerState.Horizontal())

                Section(title = "2. Persistence (DemoDatabase — ${state.notes.size} saved)") {
                    FrnkText(
                        state =
                            FrnkTextState.Content(
                                text =
                                    "Demo-owned NoteStore over the demo's Room DemoDatabase, opened through " +
                                        ":data-db-api's DatabaseFactory like a real host schema. Android runs the " +
                                        "real driver (databaseModule + demoNotesModule); DemoKit/iOS binds an " +
                                        "in-memory fake so the framework stays cinterop-free.",
                                role = FrnkTextRole.Body,
                                tone = FrnkTextTone.Muted
                            )
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(FrnkSpacing.sm)) {
                        FrnkButton(
                            state = FrnkButtonState.Content(text = "Add note"),
                            onClick = { homeViewModel.send(DemoHomeIntent.AddNote) }
                        )
                        FrnkButton(
                            state =
                                FrnkButtonState.Content(
                                    text = "Clear",
                                    emphasis = FrnkButtonEmphasis.Medium,
                                    enabled = state.notes.isNotEmpty()
                                ),
                            onClick = { homeViewModel.send(DemoHomeIntent.ClearNotes) }
                        )
                    }
                    if (state.notes.isEmpty()) {
                        FrnkText(
                            state =
                                FrnkTextState.Content(
                                    text = "No notes yet — tap Add note to persist one.",
                                    role = FrnkTextRole.Caption,
                                    tone = FrnkTextTone.Muted
                                )
                        )
                    } else {
                        state.notes.forEach { note ->
                            FrnkText(state = FrnkTextState.Content(text = "• $note", role = FrnkTextRole.Body))
                        }
                    }
                }

                FrnkDivider(state = FrnkDividerState.Horizontal())

                Section(title = "3. Analytics & Crash") {
                    FrnkText(
                        state =
                            FrnkTextState.Content(
                                text =
                                    "AnalyticsTracker + CrashReporter (:analytics-api), mandatory on every host: " +
                                        "PostHog (key ships in frnk) + Sentry (DSN per app), installed by " +
                                        "frnkModules { observability(sentry = …) }. No no-op, no logging fake — " +
                                        "the demo is a real host and boots with real keys.",
                                role = FrnkTextRole.Body,
                                tone = FrnkTextTone.Muted
                            )
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(FrnkSpacing.sm)) {
                        FrnkButton(
                            state = FrnkButtonState.Content(text = "Track event"),
                            onClick = { homeViewModel.send(DemoHomeIntent.TrackEvent) }
                        )
                        FrnkButton(
                            state = FrnkButtonState.Content(text = "User property", emphasis = FrnkButtonEmphasis.Medium),
                            onClick = { homeViewModel.send(DemoHomeIntent.SetUserProperty) }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(FrnkSpacing.sm)) {
                        FrnkButton(
                            state = FrnkButtonState.Content(text = "Log breadcrumb", emphasis = FrnkButtonEmphasis.Medium),
                            onClick = { homeViewModel.send(DemoHomeIntent.LogBreadcrumb) }
                        )
                        FrnkButton(
                            state =
                                FrnkButtonState.Content(
                                    text = "Record non-fatal",
                                    emphasis = FrnkButtonEmphasis.Medium
                                ),
                            onClick = { homeViewModel.send(DemoHomeIntent.RecordTestCrash) }
                        )
                    }
                    FrnkText(
                        state =
                            FrnkTextState.Content(
                                text =
                                    "Force crash throws an UNHANDLED Kotlin exception — Sentry.init's own hook " +
                                        "reports it symbolicated on iOS; on Android the SDK's handler catches it. " +
                                        "This terminates the app.",
                                role = FrnkTextRole.Caption,
                                tone = FrnkTextTone.Muted
                            )
                    )
                    FrnkButton(
                        state =
                            FrnkButtonState.Content(
                                text = "Force crash (unhandled)",
                                emphasis = FrnkButtonEmphasis.Medium
                            ),
                        onClick = { homeViewModel.send(DemoHomeIntent.ForceUnhandledCrash) }
                    )
                }

                FrnkDivider(state = FrnkDividerState.Horizontal())

                Section(title = "4. MVI + Navigation") {
                    FrnkText(
                        state =
                            FrnkTextState.Content(
                                text =
                                    "DemoViewModel = MviViewModel<DemoState, DemoIntent, DemoEffect>.\n" +
                                        "Every interaction above flows: Composable → send(Intent) → reducer → State → " +
                                        "recomposition. Navigation is a one-shot effect routed into the toolkit's " +
                                        "FrnkNavDisplay — Request Upgrade pushes the Paywall; the bottom bar switches tabs.",
                                role = FrnkTextRole.Body,
                                tone = FrnkTextTone.Muted
                            )
                    )
                }

                FrnkDivider(state = FrnkDividerState.Horizontal())

                Section(title = "5. Capabilities") {
                    FrnkText(
                        state =
                            FrnkTextState.Content(
                                text =
                                    "Capability modules, all resolved via Koin. :camera and :permissions are " +
                                        "api-only scaffolds (no impl yet) — their no-op defaults surface the honest " +
                                        "'not wired' outcome.",
                                role = FrnkTextRole.Body,
                                tone = FrnkTextTone.Muted
                            )
                    )
                    FrnkLabeledValue(state = FrnkLabeledValueState.Content(label = "Camera", value = state.cameraResult))
                    FrnkLabeledValue(
                        state = FrnkLabeledValueState.Content(label = "Camera permission", value = state.cameraPermission)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(FrnkSpacing.sm)) {
                        FrnkButton(
                            state = FrnkButtonState.Content(text = "Capture photo", emphasis = FrnkButtonEmphasis.Medium),
                            onClick = { homeViewModel.send(DemoHomeIntent.CapturePhoto) }
                        )
                        FrnkButton(
                            state = FrnkButtonState.Content(text = "Request camera", emphasis = FrnkButtonEmphasis.Medium),
                            onClick = { homeViewModel.send(DemoHomeIntent.RequestCameraPermission) }
                        )
                    }
                }

                FrnkDivider(state = FrnkDividerState.Horizontal())

                Section(title = "6. Trial reminders") {
                    FrnkText(
                        state =
                            FrnkTextState.Content(
                                text =
                                    "EntitlementStatus carries isTrial / expiresAt / willRenew; :local-notifications " +
                                        "schedules the reminder (WorkManager on Android, UNUserNotificationCenter on " +
                                        "iOS). The fake provider's Yearly plan starts a 7-day trial; RevenueCat's Test Store has none.",
                                role = FrnkTextRole.Body,
                                tone = FrnkTextTone.Muted
                            )
                    )
                    FrnkLabeledValue(state = FrnkLabeledValueState.Content(label = "Trial", value = state.isTrial.toString()))
                    FrnkLabeledValue(state = FrnkLabeledValueState.Content(label = "Expires", value = state.expiresAt))
                    FrnkLabeledValue(state = FrnkLabeledValueState.Content(label = "Will renew", value = state.willRenew.toString()))
                    FrnkLabeledValue(
                        state = FrnkLabeledValueState.Content(label = "Notifications", value = state.notificationPermission)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(FrnkSpacing.sm)) {
                        FrnkButton(
                            state = FrnkButtonState.Content(text = "Remind me"),
                            onClick = { homeViewModel.send(DemoHomeIntent.ScheduleTrialReminder) }
                        )
                        FrnkButton(
                            state = FrnkButtonState.Content(text = "Cancel reminder", emphasis = FrnkButtonEmphasis.Medium),
                            onClick = { homeViewModel.send(DemoHomeIntent.CancelTrialReminder) }
                        )
                    }
                }
            }

            DemoMessageOverlay(
                message = message,
                onDismissed = { message = null },
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = LocalFrnkBottomBarInset.current + FrnkSpacing.md)
            )
        }
    }
}

@Composable
private fun Section(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(FrnkSpacing.sm)) {
        FrnkText(state = FrnkTextState.Content(text = title, role = FrnkTextRole.Title))
        content()
    }
}