package io.github.aedev.flow.ui.tv.watchnext

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.aedev.flow.data.model.Video
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Keeps the launcher's Watch Next row in step with what the TV has just started playing. */
@HiltViewModel
class TvWatchNextViewModel
    @Inject
    constructor(
        private val publisher: TvWatchNextPublisher,
    ) : ViewModel() {
        fun onPlaying(video: Video) {
            viewModelScope.launch { publisher.publish(video) }
        }
    }
