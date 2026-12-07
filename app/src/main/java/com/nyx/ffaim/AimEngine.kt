package com.nyx.ffaim

import android.graphics.Bitmap
import android.os.SystemClock
import kotlin.math.abs
import kotlin.math.hypot

object AimEngine {

    @Volatile var enabled = false
    @Volatile var fovPx = 300f // Aumentado pra pegar mais longe
    @Volatile var smooth = 0.8f // Rápido
    @Volatile var delayMs = 20L // Quase instantâneo
    @Volatile var headOffset = 10f // Um pouco abaixo do nome = cabeça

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
        debugCount = targets.size

        if (targets.isNotEmpty()) {
            targetFound = true
            // Pega os 3 mais perto do centro
            currentTargets = targets.take(3)
        } else {
            targetFound = false
            currentTargets = emptyList()
        }

        if (!enabled) return
        if (currentTargets.isEmpty()) return

        val ccx = captureW / 2f
        val ccy = captureH / 2f
        val fovCap = fovPx * (captureW.toFloat() / screenW)

        var best: Detector.Target? = null
        var bestDist = Float.MAX_VALUE

        // Acha o inimigo mais próximo do centro, não importa o FOV pro ESP, mas puxa pro mais perto
        for (t in currentTargets) {
            val hx = t.x
            val hy = t.yBottom + headOffset
            val d = hypot(hx - ccx, hy - ccy)
            if (d <= fovCap && d < bestDist) {
                bestDist = d
                best = Detector.Target(hx, hy, t.weight)
            }
        }

        val tgt = best ?: return

        if (now - lastShot < delayMs) return

        val sx = tgt.x * (screenW.toFloat() / captureW)
        val sy = tgt.yBottom * (screenH.toFloat() / captureH)
        val scx = screenW / 2f
        val scy = screenH / 2f
        
        val dx = (sx - scx) * smooth
        val dy = (sy - scy) * smooth

        if (abs(dx) < 2f && abs(dy) < 2f) return

        AimAccessibilityService.instance?.drag(scx, scy, scx + dx, scy + dy, 40L)
        lastShot = now
    }
}
