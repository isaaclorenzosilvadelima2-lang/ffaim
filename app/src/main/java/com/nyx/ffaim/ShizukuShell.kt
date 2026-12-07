package com.nyx.ffaim

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

object ShizukuShell {
    fun swipe(x1: Int, y1: Int, x2: Int, y2: Int, duration: Int) {
        // Se o Shizuku não tiver permissão, não faz nada
        if (Shizuku.isPreV11() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            return
        }
        
        Thread {
            try {
                // Comando de ADB puro para deslizar o dedo (o mesmo que um PC usaria)
                val cmd = "input swipe $x1 $y1 $x2 $y2 $duration"
                val process = Shizuku.newProcess(arrayOf("sh", "-c", cmd), null, null)
                process.waitFor()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }.start()
    }
}
