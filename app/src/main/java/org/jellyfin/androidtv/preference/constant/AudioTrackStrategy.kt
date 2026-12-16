package org.jellyfin.androidtv.preference.constant

import org.jellyfin.androidtv.R
import org.jellyfin.preference.PreferenceEnum

/**
 * How the preferred audio track is picked when a file offers multiple tracks.
 */
enum class AudioTrackStrategy(
	override val nameRes: Int,
) : PreferenceEnum {
	/**
	 * Pick the track the device can play without transcoding (stereo, widely supported codec).
	 */
	PREFER_NO_TRANSCODE(R.string.audio_track_strategy_no_transcode),

	/**
	 * Pick the track with the most channels, the server will downmix or transcode when needed.
	 */
	PREFER_SURROUND(R.string.audio_track_strategy_surround),

	/**
	 * Follow the system audio setting: downmix to stereo behaves like [PREFER_NO_TRANSCODE],
	 * direct stream behaves like [PREFER_SURROUND].
	 */
	FOLLOW_DEVICE(R.string.audio_track_strategy_follow_device),
}
