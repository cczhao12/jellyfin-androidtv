package org.jellyfin.androidtv.ui.settings.screen.playback

import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.jellyfin.androidtv.R
import org.jellyfin.androidtv.preference.UserPreferences
import org.jellyfin.androidtv.preference.constant.AudioTrackStrategy
import org.jellyfin.androidtv.ui.base.Text
import org.jellyfin.androidtv.ui.base.form.RadioButton
import org.jellyfin.androidtv.ui.base.list.ListButton
import org.jellyfin.androidtv.ui.base.list.ListSection
import org.jellyfin.androidtv.ui.navigation.LocalRouter
import org.jellyfin.androidtv.ui.navigation.focus.focusKey
import org.jellyfin.androidtv.ui.settings.compat.rememberPreference
import org.jellyfin.androidtv.ui.settings.composable.SettingsColumn
import org.koin.compose.koinInject

@Composable
fun SettingsPlaybackAudioTrackStrategyScreen() {
	val router = LocalRouter.current
	val userPreferences = koinInject<UserPreferences>()
	var strategy by rememberPreference(userPreferences, UserPreferences.audioTrackStrategy)

	SettingsColumn {
		item {
			ListSection(
				overlineContent = { Text(stringResource(R.string.pref_playback).uppercase()) },
				headingContent = { Text(stringResource(R.string.pref_audio_track_strategy_title)) },
			)
		}

		items(AudioTrackStrategy.entries) { option ->
			ListButton(
				headingContent = { Text(stringResource(option.nameRes)) },
				trailingContent = { RadioButton(checked = strategy == option) },
				onClick = {
					strategy = option
					router.back()
				},
				modifier = Modifier.focusKey("audio_track_strategy_${option.name}", initialFocus = strategy == option)
			)
		}
	}
}
