package com.nyx.ffaim

import android.graphics.Bitmap
import android.os.SystemClock
import kotlin.math.abs
import kotlin.math.hypot

object AimEngine {

    @Volatile var enabled = false
    @Volatile var fovPx = 220f
    @Volatile var smooth = 0.8f 
    @Volatile var delayMs = 100L 
    @Volatile var headOffset = 30f // Aumentei o offset pra puxar na cabeça

    @Volatile var screenW = 1080
    @Volatile var screenH = 2400
    @Volatile var captureW = 540
    @Volatile var captureH = 1200

    @Volatile var targetFound = false
    @Volatile var currentTargets: List<Detector.Target> = emptyList()
    
    @Volatile var debugCount = 0
    @Volatile var debugAccessibility = false

    private var lastShot = 0L

    fun onFrame(bmp: Bitmap) {
        val now = SystemClock.uptimeMillis()
        debugAccessibility = AimAccessibilityService.instance != null

        val targets = Detector.detect(bmp)
        
        val ccx = captureW / 2f
        val ccy = captureH / 2f
        val fovCap = fovPx * (captureW.toFloat() / screenW)

        val validTargets = ArrayList<Detector.Target>()
        for (t in targets) {
            val d = hypot(t.x - ccx, t.yBottom - ccy)
            if (d <= fovCap) {
                validTargets.add(t)
            }
        }

        debugCount = validTargets.size

        if (validTargets.isNotEmpty()) {
            targetFound = true
            currentTargets = validTargets.sortedBy { hypot(it.x - ccx, it.yBottom - ccy) }.take(3)
        } else {
            targetFound = false
            currentTargets = emptyList()
        }

        if (!enabled) return
        if (currentTargets.isEmpty()) return

        val tgt = currentTargets.first() 

        if (now - lastShot < delayMs) return

        val sx = tgt.x * (screenW.toFloat() / captureW)
        val sy = tgt.yBottom * (screenH.toFloat() / captureH)
        val scx = screenW / 2f
        val scy = screenH / 2f
        
        var dx = (sx - scx) * smooth
        var dy = (sy - scy) * smooth

        // SE O PUXÃO FOR MUITO PEQUENO, FORÇA UM PUXÃO DE 20 PIXELS
        // (O celular ignora toques de 1 ou 2 pixels, então isso garante que ele mexa)
        if (abs(dx) < 20f && dx != 0f) dx = if (dx > 0) 20f else -20f
        if (abs(dy) < 20f && dy != 0f) dy = if (dy > 0) 20f else -20f

        // Manda o toque durar 100 milissegundos (tempo de sobra pro jogo registrar)
        AimAccessibilityService.instance?.drag(scx, scy, scx + dx, scy + dy, 100L)
        lastShot = now
    }
}
