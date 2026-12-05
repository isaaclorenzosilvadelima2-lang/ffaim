package com.nyx.ffaim

import android.graphics.Bitmap
import android.os.SystemClock
import kotlin.math.abs
import kotlin.math.hypot

object AimEngine {

    @Volatile var enabled = false
    @Volatile var fovPx = 220f
    @Volatile var smooth = 0.8f
    @Volatile var delayMs = 0L
    @Volatile var headOffset = 15f

    @Volatile var screenW = 1080
    @Volatile var screenH = 2400
    @Volatile var captureW = 540
    @Volatile var captureH = 1200

    @Volatile var targetFound = false
    @Volatile var currentTargets: List<Detector.Target> = emptyList()
    
    // Variável pra mostrar na tela se o dedo fantasma tá funcionando
    @Volatile var serviceStatus = if (AimAccessibilityService.instance != null) "Acessibilidade: ON" else "Acessibilidade: OFF"

    private var lastShot = 0L

    fun onFrame(bmp: Bitmap) {
        // Atualiza o status na tela
        serviceStatus = if (AimAccessibilityService.instance != null) "Acessibilidade: ON" else "Acessibilidade: OFF"
        
        if (!enabled) {
            targetFound = false
            currentTargets = emptyList()
            return
        }

        val now = SystemClock.uptimeMillis()
        if (now - lastShot < delayMs) return

        val targets = Detector.detect(bmp)
        
        // Se não achou ninguém, não apaga a caixa na hora (deixa piscar menos)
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

        targetFound = true
        currentTargets = targets

        val sx = tgt.x * (screenW.toFloat() / captureW)
        val sy = tgt.yBottom * (screenH.toFloat() / captureH)
        val scx = screenW / 2f
        val scy = screenH / 2f
        val dx = (sx - scx) * smooth
        val dy = (sy - scy) * smooth

        // Aumentei o tempo do gesto para 150 milissegundos para o Android registrar
        AimAccessibilityService.instance?.drag(scx, scy, scx + dx, scy + dy, 150L)
        lastShot = now
    }
}
