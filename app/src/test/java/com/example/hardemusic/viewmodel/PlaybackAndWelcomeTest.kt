package com.example.hardemusic.viewmodel

import com.example.hardemusic.LibraryAccess
import com.example.hardemusic.viewmodel.PreviousButton.Action.PREVIOUS
import com.example.hardemusic.viewmodel.PreviousButton.Action.RESTART
import org.junit.Assert.*
import org.junit.Test

class PlaybackAndWelcomeTest {
    private val button = PreviousButton()

    @Test fun firstPressRestartsImmediately() {
        assertEquals(RESTART, button.press(0, true))
    }

    @Test fun fastPairGoesBackOnceAndConsumesSecondTap() {
        assertEquals(RESTART, button.press(1000, true))
        assertEquals(PREVIOUS, button.press(2200, true))
        assertEquals(RESTART, button.press(2240, true))
    }

    @Test fun latePressStartsANewPair() {
        button.press(10, true)
        assertEquals(RESTART, button.press(1211, true))
        assertEquals(PREVIOUS, button.press(2211, true))
    }

    @Test fun firstTrackCannotGoBack() {
        assertEquals(RESTART, button.press(100, false))
        assertEquals(RESTART, button.press(240, false))
    }

    @Test fun changingTrackOrSeekingClearsPendingPress() {
        button.press(100, true)
        button.reset()
        assertEquals(RESTART, button.press(110, true))
    }

    @Test fun firstLaunchWelcomesExistingAndNewUsers() {
        assertTrue(LibraryAccess().showWelcome)
        assertTrue(LibraryAccess(audioGranted = true).showWelcome)
    }

    @Test fun notificationsAreOptional() {
        val access = LibraryAccess(audioGranted = true, completed = true)
        assertFalse(access.showWelcome)
        assertFalse(access.copy(offerNotifications = true).showWelcome)
    }

    @Test fun revokedAudioAccessBlocksLibraryUntilRestored() {
        val access = LibraryAccess(completed = true, audioRequested = true, needsSettings = true)
        assertTrue(access.showWelcome)
        assertFalse(access.copy(audioGranted = true, needsSettings = false).showWelcome)
    }
}
