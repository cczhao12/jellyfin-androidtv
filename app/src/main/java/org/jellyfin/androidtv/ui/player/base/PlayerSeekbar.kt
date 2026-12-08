package org.jellyfin.androidtv.ui.player.base

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
private const val RESUME_RETRY_COUNT = 10
private const val RECENTLY_PLAYING_WINDOW_MS = 3000L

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
	var scrubbingActive by remember { mutableStateOf(false) }
	var lastPlayingAt by remember { mutableStateOf(0L) }
	val coroutineScope = rememberCoroutineScope()
	var resumeJob by remember { mutableStateOf<Job?>(null) }

	// Remember when playback was last running, since scrubbing may pause it before we are notified.
	LaunchedEffect(playState) {
		if (playState == PlayState.PLAYING) lastPlayingAt = System.currentTimeMillis()
	}

	fun wasRecentlyPlaying(): Boolean =
		playState == PlayState.PLAYING ||
			System.currentTimeMillis() - lastPlayingAt < RECENTLY_PLAYING_WINDOW_MS

	fun scheduleResume() {
		if (confirmAfterSeeking || !wasRecentlyPlaying()) return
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
			// Scrub mode pauses the backend. When "confirm after seeking" is disabled and playback
			// is running, skip it so seeking does not interrupt playback.
			val shouldPauseForScrubbing = confirmAfterSeeking || playState != PlayState.PLAYING
			if (shouldPauseForScrubbing) {
				playbackManager.state.setScrubbing(scrubbing)
				scrubbingActive = scrubbing
			} else if (scrubbingActive) {
				playbackManager.state.setScrubbing(false)
				scrubbingActive = false
			}
			if (!scrubbing) scheduleResume()
		},
		onSeek = { newPosition ->
			playbackManager.state.seek(newPosition)
			scheduleResume()
		},
		modifier = modifier,
		colors = colors,
		enabled = positionInfo.duration > Duration.ZERO,
	)
}
