package com.rdp.sync.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

/** Unwrap Activity from Context chain for orientation control */
internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> if (baseContext !== this) baseContext.findActivity() else null
    else -> null
}
