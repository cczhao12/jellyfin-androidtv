package org.jellyfin.androidtv.ui.playback

import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jellyfin.androidtv.data.compat.PlaybackException
import org.jellyfin.androidtv.data.compat.StreamInfo
import org.jellyfin.androidtv.data.compat.VideoOptions
import org.jellyfin.androidtv.preference.UserPreferences
import org.jellyfin.androidtv.preference.constant.MaxVideoResolution
import org.jellyfin.androidtv.util.apiclient.Response
import org.jellyfin.androidtv.util.sdk.compat.getVideoStream
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.hlsSegmentApi
import org.jellyfin.sdk.api.client.extensions.mediaInfoApi
import org.jellyfin.sdk.api.client.extensions.videosApi
import org.jellyfin.sdk.model.api.MediaSourceInfo
import org.jellyfin.sdk.model.api.PlayMethod
import org.jellyfin.sdk.model.api.PlaybackInfoDto
import org.jellyfin.sdk.model.api.PlaybackInfoResponse

private fun String.replaceQueryParameter(name: String, value: String): String {
	val separatorIndex = indexOf('?')
	val path = if (separatorIndex == -1) this else substring(0, separatorIndex)
	val query = if (separatorIndex == -1) "" else substring(separatorIndex + 1)

	val parameters = query
		.split('&')
		.filter { it.isNotEmpty() }
		.filterNot { it.substringBefore('=').equals(name, ignoreCase = true) }
		.toMutableList()

	parameters += "$name=$value"

	return "$path?${parameters.joinToString("&")}"
}

private fun String.queryParameterValue(name: String): String? {
	val separatorIndex = indexOf('?')
	if (separatorIndex == -1) return null

	return substring(separatorIndex + 1)
		.split('&')
		.firstOrNull { it.substringBefore('=').equals(name, ignoreCase = true) }
		?.substringAfter('=', "")
}

/**
 * Apply the user selected resolution limit to a transcoding url.
 *
 * Only transcoded streams are affected, direct play and direct stream keep the source resolution
 * so items the device can play natively are never downscaled by the server.
 *
 * The device profile already reports MaxWidth/MaxHeight, which means the transcoding url comes
 * with those parameters filled in with the device capabilities. The server honours the first
 * value it finds, so the existing parameters have to be replaced instead of appended.
 */
private fun String.applyResolutionLimit(maxVideoResolution: MaxVideoResolution): String {
	val maxWidth = maxVideoResolution.width ?: return this
	val maxHeight = maxVideoResolution.height ?: return this

	return replaceQueryParameter("MaxWidth", maxWidth.toString())
		.replaceQueryParameter("MaxHeight", maxHeight.toString())
}

/**
 * Cap the transcoded video bitrate of remote (STRM) sources.
 *
 * The server ignores the requested streaming bitrate when deciding whether a remote item needs
 * transcoding, but it still uses that value as the transcoding target once transcoding is already
 * triggered. Leaving it at the preset value lets the server encode above the source bitrate (codec
 * and bit depth conversions even scale it up) and lets ResolutionNormalizer shrink the selected
 * resolution when the requested bitrate is low. The output bitrate is therefore capped at the
 * lower of the source bitrate and the bitrate requested by the currently selected quality preset.
 *
 * Falls back to the container bitrate minus the target audio bitrate when the video stream bitrate
 * is unknown, and leaves the server generated value untouched when neither is available.
 */
private fun String.applyRemoteSourceBitrateLimit(source: MediaSourceInfo): String {
	if (!source.isRemote) return this

	val requestedVideoBitrate = queryParameterValue("VideoBitrate")?.toIntOrNull()?.takeIf { it > 0 }
	val sourceVideoBitrate = source.getVideoStream()?.bitRate?.takeIf { it > 0 }
		?: source.bitrate?.takeIf { it > 0 }?.let { totalBitrate ->
			val audioBitrate = queryParameterValue("AudioBitrate")?.toIntOrNull()?.coerceAtLeast(0) ?: 0
			totalBitrate - audioBitrate
		}?.takeIf { it > 0 }
		?: return this

	// Cap at both the source bitrate and the bitrate requested by the currently selected quality.
	val videoBitrate = requestedVideoBitrate?.let { minOf(it, sourceVideoBitrate) } ?: sourceVideoBitrate
	return replaceQueryParameter("VideoBitrate", videoBitrate.coerceAtLeast(64_000).toString())
}

private fun createStreamInfo(
	api: ApiClient,
	options: VideoOptions,
	response: PlaybackInfoResponse,
	maxVideoResolution: MaxVideoResolution,
): StreamInfo = StreamInfo().apply {
	val source = response.mediaSources.firstOrNull {
		options.mediaSourceId != null && it.id == options.mediaSourceId
	} ?: response.mediaSources.firstOrNull()

	itemId = options.itemId
	mediaSource = source
	runTimeTicks = source?.runTimeTicks
	playSessionId = response.playSessionId

	if (source == null) return@apply

	if (options.enableDirectPlay && source.supportsDirectPlay) {
		playMethod = PlayMethod.DIRECT_PLAY
		container = source.container
		mediaUrl = when {
			source.isRemote && source.path != null -> source.path
			else -> api.videosApi.getVideoStreamUrl(
				itemId = itemId,
				container = container,
				mediaSourceId = source.id,
				static = true,
				tag = source.eTag,
				liveStreamId = source.liveStreamId,
			)
		}
	} else if (options.enableDirectStream && source.supportsDirectStream) {
		playMethod = PlayMethod.DIRECT_STREAM
		container = source.transcodingContainer
		mediaUrl = api.createUrl(requireNotNull(source.transcodingUrl), ignorePathParameters = true)
	} else if (source.supportsTranscoding) {
		playMethod = PlayMethod.TRANSCODE
		container = source.transcodingContainer
		mediaUrl = api
			.createUrl(requireNotNull(source.transcodingUrl), ignorePathParameters = true)
			.applyResolutionLimit(maxVideoResolution)
			.applyRemoteSourceBitrateLimit(source)
	}
}

class PlaybackManager(
	private val api: ApiClient,
	private val userPreferences: UserPreferences,
) {
	fun getVideoStreamInfo(
		lifecycleOwner: LifecycleOwner,
		options: VideoOptions,
		startTimeTicks: Long,
		callback: Response<StreamInfo>,
	) = lifecycleOwner.lifecycleScope.launch {
		getVideoStreamInfoInternal(options, startTimeTicks).fold(
			onSuccess = { callback.onResponse(it) },
			onFailure = { callback.onError(Exception(it)) },
		)
	}

	fun changeVideoStream(
		lifecycleOwner: LifecycleOwner,
		stream: StreamInfo,
		options: VideoOptions,
		startTimeTicks: Long,
		callback: Response<StreamInfo>
	) = lifecycleOwner.lifecycleScope.launch {
		if (stream.playSessionId != null && stream.playMethod != PlayMethod.DIRECT_PLAY) {
			withContext(Dispatchers.IO) {
				api.hlsSegmentApi.stopEncodingProcess(api.deviceInfo.id, stream.playSessionId)
			}
		}

		getVideoStreamInfoInternal(options, startTimeTicks).fold(
			onSuccess = { callback.onResponse(it) },
			onFailure = { callback.onError(Exception(it)) },
		)
	}

	private suspend fun getVideoStreamInfoInternal(
		options: VideoOptions,
		startTimeTicks: Long
	) = runCatching {
		val response = withContext(Dispatchers.IO) {
			api.mediaInfoApi.getPostedPlaybackInfo(
				itemId = requireNotNull(options.itemId) { "Item id cannot be null" },
				data = PlaybackInfoDto(
					mediaSourceId = options.mediaSourceId,
					startTimeTicks = startTimeTicks,
					deviceProfile = options.profile,
					enableDirectStream = options.enableDirectStream,
					enableDirectPlay = options.enableDirectPlay,
					maxAudioChannels = options.maxAudioChannels,
					audioStreamIndex = options.audioStreamIndex.takeIf { it != null && it >= 0 },
					subtitleStreamIndex = options.subtitleStreamIndex,
					allowVideoStreamCopy = true,
					allowAudioStreamCopy = true,
					autoOpenLiveStream = true,
					alwaysBurnInSubtitleWhenTranscoding = options.alwaysBurnInSubtitleWhenTranscoding,
				)
			).content
		}

		if (response.errorCode != null) {
			throw PlaybackException().apply {
				errorCode = response.errorCode!!
			}
		}

		createStreamInfo(api, options, response, userPreferences[UserPreferences.maxVideoResolution])
	}
}
