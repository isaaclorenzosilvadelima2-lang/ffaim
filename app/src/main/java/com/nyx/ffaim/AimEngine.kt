package com.nyx.ffaim

import android.graphics.Bitmap
import android.os.SystemClock
import kotlin.math.abs
import kotlin.math.hypot

object AimEngine {

    @Volatile var enabled = false
    @Volatile var fovPx = 220f
    @Volatile var smooth = 0.5f 
    @Volatile var delayMs = 100L 
    @Volatile var headOffset = 15f

    @Volatile var screenW = 1080
    @Volatile var screenH = 2400
    @Volatile var captureW = 540
    @Volatile var captureH = 1200

    @Volatile var targetFound = false
    @Volatile var currentTargets: List<Detector.Target> = emptyList()

    private var lastShot = 0L
    private var lastTimeTargetFound = 0L // MEMÓRIA DO ESP

    fun onFrame(bmp: Bitmap) {
        // Se soltar o botão A, apaga tudo na hora (economiza processamento)
        if (!enabled) {
            targetFound = false
            currentTargets = emptyList()
            lastTimeTargetFound = 0L
            return
        }

        val now = SystemClock.uptimeMillis()
        val targets = Detector.detect(bmp)

        // LÓGICA DE MEMÓRIA: Se achou, atualiza. Se não achou, mas achou recentemente, segura na tela.
        if (targets.isNotEmpty()) {
            targetFound = true
            currentTargets = targets
            lastTimeTargetFound = now
        } else {
            // Se faz mais de 500ms que não acha nada, aí sim apaga a caixa
            if (now - lastTimeTargetFound > 500) {
                targetFound = false
                currentTargets = emptyList()
                return
            }
        }

        // A MIRA SÓ PUXA SE TIVER ALVO NA MEMÓRIA
        if (currentTargets.isEmpty()) return

        val ccx = captureW / 2f
        val ccy = captureH / 2f
        val fovCap = fovPx * (captureW.toFloat() / screenW)

        var best: Detector.Target? = null
        var bestDist = Float.MAX_VALUE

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

        if (abs(dx) < 3f && abs(dy) < 3f) return

        // Aumentei a duração do gesto para 60L (60 milissegundos)
        AimAccessibilityService.instance?.drag(scx, scy, scx + dx, scy + dy, 60L)
        lastShot = now
    }
}
