package org.jellyfin.androidtv.ui.playback.overlay

import androidx.leanback.app.PlaybackSupportFragment
import androidx.leanback.app.PlaybackSupportFragmentGlueHost
import androidx.leanback.widget.Action
import androidx.leanback.widget.OnActionClickedListener
import androidx.leanback.widget.PlaybackSeekDataProvider
import androidx.leanback.widget.PlaybackSeekUi
import org.jellyfin.androidtv.ui.playback.PlaybackController
import org.jellyfin.androidtv.ui.playback.overlay.action.CustomAction

class CustomPlaybackFragmentGlueHost(
	private val fragment: PlaybackSupportFragment,
	private val playbackController: PlaybackController,
) : PlaybackSupportFragmentGlueHost(fragment) {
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

		// Track when seeking starts and finishes so the controller knows whether playback was
		// interrupted by the seek and may resume automatically.
		super.setPlaybackSeekUiClient(object : PlaybackSeekUi.Client() {
			override fun getPlaybackSeekDataProvider(): PlaybackSeekDataProvider? =
				client.playbackSeekDataProvider

			override fun isSeekEnabled(): Boolean = client.isSeekEnabled

			override fun onSeekStarted() {
				playbackController.onSeekUiStarted()
				client.onSeekStarted()
			}

			override fun onSeekPositionChanged(position: Long) {
				client.onSeekPositionChanged(position)
			}

			override fun onSeekFinished(cancelled: Boolean) {
				client.onSeekFinished(cancelled)
				playbackController.onSeekUiFinished()
			}
		})
	}
}
