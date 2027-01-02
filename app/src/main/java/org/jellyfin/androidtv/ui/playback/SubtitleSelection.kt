package org.jellyfin.androidtv.ui.playback

import android.content.Context
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.MediaSourceInfo
import org.jellyfin.sdk.model.api.MediaStream
import org.jellyfin.sdk.model.api.MediaStreamType
import org.jellyfin.sdk.model.api.SubtitleDeliveryMethod
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale

data class SubtitleChoice(
	val index: Int,
	val isExternal: Boolean,
	val language: String?,
	val codec: String?,
	val displayTitle: String?,
) {
	val isDisabled: Boolean get() = index < 0
}

/**
 * Persistent subtitle choice memory. Choices are stored per series (for episodes) or per item
 * (for movies and other standalone videos), with a global last-choice fallback for new titles.
 */
class SubtitleMemoryStore(context: Context) {
	private val preferences = context.applicationContext.getSharedPreferences("subtitle_memory", Context.MODE_PRIVATE)

	fun load(ownerKey: String): SubtitleChoice? = decode(preferences.getString(ownerPreferenceKey(ownerKey), null))

	fun save(ownerKey: String, choice: SubtitleChoice) {
		preferences.edit().putString(ownerPreferenceKey(ownerKey), encode(choice)).apply()
	}

	fun loadLast(): SubtitleChoice? = decode(preferences.getString(GLOBAL_LAST_KEY, null))

	fun saveLast(choice: SubtitleChoice) {
		preferences.edit().putString(GLOBAL_LAST_KEY, encode(choice)).apply()
	}

	fun remember(item: BaseItemDto?, mediaSource: MediaSourceInfo?, index: Int) {
		val owner = ownerKey(item) ?: return
		if (index < 0) {
			save(owner, SubtitleChoice(-1, false, null, null, null))
			return
		}

		val stream = mediaSource?.mediaStreams.orEmpty().firstOrNull {
			it.type == MediaStreamType.SUBTITLE && it.index == index
		} ?: return
		val choice = SubtitleChoice(
			index = stream.index,
			isExternal = stream.isExternal,
			language = stream.language,
			codec = stream.codec,
			displayTitle = stream.displayTitle,
		)
		save(owner, choice)
		saveLast(choice)
	}

	companion object {
		private const val GLOBAL_LAST_KEY = "global_last"

		fun ownerKey(item: BaseItemDto?): String? {
			val seriesId = item?.seriesId
			if (seriesId != null) return "series:$seriesId"
			val itemId = item?.id ?: return null
			return "item:$itemId"
		}

		private fun ownerPreferenceKey(owner: String) = "owner:$owner"

		private fun encode(choice: SubtitleChoice): String {
			if (choice.isDisabled) return "disabled"
			fun enc(value: String?) = URLEncoder.encode(value.orEmpty(), "UTF-8")
			return listOf(
				choice.index.toString(),
				if (choice.isExternal) "1" else "0",
				enc(choice.language),
				enc(choice.codec),
				enc(choice.displayTitle),
			).joinToString("|")
		}

		private fun decode(raw: String?): SubtitleChoice? {
			if (raw.isNullOrEmpty()) return null
			if (raw == "disabled") return SubtitleChoice(-1, false, null, null, null)
			val parts = raw.split("|", limit = 5)
			if (parts.size < 5) return null
			val index = parts[0].toIntOrNull() ?: return null
			fun dec(value: String) = URLDecoder.decode(value, "UTF-8").ifEmpty { null }
			return SubtitleChoice(index, parts[1] == "1", dec(parts[2]), dec(parts[3]), dec(parts[4]))
		}
	}
}

object SubtitleSelector {
	/**
	 * Pick the default subtitle for a new playback:
	 * explicit per-series/per-item choice, global last choice, then external sidecar > embedded.
	 */
	@JvmStatic
	fun selectInitialSubtitle(
		item: BaseItemDto?,
		mediaSource: MediaSourceInfo?,
		memory: SubtitleMemoryStore,
	): Int {
		val streams = mediaSource?.mediaStreams.orEmpty().filter {
			it.type == MediaStreamType.SUBTITLE && it.deliveryMethod != SubtitleDeliveryMethod.DROP
		}
		if (streams.isEmpty()) return -1

		// 1. Explicit per-series or per-item choice, including remembered "off".
		SubtitleMemoryStore.ownerKey(item)?.let { owner ->
			val remembered = memory.load(owner)
			if (remembered != null) {
				if (remembered.isDisabled) return -1
				findRemembered(streams, remembered)?.let { return it.index }
				remembered.language?.takeIf { it.isNotBlank() }?.let { language ->
					bestLanguageMatch(streams, language, remembered.isExternal)?.let { return it.index }
				}
			}
		}

		// 2. Last manually chosen subtitle across titles.
		memory.loadLast()?.let { last ->
			if (!last.isDisabled) {
				val language = last.language
				if (!language.isNullOrBlank()) {
					bestLanguageMatch(streams, language, last.isExternal)?.let { return it.index }
				} else if (last.isExternal) {
					streams.firstOrNull { it.isExternal && !it.isForced }?.let { return it.index }
						?: streams.firstOrNull { it.isExternal }?.let { return it.index }
				}
			}
		}

		// 3. Automatic default: external sidecar subtitle > embedded subtitle.
		val external = streams.filter { it.isExternal }
		val embedded = streams.filter { !it.isExternal }
		val pool = external.ifEmpty { embedded }.ifEmpty { streams }
		return pool.sortedWith(
			compareBy<MediaStream>(
				{ it.isForced },
				{ !it.isDefault },
				{ !isChinese(it) },
				{ it.index },
			)
		).first().index
	}

	@JvmStatic
	fun hasSubtitleStreams(mediaSource: MediaSourceInfo?): Boolean =
		mediaSource?.mediaStreams.orEmpty().any {
			it.type == MediaStreamType.SUBTITLE && it.deliveryMethod != SubtitleDeliveryMethod.DROP
		}

	private fun findRemembered(streams: List<MediaStream>, choice: SubtitleChoice): MediaStream? {
		streams.firstOrNull {
			it.index == choice.index && it.isExternal == choice.isExternal &&
				normalize(it.language) == normalize(choice.language)
		}?.let { return it }

		if (!choice.language.isNullOrBlank()) {
			streams.firstOrNull {
				normalize(it.language) == normalize(choice.language) && it.isExternal == choice.isExternal &&
					(choice.displayTitle.isNullOrBlank() || it.displayTitle == choice.displayTitle)
			}?.let { return it }
			streams.firstOrNull {
				normalize(it.language) == normalize(choice.language) && it.isExternal == choice.isExternal
			}?.let { return it }
		} else if (choice.isExternal && !choice.displayTitle.isNullOrBlank()) {
			streams.firstOrNull { it.isExternal && it.displayTitle == choice.displayTitle }?.let { return it }
		}

		if (!choice.displayTitle.isNullOrBlank()) {
			streams.firstOrNull {
				it.isExternal == choice.isExternal && it.displayTitle == choice.displayTitle
			}?.let { return it }
		}
		return null
	}

	private fun bestLanguageMatch(streams: List<MediaStream>, language: String, preferExternal: Boolean): MediaStream? {
		val matches = streams.filter { normalize(it.language) == normalize(language) }
		if (matches.isEmpty()) return null
		return matches.sortedWith(
			compareBy<MediaStream>(
				{ it.isExternal != preferExternal },
				{ !it.isExternal },
				{ it.isForced },
				{ !it.isDefault },
				{ it.index },
			)
		).first()
	}

	private fun normalize(language: String?): String = language?.trim()?.lowercase(Locale.ROOT).orEmpty()

	private fun isChinese(stream: MediaStream): Boolean {
		val language = normalize(stream.language)
		if (language in CHINESE_LANGUAGES) return true
		val title = listOfNotNull(stream.displayTitle, stream.title).joinToString(" ")
		return title.contains("中文") || title.contains("简体") || title.contains("繁體") ||
			title.contains("繁体") || title.contains("Chinese", ignoreCase = true)
	}

	private val CHINESE_LANGUAGES = setOf(
		"zh", "zho", "chi", "chs", "cht", "cmn", "yue",
		"zh-cn", "zh-tw", "zh-hk", "zh-hans", "zh-hant",
	)
}
