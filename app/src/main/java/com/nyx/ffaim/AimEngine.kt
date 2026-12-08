package com.nyx.ffaim

import android.graphics.Bitmap
import android.os.SystemClock
import kotlin.math.abs
import kotlin.math.hypot

object AimEngine {

    @Volatile var enabled = false
    @Volatile var fovPx = 220f
    @Volatile var smooth = 1.0f 
    @Volatile var delayMs = 100L // 100ms de delay pra dar tempo do gesto anterior terminar
    @Volatile var headOffset = 10f

    @Volatile var screenW = 1080
    @Volatile var screenH = 2400
    @Volatile var captureW = 540
    @Volatile var captureH = 1200

    @Volatile var targetFound = false
    @Volatile var currentTargets: List<Detector.Target> = emptyList()
    
    @Volatile var debugCount = 0

    private var lastShot = 0L

    fun onFrame(bmp: Bitmap) {
        val now = SystemClock.uptimeMillis()
        val targets = Detector.detect(bmp)
        
        val ccx = captureW / 2f
        val ccy = captureH / 2f
        val fovCap = fovPx * (captureW.toFloat() / screenW)

        val validTargets = ArrayList<Detector.Target>()
        for (t in targets) {
            val headY = t.yBottom + headOffset
            val d = hypot(t.x - ccx, headY - ccy)
            if (d <= fovCap) {
                validTargets.add(t)
            }
        }

        debugCount = validTargets.size

        if (validTargets.isNotEmpty()) {
            targetFound = true
            currentTargets = validTargets.sortedBy { 
                hypot(it.x - ccx, (it.yBottom + headOffset) - ccy) 
            }.take(3)
        } else {
            targetFound = false
            currentTargets = emptyList()
        }

        if (!enabled) return
        if (currentTargets.isEmpty()) return

        val tgt = currentTargets.first() 

        if (now - lastShot < delayMs) return

        // Matemática da cabeça
        val rawSy = tgt.yBottom + headOffset
        val sx = tgt.x * (screenW.toFloat() / captureW)
        val sy = rawSy * (screenH.toFloat() / captureH)
        
        val scx = screenW / 2f
        val scy = screenH / 2f
        
        val dx = (sx - scx) * smooth
        val dy = (sy - scy) * smooth

        if (abs(dx) < 3f && abs(dy) < 3f) return

        // CHAMA O ACESSIBILIDADE (Não é mais o Shizuku)
        // Duração de 120 milissegundos pra o jogo registrar o arrasto
        AimAccessibilityService.instance?.drag(scx, scy, scx + dx, scy + dy, 120L)
        
        lastShot = now
    }
}
