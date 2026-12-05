package com.nyx.ffaim

import android.graphics.Bitmap
import android.os.SystemClock
import kotlin.math.abs
import kotlin.math.hypot

object AimEngine {

    @Volatile var enabled = false
    @Volatile var fovPx = 220f
    @Volatile var smooth = 0.3f 
    @Volatile var delayMs = 40L 
    @Volatile var headOffset = 0f

    @Volatile var screenW = 1080
    @Volatile var screenH = 2400
    @Volatile var captureW = 540
    @Volatile var captureH = 1200

    @Volatile var targetFound = false
    @Volatile var currentTargets: List<Detector.Target> = emptyList()

    private var lastShot = 0L

    fun onFrame(bmp: Bitmap) {
        // Se soltar o botão A, apaga tudo na tela (economiza bateria e processamento)
        if (!enabled) {
            targetFound = false
            currentTargets = emptyList()
            return
        }

        val now = SystemClock.uptimeMillis()
        val targets = Detector.detect(bmp)
        
        if (targets.isEmpty()) {
            targetFound = false
            currentTargets = emptyList()
            return
        }

        val ccx = captureW / 2f
        val ccy = captureH / 2f
        val fovCap = fovPx * (captureW.toFloat() / screenW)

        var best: Detector.Target? = null
        var bestDist = Float.MAX_VALUE

        for (t in targets) {
            val hx = t.x
            val hy = t.yBottom + headOffset
            val d = hypot(hx - ccx, hy - ccy)
            if (d <= fovCap && d < bestDist) {
                bestDist = d
                best = Detector.Target(hx, hy, t.weight)
            }
        }

        // Se não tiver ninguém dentro do FOV, não mostra nada
        val tgt = best ?: run {
            targetFound = false
            currentTargets = emptyList()
            return
        }

        targetFound = true
        currentTargets = targets // Mostra todos que achou enquanto segura o A

        if (now - lastShot < delayMs) return

        val sx = tgt.x * (screenW.toFloat() / captureW)
        val sy = tgt.yBottom * (screenH.toFloat() / captureH)
        val scx = screenW / 2f
        val scy = screenH / 2f
        val dx = (sx - scx) * smooth
        val dy = (sy - scy) * smooth

        if (abs(dx) < 3f && abs(dy) < 3f) return

        AimAccessibilityService.instance?.drag(scx, scy, scx + dx, scy + dy, 20L)
        lastShot = now
    }
}
