package it.sparetimedevlabs.myschooldiary.design

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
actual fun SecureScreenEffect() {
    val context = LocalContext.current
    val customController = LocalWindowSecurityController.current

    DisposableEffect(context, customController) {
        if (customController != null) {
            customController.enableSecure()
            onDispose {
                customController.disableSecure()
            }
        } else {
            val activity = context.findActivity()
            val window = activity?.window
            window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            onDispose {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }
}
