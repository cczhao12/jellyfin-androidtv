package org.jellyfin.androidtv.ui.playback.overlay.action

import android.content.Context
import android.view.Gravity
import android.view.Menu
import android.view.View
import android.widget.PopupMenu
import org.jellyfin.androidtv.R
import org.jellyfin.androidtv.constant.getQualityProfiles
import org.jellyfin.androidtv.preference.UserPreferences
import org.jellyfin.androidtv.preference.constant.MaxVideoResolution
import org.jellyfin.androidtv.ui.playback.PlaybackController
import org.jellyfin.androidtv.ui.playback.VideoQualityController
import org.jellyfin.androidtv.ui.playback.overlay.CustomPlaybackTransportControlGlue
import org.jellyfin.androidtv.ui.playback.overlay.VideoPlayerAdapter

class SelectQualityAction(
	context: Context,
	customPlaybackTransportControlGlue: CustomPlaybackTransportControlGlue,
	private val userPreferences: UserPreferences
) : CustomAction(context, customPlaybackTransportControlGlue) {
	private val previousQualitySelection = userPreferences[UserPreferences.maxBitrate]
	private val qualityController = VideoQualityController(previousQualitySelection, userPreferences)
	private val qualityProfiles = getQualityProfiles(context)
	private var popup: PopupMenu? = null

	private companion object {
		private const val RESOLUTION_GROUP_ID = 1
		private const val RESOLUTION_ITEM_BASE = 1000
	}

	init {
		initializeWithIcon(R.drawable.ic_select_quality)
	}

	override fun handleClickAction(
		playbackController: PlaybackController,
		videoPlayerAdapter: VideoPlayerAdapter,
		context: Context,
		view: View,
	) {
		videoPlayerAdapter.leanbackOverlayFragment.setFading(false)
		dismissPopup()
		popup = PopupMenu(context, view, Gravity.END).apply {
			qualityProfiles.values.forEachIndexed { i, selected ->
				menu.add(0, i, i, selected)
			}

			menu.setGroupCheckable(0, true, true)

			val currentResolution = userPreferences[UserPreferences.maxVideoResolution]
			val resolutionMenu = menu.addSubMenu(
				Menu.NONE,
				RESOLUTION_ITEM_BASE,
				qualityProfiles.size,
				context.getString(
					R.string.max_video_resolution_menu_title,
					context.getString(currentResolution.nameRes),
				),
			)
			MaxVideoResolution.entries.forEachIndexed { i, resolution ->
				resolutionMenu
					.add(RESOLUTION_GROUP_ID, RESOLUTION_ITEM_BASE + i, i, context.getString(resolution.nameRes))
					.setCheckable(true)
					.setChecked(currentResolution == resolution)
			}
			resolutionMenu.setGroupCheckable(RESOLUTION_GROUP_ID, true, true)
			val currentQualityIndex = qualityProfiles.keys.indexOf(qualityController.currentQuality)
			if (currentQualityIndex != -1) {
				menu.getItem(currentQualityIndex)?.let { item ->
					item.isChecked = true
				}
			}

			setOnDismissListener {
				videoPlayerAdapter.leanbackOverlayFragment.setFading(true)
				popup = null
			}
			setOnMenuItemClickListener { menuItem ->
				if (menuItem.itemId >= RESOLUTION_ITEM_BASE) {
					userPreferences[UserPreferences.maxVideoResolution] =
						MaxVideoResolution.entries[menuItem.itemId - RESOLUTION_ITEM_BASE]
				} else {
					qualityController.currentQuality = qualityProfiles.keys.elementAt(menuItem.itemId)
				}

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
