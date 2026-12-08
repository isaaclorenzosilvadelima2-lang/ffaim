package com.nyx.ffaim

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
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
        val path = Path().apply {
            moveTo(x0, y0)
            // Cria pontos no meio do caminho pra parecer um dedo humano deslizando
            val steps = 5
            for (i in 1..steps) {
                val t = i.toFloat() / steps
                lineTo(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t)
            }
        }
        
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, ms))
            .build()
            
        dispatchGesture(gesture, null, null)
    }
}
