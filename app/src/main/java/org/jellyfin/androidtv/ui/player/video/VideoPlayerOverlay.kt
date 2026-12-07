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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.jellyfin.androidtv.ui.composable.rememberPlayerProgress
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

@Composable
fun VideoPlayerOverlay(
	modifier: Modifier = Modifier,
	playbackManager: PlaybackManager = koinInject(),
	mediaToastRegistry: MediaToastRegistry,
) {
	val visibilityState = rememberPlayerOverlayVisibility()
	var showPlaybackInfo by remember { mutableStateOf(false) }

	val entry by rememberQueueEntry(playbackManager)
	val item = entry?.run { baseItemFlow.collectAsState(baseItem) }?.value

	val userPreferences = koinInject<UserPreferences>()
	val clockAlwaysVisible by rememberPreference(userPreferences, UserPreferences.clockAlwaysVisibleDuringPlayback)
	val clockBehavior by rememberPreference(userPreferences, UserPreferences.clockBehavior)
	val persistentClockVisible = clockAlwaysVisible &&
		(clockBehavior == ClockBehavior.ALWAYS || clockBehavior == ClockBehavior.IN_VIDEO)
	val progressBarAlwaysVisible by rememberPreference(userPreferences, UserPreferences.progressBarAlwaysVisibleDuringPlayback)
	val playerProgress by rememberPlayerProgress(playbackManager)

	Box(modifier = modifier) {
		PlayerOverlayLayout(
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
					onPlaybackInfoClick = { showPlaybackInfo = !showPlaybackInfo },
				)
			},
		)

		// Clock that stays visible independently of the playback overlay
		if (persistentClockVisible) {
			ToolbarClock(
				modifier = Modifier
					.align(Alignment.TopEnd)
					.overscan()
			)
		}

		// Minimal progress bar that stays visible when the playback controls are hidden
		if (progressBarAlwaysVisible && !visibilityState.visible) {
			PersistentPlaybackProgress(
				progress = playerProgress,
				modifier = Modifier
					.align(Alignment.BottomCenter)
					.padding(horizontal = 48.dp, vertical = 27.dp),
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
			.height(4.dp)
			.background(Color.White.copy(alpha = 0.35f))
	) {
		Box(
			modifier = Modifier
				.fillMaxWidth(progress.coerceIn(0f, 1f))
				.fillMaxHeight()
				.background(Color.White)
		)
	}
}
