package io.github.aedev.flow.ui.tv.watchnext

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import androidx.tvprovider.media.tv.PreviewChannel
import androidx.tvprovider.media.tv.PreviewChannelHelper
import androidx.tvprovider.media.tv.PreviewProgram
import androidx.tvprovider.media.tv.TvContractCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.aedev.flow.R
import io.github.aedev.flow.data.model.Video
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Flow's row in the TV launcher's Watch Next, so what the viewer just started is offered before the
 * app is opened again.
 *
 * The launcher reads preview programs from the [androidx.tvprovider.media.tv.TvContentProvider] this
 * build declares. Every call is wrapped: a box whose launcher has no Watch Next, or a provider that
 * refuses the write, must leave playback alone rather than fail it.
 */
@Singleton
class TvWatchNextPublisher
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

        /** Publishes [video] as the newest Watch Next card, replacing the card this video already had. */
        suspend fun publish(video: Video) =
            withContext(Dispatchers.IO) {
                if (video.id.isBlank() || video.title.isBlank()) return@withContext
                runCatching {
                    val helper = PreviewChannelHelper(context)
                    val program =
                        PreviewProgram
                            .Builder()
                            .setChannelId(channelId(helper))
                            .setType(TvContractCompat.PreviewPrograms.TYPE_MOVIE)
                            .setTitle(video.title)
                            .setDescription(video.channelName)
                            // An empty poster makes the provider reject the row, and a card with no
                            // art still opens the video, so it is set only when there is one.
                            .apply { video.thumbnailUrl.takeIf { it.isNotBlank() }?.let { setPosterArtUri(Uri.parse(it)) } }
                            .setIntentUri(watchUri(video))
                            .setDurationMillis(video.duration.coerceAtLeast(0) * MILLIS_PER_SECOND_INT)
                            // The launcher orders the row by this, and a card he watched a minute ago
                            // belongs above one from last week. The resume point itself comes from
                            // Flow's own progress store when the card opens the video.
                            .setLastEngagementTimeMillis(System.currentTimeMillis())
                            .setWeight(WEIGHT_FOR_PLAYED)
                            .build()
                    // Programs go straight to the provider: the helper publishes channels only, and
                    // the row itself is what the launcher reads.
                    val resolver = context.contentResolver
                    val known = preferences.getLong(programKey(video.id), NO_PROGRAM)
                    val replaced =
                        known != NO_PROGRAM &&
                            resolver.update(programUri(known), program.toContentValues(), null, null) > 0
                    if (!replaced) {
                        // insert answers the new row's uri, and its last segment is the program id.
                        val inserted = resolver.insert(TvContractCompat.PreviewPrograms.CONTENT_URI, program.toContentValues())
                        inserted?.lastPathSegment?.toLongOrNull()?.let { programId ->
                            preferences.edit().putLong(programKey(video.id), programId).apply()
                        }
                    }
                }
            }

        private fun channelId(helper: PreviewChannelHelper): Long {
            val saved = preferences.getLong(CHANNEL_KEY, NO_PROGRAM)
            if (saved != NO_PROGRAM) return saved
            val existing = runCatching { helper.allChannels }.getOrNull().orEmpty().firstOrNull { it.displayName == channelName() }
            val id = existing?.id ?: helper.publishChannel(channel())
            preferences.edit().putLong(CHANNEL_KEY, id).apply()
            return id
        }

        private fun channel(): PreviewChannel =
            PreviewChannel
                .Builder()
                .setDisplayName(channelName())
                .setDescription(context.getString(R.string.tv_watch_next_channel_description))
                .build()

        private fun channelName(): String = context.getString(R.string.tv_watch_next_channel)

        private fun programUri(programId: Long): Uri = ContentUris.withAppendedId(TvContractCompat.PreviewPrograms.CONTENT_URI, programId)

        /** Flow already answers youtube.com links, so the card opens the video in Flow itself. */
        private fun watchUri(video: Video): Uri = Uri.parse("https://www.youtube.com/watch?v=${video.id}")

        private fun programKey(videoId: String): String = "program_$videoId"

        private companion object {
            const val PREFERENCES_NAME = "tv_watch_next"
            const val CHANNEL_KEY = "channel_id"
            const val NO_PROGRAM = 0L
            const val MILLIS_PER_SECOND_INT = 1_000

            /** Flow's own row sits above the launcher's other rows rather than below them. */
            const val WEIGHT_FOR_PLAYED = 1
        }
    }
