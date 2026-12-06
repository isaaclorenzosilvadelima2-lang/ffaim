package com.nyx.ffaim

import android.graphics.Bitmap
import kotlin.math.hypot

object Detector {
    private const val STRIDE = 2 
    private const val CELL = 8
    private const val MIN_HITS = 3

    data class Target(val x: Float, val yBottom: Float, val weight: Int)

    fun detect(bmp: Bitmap): List<Target> {
        val w = bmp.width
        val h = bmp.height
        val cols = (w + CELL - 1) / CELL
        val rows = (h + CELL - 1) / CELL
        val hits = IntArray(cols * rows)
        val sumX = FloatArray(cols * rows)
        val maxY = IntArray(cols * rows)
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)

        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val p = px[y * w + x]
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                
                // FILTRO CIRÚRGICO: Vermelho vivo (Nome dos inimigos)
                // Exige R muito alto e G/B muito baixos pra não pegar madeira ou laranja
                if (r > 180 && g < 60 && b < 60 && r - g > 120 && r - b > 120) {
                    // Ignora o topo (HUD) e o fundo (Controles)
                    if (y > h * 0.15 && y < h * 0.75) {
                        val i = (y / CELL) * cols + (x / CELL)
                        hits[i]++
                        sumX[i] += x.toFloat()
                        if (y > maxY[i]) maxY[i] = y
                    }
                }
                x += STRIDE
            }
            y += STRIDE
        }

        val raw = ArrayList<Target>()
        for (r in 0 until rows) for (c in 0 until cols) {
            val i = r * cols + c
            if (hits[i] >= MIN_HITS) {
                raw.add(Target(sumX[i] / hits[i], maxY[i].toFloat(), hits[i]))
            }
        }
        return merge(raw)
    }

    private fun merge(list: List<Target>): List<Target> {
        val out = ArrayList<Target>()
        val used = BooleanArray(list.size)
        for (i in list.indices) {
            if (used[i]) continue
            var cx = list[i].x
            var by = list[i].yBottom
            var wsum = list[i].weight
            used[i] = true
            for (j in i + 1 until list.size) {
                if (used[j]) continue
                if (hypot(list[j].x - cx, list[j].yBottom - by) < CELL * 3f) {
                    cx = (cx * wsum + list[j].x * list[j].weight) / (wsum + list[j].weight)
                    by = maxOf(by, list[j].yBottom)
                    wsum += list[j].weight
                    used[j] = true
                }
            }
            out.add(Target(cx, by, wsum))
        }
        return out
    }
}
