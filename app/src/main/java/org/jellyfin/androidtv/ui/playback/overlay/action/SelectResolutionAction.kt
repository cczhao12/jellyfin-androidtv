package org.jellyfin.androidtv.ui.playback.overlay.action

import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.PopupMenu
import org.jellyfin.androidtv.R
import org.jellyfin.androidtv.preference.UserPreferences
import org.jellyfin.androidtv.preference.constant.MaxVideoResolution
import org.jellyfin.androidtv.ui.playback.PlaybackController
import org.jellyfin.androidtv.ui.playback.overlay.CustomPlaybackTransportControlGlue
import org.jellyfin.androidtv.ui.playback.overlay.VideoPlayerAdapter

/**
 * Limits the resolution the server is allowed to produce while transcoding.
 *
 * This is a separate action on purpose: the quality action controls the bitrate ceiling and this
 * one controls the output size, so they can be changed independently. Direct play and direct
 * stream are unaffected, only transcoded streams are downscaled.
 */
class SelectResolutionAction(
	context: Context,
	customPlaybackTransportControlGlue: CustomPlaybackTransportControlGlue,
	private val userPreferences: UserPreferences,
) : CustomAction(context, customPlaybackTransportControlGlue) {
	private var popup: PopupMenu? = null

	init {
		initializeWithIcon(R.drawable.ic_resolution)
	}

	override fun handleClickAction(
		playbackController: PlaybackController,
		videoPlayerAdapter: VideoPlayerAdapter,
		context: Context,
		view: View,
	) {
		videoPlayerAdapter.leanbackOverlayFragment.setFading(false)
		dismissPopup()

		// Leanback maps the right key to fast forward, submenus never open, keep the list flat
		val resolutions = MaxVideoResolution.entries
		val current = userPreferences[UserPreferences.maxVideoResolution]

		popup = PopupMenu(context, view, Gravity.END).apply {
			resolutions.forEachIndexed { i, resolution ->
				menu.add(0, i, i, context.getString(resolution.nameRes))
					.setCheckable(true)
					.setChecked(resolution == current)
			}
			menu.setGroupCheckable(0, true, true)

			setOnDismissListener {
				videoPlayerAdapter.leanbackOverlayFragment.setFading(true)
				popup = null
			}
			setOnMenuItemClickListener { menuItem ->
				userPreferences[UserPreferences.maxVideoResolution] = resolutions[menuItem.itemId]
				playbackController.refreshStream()
				dismiss()
				true
			}
		}
		popup?.show()
	}

	fun dismissPopup() {
		popup?.dismiss()
	}
}
