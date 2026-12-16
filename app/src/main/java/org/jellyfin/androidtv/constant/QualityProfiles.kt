package org.jellyfin.androidtv.constant

import android.content.Context
import org.jellyfin.androidtv.R

@Suppress("MagicNumber")
// Trimmed to the values that actually change behaviour: anything above the source bitrate
// means "no limit", so a long list of high presets is just noise on a local network.
private val qualityOptions = setOf(
	100.0, // 不限制（直连上限），也是默认值
	40.0, // 4K 原盘
	20.0, // 4K 常规 / 高码率 1080p
	10.0, // 1080p 高画质
	5.0, // 1080p 常规
	2.0 // 弱网兜底
)

@Suppress("MagicNumber")
fun getQualityProfiles(
	context: Context
): Map<String, String> = qualityOptions.associate {
	val value = when {
		it >= 1.0 -> context.getString(R.string.bitrate_mbit, it)
		else -> context.getString(R.string.bitrate_kbit, it * 1000.0)
	}

	it.toString().removeSuffix(".0") to value
}

