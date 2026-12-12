package dev.jdgarita.frnk.ui.atoms

import dev.jdgarita.frnk.ui.haptics.HapticFeedback
import dev.jdgarita.frnk.ui.haptics.HapticType
import kotlinx.coroutines.flow.MutableStateFlow

/** Records every [perform], so a test can assert how many haptics an interaction fired and which. */
internal class RecordingHaptics : HapticFeedback {
    val performed = mutableListOf<HapticType>()

    override val isEnabled = MutableStateFlow(true)

    override fun setEnabled(enabled: Boolean) {
        isEnabled.value = enabled
    }

    override fun perform(type: HapticType) {
        performed += type
    }
}