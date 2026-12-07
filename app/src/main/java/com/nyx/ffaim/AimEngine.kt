package com.nyx.ffaim

import android.graphics.Bitmap
import android.os.SystemClock
import kotlin.math.abs
import kotlin.math.hypot

object AimEngine {

    @Volatile var enabled = false
    @Volatile var fovPx = 220f
    @Volatile var smooth = 0.8f 
    @Volatile var delayMs = 50L 
    @Volatile var headOffset = 30f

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
            val d = hypot(t.x - ccx, t.yBottom - ccy)
            if (d <= fovCap) {
                validTargets.add(t)
            }
        }

        debugCount = validTargets.size

        if (validTargets.isNotEmpty()) {
            targetFound = true
            currentTargets = validTargets.sortedBy { hypot(it.x - ccx, it.yBottom - ccy) }.take(3)
        } else {
            targetFound = false
            currentTargets = emptyList()
        }

        // Só puxa a mira se você estiver segurando o botão A
        if (!enabled) return
        if (currentTargets.isEmpty()) return

        val tgt = currentTargets.first() 

        if (now - lastShot < delayMs) return

        val sx = tgt.x * (screenW.toFloat() / captureW)
        val sy = tgt.yBottom * (screenH.toFloat() / captureH)
        val scx = screenW / 2f
        val scy = screenH / 2f
        
        var dx = (sx - scx) * smooth
        var dy = (sy - scy) * smooth

        // Força um puxão mínimo de 20 pixels se estiver muito perto
        if (abs(dx) < 20f && dx != 0f) dx = if (dx > 0) 20f else -20f
        if (abs(dy) < 20f && dy != 0f) dy = if (dy > 0) 20f else -20f

        // Manda o Shizuku injetar o toque na raiz do sistema
        val endX = (scx + dx).toInt()
        val endY = (scy + dy).toInt()
        
        ShizukuShell.swipe(scx.toInt(), scy.toInt(), endX, endY, 50)
        
        lastShot = now
    }
}
