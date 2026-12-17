package com.example.kursach

import android.app.Activity
import android.graphics.Rect
import android.os.Build
import android.view.ViewTreeObserver
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun isKeyboardVisible(): Boolean {
    val view = LocalView.current
    val activity = LocalContext.current as? Activity
    var windowResized by remember(view) { mutableStateOf(false) }

    DisposableEffect(view, activity) {
        val visibleFrame = Rect()
        val root = view.rootView
        val rootLocation = IntArray(2)
        val listener = ViewTreeObserver.OnGlobalLayoutListener {
            root.getWindowVisibleDisplayFrame(visibleFrame)
            root.getLocationOnScreen(rootLocation)
            val windowBottom = if (Build.VERSION.SDK_INT >= 30 && activity != null) {
                activity.windowManager.currentWindowMetrics.bounds.bottom
            } else {
                rootLocation[1] + root.height
            }
            val hiddenHeight = windowBottom - visibleFrame.bottom
            windowResized = hiddenHeight > 100 * view.resources.displayMetrics.density
        }
        val observer = root.viewTreeObserver
        observer.addOnGlobalLayoutListener(listener)
        listener.onGlobalLayout()

        onDispose {
            if (observer.isAlive) observer.removeOnGlobalLayoutListener(listener)
        }
    }

    return WindowInsets.isImeVisible || windowResized
}
