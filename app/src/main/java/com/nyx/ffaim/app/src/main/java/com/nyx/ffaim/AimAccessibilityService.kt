package com.nyx.ffaim

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

class AimAccessibilityService : AccessibilityService() {

    companion object {
        var instance: AimAccessibilityService? = null
        var currentPackage: String? = null
    }

    override fun onServiceConnected() {
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            event.packageName?.let { currentPackage = it.toString() }
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    fun drag(x0: Float, y0: Float, x1: Float, y1: Float, ms: Long) {
        val path = Path().apply {
            moveTo(x0, y0)
            // Em vez de ir reto, vamos fazer uma leve curva (Bézier)
            // Isso engana o sistema e o jogo achar que é um dedo humano
            val midX = (x0 + x1) / 2f
            val midY = (y0 + y1) / 2f
            
            // Adiciona um ponto de controle no meio do caminho
            quadraticBezierTo(x0, midY, midX, midY)
            quadraticBezierTo(x1, midY, x1, y1)
        }
        
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, ms))
            .build()
            
        dispatchGesture(gesture, null, null)
    }
}
