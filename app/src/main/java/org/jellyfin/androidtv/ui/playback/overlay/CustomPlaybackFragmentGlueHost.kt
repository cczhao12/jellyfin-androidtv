package org.jellyfin.androidtv.ui.playback.overlay

import android.os.Handler
import android.os.Looper
import androidx.leanback.app.PlaybackSupportFragment
import androidx.leanback.app.PlaybackSupportFragmentGlueHost
import androidx.leanback.widget.Action
import androidx.leanback.widget.OnActionClickedListener
import androidx.leanback.widget.PlaybackSeekDataProvider
import androidx.leanback.widget.PlaybackSeekUi
import org.jellyfin.androidtv.preference.UserPreferences
import org.jellyfin.androidtv.ui.playback.overlay.action.CustomAction
import org.koin.java.KoinJavaComponent

private const val AUTO_RESUME_DELAY_MS = 600L

class CustomPlaybackFragmentGlueHost(
	private val fragment: PlaybackSupportFragment,
	private val videoPlayerAdapter: VideoPlayerAdapter,
) : PlaybackSupportFragmentGlueHost(fragment) {
	private val handler = Handler(Looper.getMainLooper())
	private var wasPlayingBeforeSeek = false

	private val resumeAfterSeek = Runnable {
		val confirmRequired = KoinJavaComponent.get<UserPreferences>(UserPreferences::class.java)
			.get(UserPreferences.confirmPlaybackAfterSeeking)
		if (!confirmRequired && wasPlayingBeforeSeek && !videoPlayerAdapter.isPlaying) {
			videoPlayerAdapter.play()
		}
	}

	override fun setOnActionClickedListener(listener: OnActionClickedListener?) {
		if (listener == null) {
			fragment.setOnPlaybackItemViewClickedListener(null)
			return
		}

		fragment.setOnPlaybackItemViewClickedListener { itemViewHolder, item, _, _ ->
			// Call our custom function and pass the view instance
			if (item is CustomAction) item.onCustomActionClicked(itemViewHolder.view)
			if (item is Action) listener.onActionClicked(item)
		}
	}

	override fun setPlaybackSeekUiClient(client: PlaybackSeekUi.Client?) {
		if (client == null) {
			super.setPlaybackSeekUiClient(null)
			return
		}

		super.setPlaybackSeekUiClient(object : PlaybackSeekUi.Client() {
			override fun getPlaybackSeekDataProvider(): PlaybackSeekDataProvider? =
				client.playbackSeekDataProvider

			override fun isSeekEnabled(): Boolean = client.isSeekEnabled

			override fun onSeekStarted() {
				wasPlayingBeforeSeek = videoPlayerAdapter.isPlaying
				handler.removeCallbacks(resumeAfterSeek)
				client.onSeekStarted()
			}

			override fun onSeekPositionChanged(position: Long) {
				client.onSeekPositionChanged(position)
			}

			override fun onSeekFinished(cancelled: Boolean) {
				client.onSeekFinished(cancelled)
				if (!cancelled && wasPlayingBeforeSeek) {
					val confirmRequired = KoinJavaComponent.get<UserPreferences>(UserPreferences::class.java)
						.get(UserPreferences.confirmPlaybackAfterSeeking)
					if (!confirmRequired) handler.postDelayed(resumeAfterSeek, AUTO_RESUME_DELAY_MS)
				}
			}
		})
	}
}
