package org.jellyfin.androidtv.ui.player.base

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import org.jellyfin.androidtv.ui.composable.rememberPlayerProgress
import org.jellyfin.androidtv.ui.settings.compat.rememberPreference
import org.jellyfin.playback.core.PlaybackManager
import org.jellyfin.playback.core.model.PlayState
import org.koin.compose.koinInject
import kotlin.time.Duration
import kotlin.time.times

private const val RESUME_RETRY_DELAY_MS = 500L
private const val RESUME_RETRY_COUNT = 4

@Composable
fun PlayerSeekbar(
	modifier: Modifier = Modifier,
	colors: SeekbarColors = SeekbarDefaults.colors(),
	playbackManager: PlaybackManager = koinInject(),
) {
	val playState by playbackManager.state.playState.collectAsState()
	val positionInfo = playbackManager.state.positionInfo
	val progress by rememberPlayerProgress(
		playing = playState == PlayState.PLAYING,
		active = positionInfo.active,
		duration = positionInfo.duration,
	)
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

	Seekbar(
		progress = progress.toDouble() * positionInfo.duration,
		buffer = positionInfo.buffer,
		duration = positionInfo.duration,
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
		enabled = positionInfo.duration > Duration.ZERO,
	)
}
