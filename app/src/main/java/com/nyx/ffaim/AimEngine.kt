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
    private var lastTargetTime = 0L 

    fun onFrame(bmp: Bitmap) {
        val now = SystemClock.uptimeMillis()
        val targets = Detector.detect(bmp)

        // 1. Lógica do ESP (SEMPRE ATIVO, independente do botão A)
        if (targets.isEmpty()) {
            if (now - lastTargetTime > 500) { // Segura a caixa por meio segundo se perder de vista
                targetFound = false
                currentTargets = emptyList()
            }
        } else {
            targetFound = true
            currentTargets = targets
            lastTargetTime = now
        }

        // 2. Lógica do Aimbot (SÓ RODA SE ESTIVER SEGURANDO O BOTÃO A)
        if (!enabled) return

        if (targets.isEmpty()) return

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

        val tgt = best ?: return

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
