package com.nyx.ffaim

import android.graphics.Bitmap
import android.os.SystemClock
import kotlin.math.abs
import kotlin.math.hypot

object AimEngine {

    @Volatile var enabled = false
    @Volatile var fovPx = 220f
    @Volatile var smooth = 0.35f
    @Volatile var delayMs = 60L
    @Volatile var headOffset = 22f

    @Volatile var screenW = 1080
    @Volatile var screenH = 2400
    @Volatile var captureW = 540
    @Volatile var captureH = 1200

    private var lastShot = 0L
    private val targetPackage = "com.dts.freefireth"

    fun onFrame(bmp: Bitmap) {
        if (!enabled) return
        if (AimAccessibilityService.currentPackage != targetPackage) return

        val now = SystemClock.uptimeMillis()
        if (now - lastShot < delayMs) return

        val targets = Detector.detect(bmp)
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

        val sx = tgt.x * (screenW.toFloat() / captureW)
        val sy = tgt.yBottom * (screenH.toFloat() / captureH)
        val scx = screenW / 2f
        val scy = screenH / 2f
        val dx = (sx - scx) * smooth
        val dy = (sy - scy) * smooth

        if (abs(dx) < 2f && abs(dy) < 2f) return

        AimAccessibilityService.instance?.drag(scx, scy, scx + dx, scy + dy, 16L)
        lastShot = now
    }
}
