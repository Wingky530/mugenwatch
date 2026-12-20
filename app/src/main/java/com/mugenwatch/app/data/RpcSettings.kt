package com.mugenwatch.app.data

import kotlinx.serialization.Serializable

/**
 * User preferences for Discord Rich Presence rendering.
 * Persisted as JSON in DataStore (see LocalStore.rpcSettings).
 */
@Serializable
data class RpcSettings(
    /** "poster" = anime cover (fallback DEFAULT_IMG), "logo" = MugenWatch logo. */
    val largeImageMode: String = LARGE_IMAGE_POSTER,
    /** small_image = app icon. Mutually exclusive with [showPlaybackStatus]. */
    val showAppIcon: Boolean = false,
    /** small_image = play/pause icon. Mutually exclusive with [showAppIcon]. */
    val showPlaybackStatus: Boolean = true,
    /** true = start timestamp only; false = start + end (progress bar). */
    val timestampsEnabled: Boolean = false,
    /** true = clear presence while paused and send again on play. */
    val hideOnPause: Boolean = false,
    /** true = include the "Watch on MugenWatch" button in the activity. */
    val showWatchButton: Boolean = true,
) {
    companion object {
        const val LARGE_IMAGE_POSTER = "poster"
        const val LARGE_IMAGE_LOGO = "logo"
    }
}
