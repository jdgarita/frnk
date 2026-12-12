package dev.jdgarita.frnk.backend.posthog

import com.posthog.kmp.PostHogBeforeSend

// posthog-ios captures the opening of every remote push by default since 3.69.0. posthog-kmp's
// capturePushNotificationOpened option reaches Android only, so the event is dropped here instead.
internal actual val platformBeforeSend: List<PostHogBeforeSend> =
    listOf(PostHogBeforeSend { event -> event.takeUnless { it.event == PUSH_NOTIFICATION_OPENED_EVENT } })

private const val PUSH_NOTIFICATION_OPENED_EVENT = "\$push_notification_opened"