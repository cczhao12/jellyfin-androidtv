package org.jellyfin.androidtv.ui.playback.overlay

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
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
	private var lastSeekPosition = -1L

	/**
	 * Leanback applies the seek position and leaves seek mode when the confirm key is pressed.
	 * When "confirm playback after seeking" is disabled and playback was running, send that key
	 * press ourselves once the user stops moving the progress bar. This keeps Leanback's own state
	 * consistent, so the progress bar can be used again right away.
	 */
	private val commitSeek = Runnable {
		if (lastSeekPosition < 0 || !playbackController.shouldAutoCommitSeek()) return@Runnable
		val view = fragment.view ?: return@Runnable
		val now = SystemClock.uptimeMillis()
		view.dispatchKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER, 0))
		view.dispatchKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER, 0))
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
				lastSeekPosition = -1L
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
				client.onSeekFinished(cancelled)
				playbackController.onSeekUiFinished()
			}
		})
	}
}
