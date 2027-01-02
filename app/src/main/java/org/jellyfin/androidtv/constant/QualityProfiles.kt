package org.jellyfin.androidtv.constant

import android.content.Context
import org.jellyfin.androidtv.R

/** Default quality option (in megabit per second), also used when an older stored value is not a preset anymore. */
const val DEFAULT_QUALITY_OPTION = "40"

// Ordered presets shown in the quality menu and the max bitrate setting.
val qualityOptionValues: List<String> = listOf("40", "20", "10", "7.5", "5", "2.5")

@Suppress("MagicNumber")
private val qualityOptions: Map<String, Double> = linkedMapOf(
	"40" to 40.0,
	"20" to 20.0,
	"10" to 10.0,
	"7.5" to 7.5,
	"5" to 5.0,
	"2.5" to 2.5,
)

fun isSupportedQualityOption(value: String?): Boolean = value != null && value in qualityOptionValues

@Suppress("MagicNumber")
fun getQualityProfiles(
	context: Context
): Map<String, String> = qualityOptions.mapValues { (_, bitrate) ->
	when {
		// Whole values keep the existing string (also used by PlaybackInfoOverlay to extract the unit).
		bitrate % 1.0 == 0.0 -> context.getString(R.string.bitrate_mbit, bitrate)
		else -> context.getString(R.string.bitrate_mbit_decimal, bitrate)
	}
}
