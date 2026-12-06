package com.nyx.ffaim

import android.graphics.Bitmap
import android.os.SystemClock
import kotlin.math.abs
import kotlin.math.hypot

object AimEngine {

    @Volatile var enabled = false
    @Volatile var fovPx = 220f
    @Volatile var smooth = 0.5f 
    @Volatile var delayMs = 50L 
    @Volatile var headOffset = 15f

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

        // FILTRO: Só aceita alvos que estão DENTRO do círculo do FOV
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
            // Pega no máximo 3 alvos pra não travar o celular desenhando caixa
            currentTargets = validTargets.sortedBy { hypot(it.x - ccx, it.yBottom - ccy) }.take(3)
        } else {
            targetFound = false
            currentTargets = emptyList()
        }

        if (!enabled) return
        if (currentTargets.isEmpty()) return

        var best: Detector.Target? = null
        var bestDist = Float.MAX_VALUE

        for (t in currentTargets) {
            val hx = t.x
            val hy = t.yBottom + headOffset
            val d = hypot(hx - ccx, hy - ccy)
            if (d < bestDist) {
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

        if (abs(dx) < 5f && abs(dy) < 5f) return

        AimAccessibilityService.instance?.drag(scx, scy, scx + dx, scy + dy, 50L)
        lastShot = now
    }
}
