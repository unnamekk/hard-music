package com.example.hardemusic

internal data class LibraryAccess(
    val audioGranted: Boolean = false,
    val completed: Boolean = false,
    val audioRequested: Boolean = false,
    val needsSettings: Boolean = false,
    val offerNotifications: Boolean = false
) {
    val showWelcome get() = !completed || !audioGranted
}
