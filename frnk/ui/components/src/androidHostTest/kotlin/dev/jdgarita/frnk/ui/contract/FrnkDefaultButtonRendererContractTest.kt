package dev.jdgarita.frnk.ui.contract

import dev.jdgarita.frnk.ui.atoms.FrnkDefaultButtonRenderer
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Runs the shared button contract on frnk's own renderer. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
@Config(sdk = [34])
class FrnkDefaultButtonRendererContractTest : FrnkButtonContractTest() {
    override val renderer: FrnkButtonRenderer = FrnkDefaultButtonRenderer
}