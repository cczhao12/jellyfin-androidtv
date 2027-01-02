package org.jellyfin.androidtv.ui.playback.overlay.action

import android.app.AlertDialog
import android.content.Context
import android.view.View
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jellyfin.androidtv.R
import org.jellyfin.androidtv.ui.playback.PlaybackController
import org.jellyfin.androidtv.ui.playback.overlay.CustomPlaybackTransportControlGlue
import org.jellyfin.androidtv.ui.playback.overlay.VideoPlayerAdapter
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.sessionApi
import org.jellyfin.sdk.model.api.PlayMethod
import org.jellyfin.sdk.model.api.SessionInfoDto
import org.jellyfin.sdk.model.api.TranscodeReason
import timber.log.Timber
import java.util.Locale

/**
 * Shows the live playback mode and, while transcoding, the server's current transcode stats.
 * The session endpoint is queried only when the user opens this dialog.
 */
class PlaybackInfoAction(
	context: Context,
	customPlaybackTransportControlGlue: CustomPlaybackTransportControlGlue,
	private val api: ApiClient,
) : CustomAction(context, customPlaybackTransportControlGlue) {
	private var dialog: AlertDialog? = null

	init {
		initializeWithIcon(R.drawable.ic_info)
	}

	override fun handleClickAction(
		playbackController: PlaybackController,
		videoPlayerAdapter: VideoPlayerAdapter,
		context: Context,
		view: View,
	) {
		videoPlayerAdapter.leanbackOverlayFragment.setFading(false)
		dismissDialog()

		val fragment = videoPlayerAdapter.leanbackOverlayFragment
		fragment.lifecycleScope.launch {
			val message = try {
				val sessions = withContext(Dispatchers.IO) {
					api.sessionApi.getSessions(null, api.deviceInfo.id, null).content
				}
				val session = findCurrentSession(sessions, playbackController, api.deviceInfo.id)
				if (session == null) {
					context.getString(R.string.playback_info_live_unavailable)
				} else {
					buildMessage(context, session, playbackController)
				}
			} catch (exception: Exception) {
				Timber.w(exception, "Unable to fetch playback info")
				context.getString(R.string.playback_info_live_unavailable)
			}

			if (!fragment.isAdded) return@launch
			dialog = AlertDialog.Builder(context)
				.setTitle(R.string.playback_info)
				.setMessage(message)
				.setPositiveButton(R.string.lbl_ok) { _, _ -> }
				.setOnDismissListener {
					fragment.setFading(true)
					dialog = null
				}
				.show()
		}
	}

	fun dismissDialog() {
		dialog?.dismiss()
		dialog = null
	}

	private fun findCurrentSession(
		sessions: List<SessionInfoDto>,
		playbackController: PlaybackController,
		deviceId: String,
	): SessionInfoDto? {
		val currentItemId = playbackController.currentlyPlayingItem?.id
		val ownSessions = sessions.filter { it.deviceId == deviceId && it.nowPlayingItem != null }
		return ownSessions.firstOrNull { it.nowPlayingItem?.id == currentItemId }
			?: ownSessions.firstOrNull()
	}

	private fun buildMessage(
		context: Context,
		session: SessionInfoDto,
		playbackController: PlaybackController,
	): String {
		val transcodeInfo = session.transcodingInfo
		val playMethod = session.playState?.playMethod ?: playbackController.currentStreamInfo?.playMethod
		if (playMethod != PlayMethod.TRANSCODE && transcodeInfo == null) {
			return context.getString(R.string.playback_info_live_direct)
		}

		val pending = context.getString(R.string.playback_info_live_pending)
		val bitrate = transcodeInfo?.bitrate?.let {
			String.format(Locale.US, "%.2f Mbps", it / 1_000_000.0)
		} ?: pending
		val frameRate = transcodeInfo?.framerate?.let {
			String.format(Locale.US, "%.1f fps", it)
		} ?: pending
		val width = transcodeInfo?.width
		val height = transcodeInfo?.height
		val resolution = if (width != null && height != null) "${width}×${height}" else pending
		val reasons = formatReasons(context, transcodeInfo?.transcodeReasons)

		return listOf(
			context.getString(R.string.playback_info_live_method, context.getString(R.string.playback_info_live_transcode)),
			context.getString(R.string.playback_info_live_bitrate, bitrate),
			context.getString(R.string.playback_info_live_framerate, frameRate),
			context.getString(R.string.playback_info_live_resolution, resolution),
			context.getString(R.string.playback_info_live_reasons, reasons),
		).joinToString("\n")
	}

	private fun formatReasons(context: Context, reasons: List<TranscodeReason>?): String {
		if (reasons.isNullOrEmpty()) return context.getString(R.string.playback_info_live_pending)
		val chinese = Locale.getDefault().language.startsWith("zh")
		val separator = if (chinese) "、" else ", "
		return reasons.joinToString(separator) { reason ->
			if (chinese) CHINESE_REASONS[reason] ?: reason.name else ENGLISH_REASONS[reason] ?: reason.name
		}
	}

	private companion object {
		val CHINESE_REASONS = mapOf(
			TranscodeReason.CONTAINER_NOT_SUPPORTED to "容器格式不支持",
			TranscodeReason.VIDEO_CODEC_NOT_SUPPORTED to "视频编码不支持",
			TranscodeReason.AUDIO_CODEC_NOT_SUPPORTED to "音频编码不支持",
			TranscodeReason.SUBTITLE_CODEC_NOT_SUPPORTED to "字幕格式不支持",
			TranscodeReason.AUDIO_IS_EXTERNAL to "音频为外部轨道",
			TranscodeReason.SECONDARY_AUDIO_NOT_SUPPORTED to "次要音频不支持",
			TranscodeReason.VIDEO_PROFILE_NOT_SUPPORTED to "视频 Profile 不支持",
			TranscodeReason.VIDEO_LEVEL_NOT_SUPPORTED to "视频 Level 不支持",
			TranscodeReason.VIDEO_RESOLUTION_NOT_SUPPORTED to "视频分辨率不支持",
			TranscodeReason.VIDEO_BIT_DEPTH_NOT_SUPPORTED to "视频位深不支持",
			TranscodeReason.VIDEO_FRAMERATE_NOT_SUPPORTED to "视频帧率不支持",
			TranscodeReason.REF_FRAMES_NOT_SUPPORTED to "参考帧数不支持",
			TranscodeReason.ANAMORPHIC_VIDEO_NOT_SUPPORTED to "变形视频不支持",
			TranscodeReason.INTERLACED_VIDEO_NOT_SUPPORTED to "隔行视频不支持",
			TranscodeReason.AUDIO_CHANNELS_NOT_SUPPORTED to "音频声道数不支持",
			TranscodeReason.AUDIO_PROFILE_NOT_SUPPORTED to "音频 Profile 不支持",
			TranscodeReason.AUDIO_SAMPLE_RATE_NOT_SUPPORTED to "音频采样率不支持",
			TranscodeReason.AUDIO_BIT_DEPTH_NOT_SUPPORTED to "音频位深不支持",
			TranscodeReason.CONTAINER_BITRATE_EXCEEDS_LIMIT to "总码率超过限制",
			TranscodeReason.VIDEO_BITRATE_NOT_SUPPORTED to "视频码率不支持",
			TranscodeReason.AUDIO_BITRATE_NOT_SUPPORTED to "音频码率不支持",
			TranscodeReason.UNKNOWN_VIDEO_STREAM_INFO to "未知视频流信息",
			TranscodeReason.UNKNOWN_AUDIO_STREAM_INFO to "未知音频流信息",
			TranscodeReason.DIRECT_PLAY_ERROR to "直接播放失败",
			TranscodeReason.VIDEO_RANGE_TYPE_NOT_SUPPORTED to "视频色域类型不支持",
			TranscodeReason.VIDEO_CODEC_TAG_NOT_SUPPORTED to "视频编码标签不支持",
			TranscodeReason.STREAM_COUNT_EXCEEDS_LIMIT to "流数量超过限制",
		)
		val ENGLISH_REASONS = mapOf(
			TranscodeReason.CONTAINER_NOT_SUPPORTED to "Container not supported",
			TranscodeReason.VIDEO_CODEC_NOT_SUPPORTED to "Video codec not supported",
			TranscodeReason.AUDIO_CODEC_NOT_SUPPORTED to "Audio codec not supported",
			TranscodeReason.SUBTITLE_CODEC_NOT_SUPPORTED to "Subtitle codec not supported",
			TranscodeReason.AUDIO_IS_EXTERNAL to "Audio is external",
			TranscodeReason.SECONDARY_AUDIO_NOT_SUPPORTED to "Secondary audio not supported",
			TranscodeReason.VIDEO_PROFILE_NOT_SUPPORTED to "Video profile not supported",
			TranscodeReason.VIDEO_LEVEL_NOT_SUPPORTED to "Video level not supported",
			TranscodeReason.VIDEO_RESOLUTION_NOT_SUPPORTED to "Video resolution not supported",
			TranscodeReason.VIDEO_BIT_DEPTH_NOT_SUPPORTED to "Video bit depth not supported",
			TranscodeReason.VIDEO_FRAMERATE_NOT_SUPPORTED to "Video frame rate not supported",
			TranscodeReason.REF_FRAMES_NOT_SUPPORTED to "Reference frames not supported",
			TranscodeReason.ANAMORPHIC_VIDEO_NOT_SUPPORTED to "Anamorphic video not supported",
			TranscodeReason.INTERLACED_VIDEO_NOT_SUPPORTED to "Interlaced video not supported",
			TranscodeReason.AUDIO_CHANNELS_NOT_SUPPORTED to "Audio channels not supported",
			TranscodeReason.AUDIO_PROFILE_NOT_SUPPORTED to "Audio profile not supported",
			TranscodeReason.AUDIO_SAMPLE_RATE_NOT_SUPPORTED to "Audio sample rate not supported",
			TranscodeReason.AUDIO_BIT_DEPTH_NOT_SUPPORTED to "Audio bit depth not supported",
			TranscodeReason.CONTAINER_BITRATE_EXCEEDS_LIMIT to "Bitrate exceeds limit",
			TranscodeReason.VIDEO_BITRATE_NOT_SUPPORTED to "Video bitrate not supported",
			TranscodeReason.AUDIO_BITRATE_NOT_SUPPORTED to "Audio bitrate not supported",
			TranscodeReason.UNKNOWN_VIDEO_STREAM_INFO to "Unknown video stream info",
			TranscodeReason.UNKNOWN_AUDIO_STREAM_INFO to "Unknown audio stream info",
			TranscodeReason.DIRECT_PLAY_ERROR to "Direct play error",
			TranscodeReason.VIDEO_RANGE_TYPE_NOT_SUPPORTED to "Video range type not supported",
			TranscodeReason.VIDEO_CODEC_TAG_NOT_SUPPORTED to "Video codec tag not supported",
			TranscodeReason.STREAM_COUNT_EXCEEDS_LIMIT to "Stream count exceeds limit",
		)
	}
}
