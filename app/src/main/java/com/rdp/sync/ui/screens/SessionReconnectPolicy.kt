package com.rdp.sync.ui.screens

internal fun shouldAutomaticallyReconnect(
    hasRenderedDesktopFrame: Boolean,
    connecting: Boolean,
    certificateChallengePending: Boolean,
    certificateFailure: Boolean,
    intentionalDisconnect: Boolean,
    userRequestedDisconnect: Boolean
): Boolean = hasRenderedDesktopFrame &&
    !connecting &&
    !certificateChallengePending &&
    !certificateFailure &&
    !intentionalDisconnect &&
    !userRequestedDisconnect
