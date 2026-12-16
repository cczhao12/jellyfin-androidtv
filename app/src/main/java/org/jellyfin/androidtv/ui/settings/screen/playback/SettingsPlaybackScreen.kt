package org.jellyfin.androidtv.ui.settings.screen.playback

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.rememberAsyncImagePainter
import org.jellyfin.androidtv.R
import org.jellyfin.androidtv.data.repository.ExternalAppRepository
import org.jellyfin.androidtv.preference.UserPreferences
import org.jellyfin.androidtv.ui.base.Icon
import org.jellyfin.androidtv.ui.base.LocalShapes
import org.jellyfin.androidtv.ui.base.form.Checkbox
import org.jellyfin.androidtv.ui.base.Text
import org.jellyfin.androidtv.ui.base.list.ListButton
import org.jellyfin.androidtv.ui.base.list.ListSection
import org.jellyfin.androidtv.ui.navigation.LocalRouter
import org.jellyfin.androidtv.ui.navigation.focus.focusKey
import org.jellyfin.androidtv.ui.settings.Routes
import org.jellyfin.androidtv.ui.settings.compat.rememberPreference
import org.jellyfin.androidtv.ui.settings.composable.SettingsColumn
import org.koin.compose.koinInject

@Composable
fun SettingsPlaybackScreen() {
	val context = LocalContext.current
	val router = LocalRouter.current
	val externalAppRepository = koinInject<ExternalAppRepository>()
	val userPreferences = koinInject<UserPreferences>()

	SettingsColumn {
		item {
			ListSection(
				overlineContent = { Text(stringResource(R.string.settings).uppercase()) },
				headingContent = { Text(stringResource(R.string.pref_playback)) },
			)
		}

		item {
			ListButton(
				leadingContent = { Icon(painterResource(R.drawable.ic_tv_play), contentDescription = null) },
				headingContent = { Text(stringResource(R.string.playback_video_player)) },
				trailingContent = {
					val iconDrawable = remember(context) {
						externalAppRepository.getCurrentExternalPlayerApp(context)?.loadIcon(context.packageManager)
					}
					Image(
						painter = if (iconDrawable == null) rememberAsyncImagePainter(R.mipmap.app_icon)
						else rememberAsyncImagePainter(iconDrawable),
						contentDescription = null,
						modifier = Modifier
							.size(24.dp)
							.clip(LocalShapes.current.small)
					)
				},
				onClick = { router.push(Routes.PLAYBACK_PLAYER) },
				modifier = Modifier.focusKey(Routes.PLAYBACK_PLAYER)
			)
		}

		item {
			ListButton(
				leadingContent = { Icon(painterResource(R.drawable.ic_photo), contentDescription = null) },
				headingContent = { Text(stringResource(R.string.photo_player)) },
				onClick = { router.push(Routes.PLAYBACK_PHOTO_PLAYER) },
				modifier = Modifier.focusKey(Routes.PLAYBACK_PHOTO_PLAYER)
			)
		}

		item {
			var progressBarAlwaysVisible by rememberPreference(userPreferences, UserPreferences.progressBarAlwaysVisibleDuringPlayback)

			ListButton(
				headingContent = { Text(stringResource(R.string.pref_progress_bar_always_visible)) },
				captionContent = { Text(stringResource(R.string.pref_progress_bar_always_visible_description)) },
				trailingContent = { Checkbox(checked = progressBarAlwaysVisible) },
				onClick = { progressBarAlwaysVisible = !progressBarAlwaysVisible },
				modifier = Modifier.focusKey("progress_bar_always_visible")
			)
		}

		item {
			var maxVideoResolution by rememberPreference(userPreferences, UserPreferences.maxVideoResolution)

			ListButton(
				headingContent = { Text(stringResource(R.string.pref_max_video_resolution_title)) },
				captionContent = { Text(stringResource(maxVideoResolution.nameRes)) },
				onClick = { router.push(Routes.PLAYBACK_MAX_RESOLUTION) },
				modifier = Modifier.focusKey(Routes.PLAYBACK_MAX_RESOLUTION)
			)
		}

		item {
			var audioTrackStrategy by rememberPreference(userPreferences, UserPreferences.audioTrackStrategy)

			ListButton(
				headingContent = { Text(stringResource(R.string.pref_audio_track_strategy_title)) },
				captionContent = { Text(stringResource(audioTrackStrategy.nameRes)) },
				onClick = { router.push(Routes.PLAYBACK_AUDIO_TRACK_STRATEGY) },
				modifier = Modifier.focusKey(Routes.PLAYBACK_AUDIO_TRACK_STRATEGY)
			)
		}

		item {
			var confirmAfterSeeking by rememberPreference(userPreferences, UserPreferences.confirmPlaybackAfterSeeking)

			ListButton(
				headingContent = { Text(stringResource(R.string.pref_confirm_playback_after_seeking)) },
				captionContent = { Text(stringResource(R.string.pref_confirm_playback_after_seeking_description)) },
				trailingContent = { Checkbox(checked = confirmAfterSeeking) },
				onClick = { confirmAfterSeeking = !confirmAfterSeeking },
				modifier = Modifier.focusKey("confirm_playback_after_seeking")
			)
		}

		item {
			ListButton(
				leadingContent = { Icon(painterResource(R.drawable.ic_next_up), contentDescription = null) },
				headingContent = { Text(stringResource(R.string.pref_playback_next_up)) },
				onClick = { router.push(Routes.PLAYBACK_NEXT_UP) },
				modifier = Modifier.focusKey(Routes.PLAYBACK_NEXT_UP)
			)
		}

		item {
			var stillWatchingBehavior by rememberPreference(userPreferences, UserPreferences.stillWatchingBehavior)
			ListButton(
				leadingContent = { Icon(painterResource(R.drawable.ic_zzz), contentDescription = null) },
				headingContent = { Text(stringResource(R.string.pref_playback_inactivity_prompt)) },
				captionContent = { Text(stringResource(stillWatchingBehavior.nameRes)) },
				onClick = { router.push(Routes.PLAYBACK_INACTIVITY_PROMPT) },
				modifier = Modifier.focusKey(Routes.PLAYBACK_INACTIVITY_PROMPT)
			)
		}

		item {
			ListButton(
				leadingContent = { Icon(painterResource(R.drawable.ic_trailer), contentDescription = null) },
				headingContent = { Text(stringResource(R.string.pref_playback_prerolls)) },
				onClick = { router.push(Routes.PLAYBACK_PREROLLS) },
				modifier = Modifier.focusKey(Routes.PLAYBACK_PREROLLS)
			)
		}

		item {
			ListButton(
				leadingContent = { Icon(painterResource(R.drawable.ic_subtitles), contentDescription = null) },
				headingContent = { Text(stringResource(R.string.pref_customization_subtitles)) },
				onClick = { router.push(Routes.CUSTOMIZATION_SUBTITLES) },
				modifier = Modifier.focusKey(Routes.CUSTOMIZATION_SUBTITLES)
			)
		}

		item {
			ListButton(
				leadingContent = { Icon(painterResource(R.drawable.ic_clapperboard), contentDescription = null) },
				headingContent = { Text(stringResource(R.string.pref_playback_media_segments)) },
				onClick = { router.push(Routes.PLAYBACK_MEDIA_SEGMENTS) },
				modifier = Modifier.focusKey(Routes.PLAYBACK_MEDIA_SEGMENTS)
			)
		}

		item {
			ListButton(
				leadingContent = { Icon(painterResource(R.drawable.ic_more), contentDescription = null) },
				headingContent = { Text(stringResource(R.string.pref_playback_advanced)) },
				onClick = { router.push(Routes.PLAYBACK_ADVANCED) },
				modifier = Modifier.focusKey(Routes.PLAYBACK_ADVANCED)
			)
		}
	}
}
