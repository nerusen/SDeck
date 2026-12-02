package com.rdp.sync.ui.screens

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionReconnectPolicyTest {
    @Test
    fun initialConnectionFailureDoesNotStartReconnectLoop() {
        assertFalse(
            shouldAutomaticallyReconnect(
                hasRenderedDesktopFrame = false,
                connecting = false,
                certificateChallengePending = false,
                certificateFailure = false,
                intentionalDisconnect = false,
                userRequestedDisconnect = false
            )
        )
    }

    @Test
    fun unexpectedDisconnectAfterDesktopFrameCanReconnect() {
        assertTrue(
            shouldAutomaticallyReconnect(
                hasRenderedDesktopFrame = true,
                connecting = false,
                certificateChallengePending = false,
                certificateFailure = false,
                intentionalDisconnect = false,
                userRequestedDisconnect = false
            )
        )
    }

    @Test
    fun explicitAndNonRetryableDisconnectsDoNotReconnect() {
        assertFalse(shouldReconnect(certificateChallengePending = true))
        assertFalse(shouldReconnect(certificateFailure = true))
        assertFalse(shouldReconnect(intentionalDisconnect = true))
        assertFalse(shouldReconnect(userRequestedDisconnect = true))
        assertFalse(shouldReconnect(connecting = true))
    }

    private fun shouldReconnect(
        connecting: Boolean = false,
        certificateChallengePending: Boolean = false,
        certificateFailure: Boolean = false,
        intentionalDisconnect: Boolean = false,
        userRequestedDisconnect: Boolean = false
    ): Boolean = shouldAutomaticallyReconnect(
        hasRenderedDesktopFrame = true,
        connecting = connecting,
        certificateChallengePending = certificateChallengePending,
        certificateFailure = certificateFailure,
        intentionalDisconnect = intentionalDisconnect,
        userRequestedDisconnect = userRequestedDisconnect
    )
}
