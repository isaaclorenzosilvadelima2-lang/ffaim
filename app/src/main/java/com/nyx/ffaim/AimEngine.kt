package com.nyx.ffaim

import android.graphics.Bitmap
import android.os.SystemClock
import kotlin.math.abs
import kotlin.math.hypot

object AimEngine {

    @Volatile var enabled = false
    @Volatile var fovPx = 220f
    @Volatile var smooth = 0.5f 
    @Volatile var delayMs = 30L 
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

        // 1. FILTRA SÓ QUEM TÁ DENTRO DO CÍRCULO (Pro ESP e pra Mira)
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
            // Pega no máximo 3 alvos pra não lotar a tela de caixas
            currentTargets = validTargets.sortedBy { hypot(it.x - ccx, it.yBottom - ccy) }.take(3)
        } else {
            targetFound = false
            currentTargets = emptyList()
        }

        // 2. LÓGICA DA MIRA (SÓ FUNCIONA SE APERTAR O BOTÃO A)
        if (!enabled) return
        if (currentTargets.isEmpty()) return

        // Pega o alvo mais próximo do centro
        val tgt = currentTargets.first() 

        if (now - lastShot < delayMs) return

        val sx = tgt.x * (screenW.toFloat() / captureW)
        val sy = tgt.yBottom * (screenH.toFloat() / captureH)
        val scx = screenW / 2f
        val scy = screenH / 2f
        
        val dx = (sx - scx) * smooth
        val dy = (sy - scy) * smooth

        if (abs(dx) < 3f && abs(dy) < 3f) return

        // Dedo fantasma puxa a mira
        AimAccessibilityService.instance?.drag(scx, scy, scx + dx, scy + dy, 40L)
        lastShot = now
    }
}
