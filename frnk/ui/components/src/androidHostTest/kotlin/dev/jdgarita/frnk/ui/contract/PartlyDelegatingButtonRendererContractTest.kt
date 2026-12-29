package dev.jdgarita.frnk.ui.contract

import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Runs the shared button contract on a renderer that draws High itself and delegates the rest. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
@Config(sdk = [34])
class PartlyDelegatingButtonRendererContractTest : FrnkButtonContractTest() {
    override val renderer: FrnkButtonRenderer = PartlyDelegatingButtonRenderer
}