package io.github.aedev.flow.ui.tv.theme

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * How far the interface stays from the edge of the panel, as a multiple of the safe area
 * [TvDimens] derives from the canvas.
 *
 * A television that overscans more than the ~5% a safe area assumes cuts the first and last letters
 * of a row and the end of a rail, and no API reports it: it is a property of the set. A wider margin
 * gives that content back at the cost of a slightly smaller picture, so the narrowest value that
 * does not clip is the right one.
 */
enum class TvScreenMargin(
    val scale: Float,
) {
    STANDARD(1f),
    WIDER(1.5f),
    WIDEST(2f),
    ;

    companion object {
        fun fromName(name: String?): TvScreenMargin = entries.firstOrNull { it.name == name } ?: STANDARD
    }
}

/**
 * Keeps the margin on the device rather than in the profile: which panel overscans is a fact about
 * this television, not about the person watching it. Small enough for [SharedPreferences], which
 * the theme reads synchronously on the first frame.
 */
object TvScreenMarginStore {
    private const val PREFS = "tv_display"
    private const val KEY = "screen_margin"

    fun read(context: Context): TvScreenMargin = TvScreenMargin.fromName(preferences(context).getString(KEY, null))

    fun write(
        context: Context,
        margin: TvScreenMargin,
    ) {
        preferences(context).edit().putString(KEY, margin.name).apply()
    }

    /** The margin as it changes, so choosing one re-lays out the whole interface without a restart. */
    fun observe(context: Context): Flow<TvScreenMargin> =
        callbackFlow {
            val preferences = preferences(context)
            trySend(read(context))
            val listener =
                SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                    if (key == KEY) trySend(read(context))
                }
            preferences.registerOnSharedPreferenceChangeListener(listener)
            awaitClose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
        }

    private fun preferences(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
