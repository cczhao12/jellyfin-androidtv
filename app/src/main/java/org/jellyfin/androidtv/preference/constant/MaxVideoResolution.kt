package org.jellyfin.androidtv.preference.constant

import org.jellyfin.androidtv.R
import org.jellyfin.preference.PreferenceEnum

/**
 * Maximum video resolution advertised to the server.
 *
 * Jellyfin clients can only limit the streaming bitrate; the output resolution is decided by the
 * device profile. Advertising a lower maximum resolution makes the server downscale while
 * transcoding, which keeps the load manageable on low power hardware.
 */
enum class MaxVideoResolution(
	override val nameRes: Int,
	val width: Int?,
	val height: Int?,
) : PreferenceEnum {
	/** Use the resolution reported by the device without an extra limit. */
	AUTO(R.string.max_video_resolution_auto, null, null),

	UHD_4K(R.string.max_video_resolution_4k, 3840, 2160),

	QHD_1440(R.string.max_video_resolution_1440, 2560, 1440),

	FHD_1080(R.string.max_video_resolution_1080, 1920, 1080),

	HD_720(R.string.max_video_resolution_720, 1280, 720),
}
