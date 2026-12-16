package org.jellyfin.androidtv.util.playback

import org.jellyfin.androidtv.preference.UserPreferences
import org.jellyfin.androidtv.preference.constant.AudioBehavior
import org.jellyfin.androidtv.preference.constant.AudioTrackStrategy
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.MediaSourceInfo
import org.jellyfin.sdk.model.api.MediaStream
import org.jellyfin.sdk.model.api.MediaStreamType

private const val MAX_MEMORY_ENTRIES = 200
private const val KEY_VALUE_SEPARATOR = '='
private const val FIELD_SEPARATOR = '|'
private const val ENTRY_SEPARATOR = '\n'

/**
 * Remembers which audio track was picked manually and picks a sensible default for new items.
 *
 * A track is remembered by its signature (language + codec + channel count) instead of its index,
 * because the index of a track is not stable between episodes of the same series.
 */
fun chooseDefaultAudioIndex(
	userPreferences: UserPreferences,
	item: BaseItemDto?,
	mediaSource: MediaSourceInfo?,
): Int? {
	val tracks = mediaSource?.mediaStreams?.filter { it.type == MediaStreamType.AUDIO } ?: return null
	if (tracks.isEmpty()) return null

	findRememberedTrack(userPreferences, item, tracks)?.let { return it.index }

	val strategy = effectiveStrategy(userPreferences)
	return tracks.minByOrNull { scoreTrack(it, strategy) }?.index
}

/**
 * Stores the given track as the remembered choice for the item and its series.
 */
fun rememberAudioSelection(
	userPreferences: UserPreferences,
	item: BaseItemDto?,
	mediaSource: MediaSourceInfo?,
	index: Int,
) {
	val stream = mediaSource?.mediaStreams
		?.firstOrNull { it.type == MediaStreamType.AUDIO && it.index == index }
		?: return
	val signature = signatureOf(stream) ?: return

	val entries = LinkedHashMap(readMemory(userPreferences))
	memoryKeys(item).forEach { entries[it] = signature }

	// Drop the oldest entries so the preference cannot grow forever
	val trimmed = if (entries.size > MAX_MEMORY_ENTRIES) {
		LinkedHashMap(entries.entries.toList().takeLast(MAX_MEMORY_ENTRIES).associate { it.key to it.value })
	} else {
		entries
	}

	writeMemory(userPreferences, trimmed)
}

private fun effectiveStrategy(userPreferences: UserPreferences): AudioTrackStrategy =
	when (val configured = userPreferences[UserPreferences.audioTrackStrategy]) {
		AudioTrackStrategy.FOLLOW_DEVICE -> if (
			userPreferences[UserPreferences.audioBehaviour] == AudioBehavior.DOWNMIX_TO_STEREO
		) {
			AudioTrackStrategy.PREFER_NO_TRANSCODE
		} else {
			AudioTrackStrategy.PREFER_SURROUND
		}

		else -> configured
	}

private fun findRememberedTrack(
	userPreferences: UserPreferences,
	item: BaseItemDto?,
	tracks: List<MediaStream>,
): MediaStream? {
	val memory = readMemory(userPreferences)
	if (memory.isEmpty()) return null

	// Item level wins over series level
	for (key in memoryKeys(item)) {
		val signature = memory[key] ?: continue
		tracks.firstOrNull { signatureOf(it) == signature }?.let { return it }
	}

	return null
}

private fun memoryKeys(item: BaseItemDto?): List<String> = buildList {
	item?.id?.let { add("i:$it") }
	item?.seriesId?.let { add("s:$it") }
}

private fun signatureOf(stream: MediaStream): String? {
	val codec = stream.codec ?: return null
	val language = stream.language.orEmpty()
	val channels = stream.channels ?: 0
	return "$language$FIELD_SEPARATOR$codec$FIELD_SEPARATOR$channels"
}

private fun codecRank(codec: String?, strategy: AudioTrackStrategy): Int = when (strategy) {
	AudioTrackStrategy.PREFER_SURROUND -> when (codec?.lowercase()) {
		"eac3" -> 0
		"ac3" -> 1
		"dca", "dts" -> 2
		"truehd" -> 3
		"aac" -> 5
		else -> 6
	}

	else -> when (codec?.lowercase()) {
		"aac" -> 0
		"ac3" -> 1
		"mp3" -> 2
		"eac3" -> 3
		"opus" -> 4
		"flac" -> 5
		"dca", "dts" -> 9
		"truehd" -> 10
		else -> 6
	}
}

private fun scoreTrack(stream: MediaStream, strategy: AudioTrackStrategy): Int {
	val rank = codecRank(stream.codec, strategy) * 100
	val channels = stream.channels ?: 2

	val channelPenalty = when (strategy) {
		AudioTrackStrategy.PREFER_SURROUND -> if (channels > 2) 0 else 20
		else -> if (channels <= 2) 0 else 30
	}

	return rank + channelPenalty
}

private fun readMemory(userPreferences: UserPreferences): Map<String, String> {
	val raw = userPreferences[UserPreferences.audioTrackMemory]
	if (raw.isBlank()) return emptyMap()

	return raw
		.split(ENTRY_SEPARATOR)
		.mapNotNull { entry ->
			val separator = entry.indexOf(KEY_VALUE_SEPARATOR)
			if (separator <= 0) return@mapNotNull null
			entry.substring(0, separator) to entry.substring(separator + 1)
		}
		.toMap()
}

private fun writeMemory(userPreferences: UserPreferences, entries: Map<String, String>) {
	val raw = entries.entries.joinToString(ENTRY_SEPARATOR.toString()) { (key, value) ->
		"$key$KEY_VALUE_SEPARATOR$value"
	}
	userPreferences[UserPreferences.audioTrackMemory] = raw
}
