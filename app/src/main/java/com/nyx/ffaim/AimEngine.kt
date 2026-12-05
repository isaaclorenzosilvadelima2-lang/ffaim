package com.nyx.ffaim

import android.graphics.Bitmap
import android.os.SystemClock
import kotlin.math.abs
import kotlin.math.hypot

object AimEngine {

    @Volatile var enabled = false
    @Volatile var fovPx = 150f // FOV menor, só pega o que tá perto da mira
    @Volatile var smooth = 0.3f // Puxão rápido
    @Volatile var delayMs = 0L
    @Volatile var headOffset = 0f // 0 significa puxar pro final do nome (cabeça)

    @Volatile var screenW = 1080
    @Volatile var screenH = 2400
    @Volatile var captureW = 540
    @Volatile var captureH = 1200

    @Volatile var targetFound = false
    @Volatile var currentTargets: List<Detector.Target> = emptyList()

    private var lastShot = 0L

    fun onFrame(bmp: Bitmap) {
        if (!enabled) {
            targetFound = false
            currentTargets = emptyList()
            return
        }

        val targets = Detector.detect(bmp)
        if (targets.isEmpty()) {
            targetFound = false
            currentTargets = emptyList()
            return
        }

        val ccx = captureW / 2f
        val ccy = captureH / 2f
        // Converte o FOV da tela pra resolução de captura
        val fovCap = fovPx * (captureW.toFloat() / screenW)

        var best: Detector.Target? = null
        var bestDist = Float.MAX_VALUE

        for (t in targets) {
            val hx = t.x
            val hy = t.yBottom + headOffset
            val d = hypot(hx - ccx, hy - ccy)
            
            // Só considera se estiver DENTRO do círculo verde
            if (d <= fovCap && d < bestDist) {
                bestDist = d
                best = Detector.Target(hx, hy, t.weight)
            }
        }

        val tgt = best ?: run {
            targetFound = false
            currentTargets = emptyList()
            return
        }

        targetFound = true
        currentTargets = listOf(tgt) // Manda só o alvo principal pro desenho

        val now = SystemClock.uptimeMillis()
        if (now - lastShot < delayMs) return

        // Converte de volta pra resolução da tela
        val sx = tgt.x * (screenW.toFloat() / captureW)
        val sy = tgt.yBottom * (screenH.toFloat() / captureH)
        val scx = screenW / 2f
        val scy = screenH / 2f
        
        // Calcula a distância que o dedo tem que deslizar
        val dx = (sx - scx) * smooth
        val dy = (sy - scy) * smooth

        // Se a distância for muito pequena, não faz nada (evita tremedeira)
        if (abs(dx) < 5f && abs(dy) < 5f) return

        // Gesto rápido de 20 milissegundos para o jogo registrar
        AimAccessibilityService.instance?.drag(scx, scy, scx + dx, scy + dy, 20L)
        lastShot = now
    }
}
