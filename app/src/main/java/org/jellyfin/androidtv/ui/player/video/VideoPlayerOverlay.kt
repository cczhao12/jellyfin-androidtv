package org.jellyfin.androidtv.ui.player.video

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.jellyfin.androidtv.ui.composable.rememberPlayerPositionInfo
import org.jellyfin.androidtv.ui.composable.rememberQueueEntry
import org.jellyfin.androidtv.ui.composable.modifier.overscan
import org.jellyfin.androidtv.ui.player.base.PlayerOverlayLayout
import org.jellyfin.androidtv.ui.player.base.rememberPlayerOverlayVisibility
import org.jellyfin.androidtv.ui.player.base.toast.MediaToastRegistry
import org.jellyfin.androidtv.ui.player.base.toast.MediaToasts
import org.jellyfin.androidtv.ui.shared.toolbar.ToolbarClock
import org.jellyfin.androidtv.preference.UserPreferences
import org.jellyfin.androidtv.preference.constant.ClockBehavior
import org.jellyfin.androidtv.ui.settings.compat.rememberPreference
import org.jellyfin.playback.core.PlaybackManager
import org.jellyfin.playback.jellyfin.queue.baseItem
import org.jellyfin.playback.jellyfin.queue.baseItemFlow
import org.koin.compose.koinInject
import kotlin.time.Duration.Companion.seconds

@Composable
fun VideoPlayerOverlay(
	modifier: Modifier = Modifier,
	playbackManager: PlaybackManager = koinInject(),
	mediaToastRegistry: MediaToastRegistry,
) {
	val visibilityState = rememberPlayerOverlayVisibility()
	val overlayFocusRequester = remember { FocusRequester() }
	var showPlaybackInfo by remember { mutableStateOf(false) }

	val entry by rememberQueueEntry(playbackManager)
	val item = entry?.run { baseItemFlow.collectAsState(baseItem) }?.value

	val userPreferences = koinInject<UserPreferences>()
	val clockAlwaysVisible by rememberPreference(userPreferences, UserPreferences.clockAlwaysVisibleDuringPlayback)
	val clockBehavior by rememberPreference(userPreferences, UserPreferences.clockBehavior)
	val persistentClockVisible = clockAlwaysVisible &&
		(clockBehavior == ClockBehavior.ALWAYS || clockBehavior == ClockBehavior.IN_VIDEO)
	val progressBarAlwaysVisible by rememberPreference(userPreferences, UserPreferences.progressBarAlwaysVisibleDuringPlayback)
	val positionInfo by rememberPlayerPositionInfo(playbackManager, precision = 1.seconds)
	val playbackProgress = if (positionInfo.duration.inWholeMilliseconds > 0) {
		(positionInfo.active.inWholeMilliseconds.toFloat() / positionInfo.duration.inWholeMilliseconds.toFloat())
			.coerceIn(0f, 1f)
	} else {
		0f
	}

	Box(modifier = modifier) {
		PlayerOverlayLayout(
			modifier = Modifier
				.focusRequester(overlayFocusRequester),
			visibilityState = visibilityState,
			header = {
				Column {
					VideoPlayerHeader(
						item = item,
						showClock = !persistentClockVisible,
					)
				}
			},
			controls = {
				VideoPlayerControls(
					playbackManager = playbackManager,
					hideOverlay = visibilityState.hide,
					onPlaybackInfoClick = { showPlaybackInfo = !showPlaybackInfo },
				)
			},
			extraContent = {
				VideoPlayerSkipPrompt(
					playbackManager = playbackManager,
					overlayVisibility = visibilityState,
					onRestoreFocus = { overlayFocusRequester.requestFocus() },
					modifier = Modifier
						.align(Alignment.BottomEnd)
						.overscan(),
				)
			}
		)

		// Clock that stays visible independently of the playback overlay
		if (persistentClockVisible) {
			ToolbarClock(
				modifier = Modifier
					.align(Alignment.TopEnd)
					.overscan()
			)
		}

		// Minimal progress bar pinned to the very bottom edge of the screen
		if (progressBarAlwaysVisible) {
			PersistentPlaybackProgress(
				progress = playbackProgress,
				modifier = Modifier.align(Alignment.BottomCenter),
			)
		}

		// Playback info overlay - positioned below header area, always visible when enabled
		if (showPlaybackInfo) {
			PlaybackInfoOverlay(
				playbackManager = playbackManager,
				modifier = Modifier
					.align(Alignment.TopStart)
					.padding(start = 48.dp, top = 100.dp)
			)
		}

		MediaToasts(mediaToastRegistry)
	}
}

@Composable
private fun PersistentPlaybackProgress(
	progress: Float,
	modifier: Modifier = Modifier,
) {
	Box(
		modifier = modifier
			.fillMaxWidth()
			.height(3.dp)
			.background(Color.White.copy(alpha = 0.25f))
	) {
		Box(
			modifier = Modifier
				.fillMaxWidth(progress.coerceIn(0f, 1f))
				.fillMaxHeight()
				.background(Color.White)
		)
	}
}
