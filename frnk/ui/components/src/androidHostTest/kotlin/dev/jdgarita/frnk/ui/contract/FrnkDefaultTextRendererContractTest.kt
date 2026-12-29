package dev.jdgarita.frnk.ui.contract

import dev.jdgarita.frnk.ui.atoms.FrnkDefaultTextRenderer
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Runs the shared text contract on frnk's own renderer. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
@Config(sdk = [34])
class FrnkDefaultTextRendererContractTest : FrnkTextContractTest() {
    override val renderer: FrnkTextRenderer = FrnkDefaultTextRenderer
}