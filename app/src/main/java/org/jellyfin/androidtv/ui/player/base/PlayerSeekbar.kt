package org.jellyfin.androidtv.ui.player.base

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jellyfin.androidtv.preference.UserPreferences
import org.jellyfin.androidtv.ui.base.Seekbar
import org.jellyfin.androidtv.ui.base.SeekbarColors
import org.jellyfin.androidtv.ui.base.SeekbarDefaults
import org.jellyfin.androidtv.ui.composable.rememberPlayerPositionInfo
import org.jellyfin.androidtv.ui.composable.rememberQueueEntry
import org.jellyfin.androidtv.ui.settings.compat.rememberPreference
import org.jellyfin.playback.core.PlaybackManager
import org.jellyfin.playback.core.model.PlayState
import org.jellyfin.playback.jellyfin.queue.baseItem
import org.jellyfin.playback.jellyfin.queue.baseItemFlow
import org.jellyfin.sdk.model.extensions.ticks
import org.koin.compose.koinInject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private const val RESUME_RETRY_DELAY_MS = 500L
private const val RESUME_RETRY_COUNT = 4

@Composable
fun PlayerSeekbar(
	modifier: Modifier = Modifier,
	colors: SeekbarColors = SeekbarDefaults.colors(),
	playbackManager: PlaybackManager = koinInject(),
) {
	val playState by playbackManager.state.playState.collectAsState()
	val positionInfo = rememberPlayerPositionInfo(playbackManager, precision = 100.milliseconds)
	val duration by remember(positionInfo) {
		derivedStateOf { positionInfo.value.duration }
	}
	val seekForwardAmount = remember { playbackManager.options.defaultFastForwardAmount() }
	val seekRewindAmount = remember { playbackManager.options.defaultRewindAmount() }

	val userPreferences = koinInject<UserPreferences>()
	val confirmAfterSeeking by rememberPreference(userPreferences, UserPreferences.confirmPlaybackAfterSeeking)
	var wasPlayingAtScrubStart by remember { mutableStateOf(false) }
	val coroutineScope = rememberCoroutineScope()
	var resumeJob by remember { mutableStateOf<Job?>(null) }

	fun scheduleResume() {
		if (confirmAfterSeeking || !wasPlayingAtScrubStart) return
		resumeJob?.cancel()
		resumeJob = coroutineScope.launch {
			repeat(RESUME_RETRY_COUNT) {
				delay(RESUME_RETRY_DELAY_MS)
				val state = playbackManager.state.playState.value
				if (state == PlayState.PLAYING) return@launch
				if (state == PlayState.PAUSED) playbackManager.state.unpause()
			}
		}
	}

	val entry by rememberQueueEntry(playbackManager)
	val chapters = key(entry) {
		val itemFlow = remember { entry?.baseItemFlow }
		itemFlow?.collectAsState(entry?.baseItem)?.value?.chapters
	}

	Seekbar(
		progress = { positionInfo.value.active },
		buffer = { positionInfo.value.buffer },
		duration = duration,
		seekForwardAmount = seekForwardAmount,
		seekRewindAmount = seekRewindAmount,
		onScrubbing = { scrubbing ->
			// Capture the state at the moment the drag starts instead of using a time window.
			if (scrubbing) wasPlayingAtScrubStart = playState == PlayState.PLAYING
			playbackManager.state.setScrubbing(scrubbing)
			if (!scrubbing) scheduleResume()
		},
		onSeek = { newPosition ->
			// Seeks without active scrubbing come from the skip forward/back buttons.
			if (!playbackManager.state.scrubbing.value) {
				wasPlayingAtScrubStart = playState == PlayState.PLAYING
			}
			playbackManager.state.seek(newPosition)
			if (!playbackManager.state.scrubbing.value) scheduleResume()
		},
		modifier = modifier,
		colors = colors,
		enabled = duration > Duration.ZERO,
		boundaries = chapters
			.orEmpty()
			.map { it.startPositionTicks.ticks },
	)
}
