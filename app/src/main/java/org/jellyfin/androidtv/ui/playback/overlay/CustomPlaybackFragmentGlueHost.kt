package org.jellyfin.androidtv.ui.playback.overlay

import android.os.Handler
import android.os.Looper
import androidx.leanback.app.PlaybackSupportFragment
import androidx.leanback.app.PlaybackSupportFragmentGlueHost
import androidx.leanback.widget.Action
import androidx.leanback.widget.OnActionClickedListener
import androidx.leanback.widget.PlaybackSeekDataProvider
import androidx.leanback.widget.PlaybackSeekUi
import org.jellyfin.androidtv.ui.playback.PlaybackController
import org.jellyfin.androidtv.ui.playback.overlay.action.CustomAction

private const val AUTO_COMMIT_SEEK_DELAY_MS = 1000L

class CustomPlaybackFragmentGlueHost(
	private val fragment: PlaybackSupportFragment,
	private val playbackController: PlaybackController,
) : PlaybackSupportFragmentGlueHost(fragment) {
	private val handler = Handler(Looper.getMainLooper())
	private var seekClient: PlaybackSeekUi.Client? = null
	private var lastSeekPosition = -1L
	private var autoCommitted = false

	/**
	 * Leanback only applies the new position when the user presses the confirm key (it calls
	 * onSeekFinished). When "confirm playback after seeking" is disabled and playback was running,
	 * commit the seek ourselves shortly after the user stops moving the progress bar.
	 */
	private val commitSeek = Runnable {
		val client = seekClient ?: return@Runnable
		if (lastSeekPosition >= 0 && playbackController.shouldAutoCommitSeek()) {
			autoCommitted = true
			client.onSeekFinished(false)
			playbackController.onSeekUiFinished()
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
		seekClient = client

		// Track when seeking starts and finishes so the controller knows whether playback was
		// interrupted by the seek and may resume automatically.
		super.setPlaybackSeekUiClient(object : PlaybackSeekUi.Client() {
			override fun getPlaybackSeekDataProvider(): PlaybackSeekDataProvider? =
				client.playbackSeekDataProvider

			override fun isSeekEnabled(): Boolean = client.isSeekEnabled

			override fun onSeekStarted() {
				lastSeekPosition = -1L
				autoCommitted = false
				playbackController.onSeekUiStarted()
				client.onSeekStarted()
			}

			override fun onSeekPositionChanged(position: Long) {
				lastSeekPosition = position
				client.onSeekPositionChanged(position)
				if (playbackController.shouldAutoCommitSeek()) {
					handler.removeCallbacks(commitSeek)
					handler.postDelayed(commitSeek, AUTO_COMMIT_SEEK_DELAY_MS)
				}
			}

			override fun onSeekFinished(cancelled: Boolean) {
				handler.removeCallbacks(commitSeek)
				// The seek was already committed by the idle timer, don't apply it twice.
				if (!autoCommitted) client.onSeekFinished(cancelled)
				autoCommitted = false
				playbackController.onSeekUiFinished()
			}
		})
	}
}
