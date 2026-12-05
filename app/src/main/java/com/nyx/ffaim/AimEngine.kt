package com.nyx.ffaim

import android.graphics.Bitmap
import android.os.SystemClock
import kotlin.math.abs
import kotlin.math.hypot

object AimEngine {

    @Volatile var enabled = false
    @Volatile var fovPx = 300f 
    @Volatile var smooth = 0.5f 
    @Volatile var delayMs = 50L 
    @Volatile var headOffset = 15f

    @Volatile var screenW = 1080
    @Volatile var screenH = 2400
    @Volatile var captureW = 540
    @Volatile var captureH = 1200

    @Volatile var targetFound = false
    @Volatile var currentTargets: List<Detector.Target> = emptyList()

    private var lastShot = 0L
    private var lastTimeTargetFound = 0L

    fun onFrame(bmp: Bitmap) {
        // 1. Se você SOLTAR o botão A, tudo apaga na mesma hora!
        if (!enabled) {
            targetFound = false
            currentTargets = emptyList()
            lastTimeTargetFound = 0L
            return
        }

        val now = SystemClock.uptimeMillis()
        val targets = Detector.detect(bmp)

        // 2. Se achar o inimigo, atualiza a posição e a memória
        if (targets.isNotEmpty()) {
            targetFound = true
            currentTargets = targets
            lastTimeTargetFound = now
        } else {
            // 3. Se NÃO achar, mas você tá segurando o botão, mantém a caixa e a mira no último lugar por 3 SEGUNDOS
            if (now - lastTimeTargetFound > 3000) {
                targetFound = false
                currentTargets = emptyList()
                return
            }
        }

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

        // 4. Se a mira já estiver quase na cabeça, não faz nada (deixa você controlar)
        // Mas se estiver longe, puxa com força.
        if (abs(dx) < 5f && abs(dy) < 5f) return

        // Manda o dedo fantasma deslizar. (Duração de 50ms pra ser rápido)
        AimAccessibilityService.instance?.drag(scx, scy, scx + dx, scy + dy, 50L)
        lastShot = now
    }
}
