package com.nyx.ffaim

import android.graphics.Bitmap
import android.os.SystemClock
import kotlin.math.abs
import kotlin.math.hypot

object AimEngine {

    @Volatile var enabled = false
    @Volatile var fovPx = 220f
    @Volatile var smooth = 0.3f 
    @Volatile var delayMs = 40L // 40ms de delay pra não travar o toque do celular
    @Volatile var headOffset = 0f

    @Volatile var screenW = 1080
    @Volatile var screenH = 2400
    @Volatile var captureW = 540
    @Volatile var captureH = 1200

    @Volatile var targetFound = false
    @Volatile var currentTargets: List<Detector.Target> = emptyList()

    private var lastShot = 0L
    private var lastTargetTime = 0L // Memória da caixa

    fun onFrame(bmp: Bitmap) {
        if (!enabled) {
            targetFound = false
            currentTargets = emptyList()
            return
        }

        val now = SystemClock.uptimeMillis()
        val targets = Detector.detect(bmp)

        // Se não achou ninguém na tela
        if (targets.isEmpty()) {
            // Mas se achou há menos de 400ms, segura a caixa na tela pra não piscar
            if (now - lastTargetTime > 400) {
                targetFound = false
                currentTargets = emptyList()
            }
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

        val tgt = best ?: return

        targetFound = true
        currentTargets = listOf(tgt)
        lastTargetTime = now // Salva o tempo que achou o inimigo

        // Trava de segurança: só puxa a mira se o delay passou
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
