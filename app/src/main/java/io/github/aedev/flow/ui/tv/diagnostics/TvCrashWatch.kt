package io.github.aedev.flow.ui.tv.diagnostics

import android.content.Context
import android.util.Log
import java.io.File

/**
 * A last line of defence for the TV build while it is being brought up on real hardware: the first
 * uncaught exception is written to a file in the app's own storage and shown on screen on the next
 * launch, so a television that opens and closes without a log can still say what happened.
 *
 * Every step is defensive on purpose. This runs inside a dying process, so a failure here must never
 * replace the original crash with its own.
 */
object TvCrashWatch {
    private const val TAG = "TvCrashWatch"
    private const val FILE_NAME = "tv-crash.txt"
    private const val MAX_CHARS = 6_000

    @Volatile
    private var installed = false

    /** Chains onto whatever handler is already in place, so the app's own crash reporting still runs. */
    fun install(context: Context) {
        if (installed) return
        installed = true
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { write(app, error) }.onFailure { Log.w(TAG, "could not record the crash: $it") }
            previous?.uncaughtException(thread, error)
        }
    }

    private fun write(
        context: Context,
        error: Throwable,
    ) {
        val text =
            buildString {
                appendLine(error.javaClass.name)
                appendLine(error.message.orEmpty())
                appendLine()
                appendLine(error.stackTraceToString())
                appendLine()
                appendLine("--- cause chain ---")
                var cause = error.cause
                while (cause != null) {
                    appendLine(cause.javaClass.name + ": " + cause.message.orEmpty())
                    cause = cause.cause
                }
            }
        File(context.filesDir, FILE_NAME).writeText(text.take(MAX_CHARS))
    }

    /** The recorded crash without removing it, for a screen that shows it before the app can start. */
    fun peek(context: Context): String? =
        runCatching {
            val file = File(context.filesDir, FILE_NAME)
            if (file.exists()) file.readText().takeIf { it.isNotBlank() } else null
        }.getOrNull()

    /** The recorded crash, removed as it is read so it is shown once rather than on every launch. */
    fun take(context: Context): String? =
        runCatching {
            val file = File(context.filesDir, FILE_NAME)
            if (!file.exists()) return null
            val text = file.readText()
            file.delete()
            text.takeIf { it.isNotBlank() }
        }.getOrNull()

    /** Records a failure that was caught and survived, so the next launch still reports it. */
    fun record(
        context: Context,
        error: Throwable,
    ) {
        runCatching { write(context.applicationContext, error) }
    }
}
