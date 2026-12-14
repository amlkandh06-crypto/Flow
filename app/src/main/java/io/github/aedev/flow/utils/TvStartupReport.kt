package io.github.aedev.flow.utils

import android.content.Context
import android.os.Build
import io.github.aedev.flow.ui.tv.diagnostics.TvCrashWatch
import java.io.File

/**
 * The TV build's account of its own startup, for a television that opens and closes with no log to
 * read. Every step between the application starting and the first frame is written to a file, and
 * the file is deleted the moment a launch draws its first frame. So a file that is still there on
 * the next launch means the launch before it never got that far, and its trail plus the last
 * recorded crash can be shown on screen instead of another silent exit.
 *
 * This is diagnostic scaffolding for bringing the TV build up on real hardware. It writes one small
 * text file, and only in the TV build.
 */
object TvStartupReport {
    private const val FILE_NAME = "tv-startup.txt"
    private const val MAX_LINES = 80

    @Volatile
    private var appContext: Context? = null

    /** Called once from the application, before any activity, so the trail can be written at all. */
    fun attach(context: Context) {
        appContext = context.applicationContext
    }

    /** Records one step of the launch. Cheap: an append to a small file, kept to [MAX_LINES] lines. */
    fun mark(step: String) {
        val context = appContext ?: return
        runCatching {
            val file = File(context.filesDir, FILE_NAME)
            val kept =
                if (file.exists()) {
                    file.readLines().takeLast(MAX_LINES - 1)
                } else {
                    emptyList()
                }
            val line = "${System.currentTimeMillis() % 100_000} $step".take(200)
            file.writeText((kept + line).joinToString("\n"))
        }
    }

    /**
     * The report to show before the app is allowed to start, or null when the last launch reached
     * its first frame. The file is left in place: it is cleared only by a launch that finishes
     * starting, so a crash that repeats keeps being reported.
     */
    fun pending(context: Context): String? {
        val trail =
            runCatching {
                val file = File(context.filesDir, FILE_NAME)
                if (file.exists()) file.readText().trim() else ""
            }.getOrDefault("")
        // Two handlers record a crash: the app's own, and the TV watcher that runs before it, which
        // covers a failure in the application's first lines where the other one is not installed yet.
        val crash =
            runCatching { FlowCrashHandler.getLastCrash(context) }.getOrNull()
                ?: runCatching { TvCrashWatch.peek(context) }.getOrNull()
        if (trail.isBlank() && crash.isNullOrBlank()) return null
        return buildString {
            appendLine("Flow TV — startup report")
            appendLine("${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("package ${context.packageName}")
            appendLine()
            appendLine("--- last crash ---")
            appendLine(crash?.takeIf { it.isNotBlank() } ?: "none recorded: the app was stopped without an exception")
            appendLine()
            appendLine("--- startup trail (oldest first) ---")
            appendLine(trail.ifBlank { "nothing was written before the app stopped" })
            appendLine()
            appendLine("Press any key to try starting the app anyway.")
        }
    }

    /** A launch reached its first frame: forget the trail and the crash it was carrying. */
    fun clear(context: Context) {
        runCatching { File(context.filesDir, FILE_NAME).delete() }
        runCatching { FlowCrashHandler.clearLastCrash(context) }
    }
}
