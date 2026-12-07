package com.nyx.ffaim

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

class AimAccessibilityService : AccessibilityService() {

    companion object {
        var instance: AimAccessibilityService? = null
    }

    override fun onServiceConnected() {
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    fun drag(x0: Float, y0: Float, x1: Float, y1: Float, ms: Long) {
        // Usa a Thread principal pro Android executar o toque
        Handler(Looper.getMainLooper()).post {
            val path = Path().apply {
                moveTo(x0, y0)
                // Faz uma linha reta mas dividida em pequenos passos pra parecer humano
                lineTo(x0 + (x1-x0)*0.3f, y0 + (y1-y0)*0.3f)
                lineTo(x0 + (x1-x0)*0.7f, y0 + (y1-y0)*0.7f)
                lineTo(x1, y1)
            }
            val gesture = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0, ms))
                .build()
                
            dispatchGesture(gesture, null, null)
        }
    }
}
