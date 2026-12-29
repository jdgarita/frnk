package dev.jdgarita.frnk.review.impl

import java.io.ByteArrayOutputStream
import java.io.PrintStream

/** Everything printed while [block] runs. `PrintLogger` prints to standard output. */
internal inline fun captureOutput(block: () -> Unit): String {
    val original = System.out
    val captured = ByteArrayOutputStream()
    System.setOut(PrintStream(captured, true))
    try {
        block()
    } finally {
        System.setOut(original)
    }
    return captured.toString()
}