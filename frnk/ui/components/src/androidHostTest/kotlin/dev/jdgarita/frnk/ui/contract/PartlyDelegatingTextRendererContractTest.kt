package dev.jdgarita.frnk.ui.contract

import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Runs the shared text contract on a renderer that draws content itself and delegates the skeleton. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
@Config(sdk = [34])
class PartlyDelegatingTextRendererContractTest : FrnkTextContractTest() {
    override val renderer: FrnkTextRenderer = PartlyDelegatingTextRenderer
}