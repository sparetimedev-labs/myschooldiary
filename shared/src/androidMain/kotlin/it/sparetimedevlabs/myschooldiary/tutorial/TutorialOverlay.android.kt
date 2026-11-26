package it.sparetimedevlabs.myschooldiary.tutorial

import android.os.Build

actual fun platformSupportsRenderBlur(): Boolean {
    return Build.VERSION.SDK_INT >= 31
}
