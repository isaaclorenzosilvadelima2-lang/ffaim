package com.nyx.ffaim

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku
import java.io.DataOutputStream

object ShizukuShell {
    private var lastProcess: Process? = null

    fun swipe(x1: Int, y1: Int, x2: Int, y2: Int, duration: Int) {
        if (Shizuku.isPreV11() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            return
        }
        
        try {
            // Encerra o processo anterior se ele ainda estiver rodando
            lastProcess?.destroy()
        } catch (e: Exception) {}

        Thread {
            try {
                // Usa o input motionevent para simular o arrasto de forma precisa
                val cmd = "input motionevent DOWN $x1 $y1 && sleep 0.0${duration} && input motionevent MOVE $x2 $y2 && input motionevent UP $x2 $y2"
                
                val shizukuClass = Class.forName("rikka.shizuku.Shizuku")
                val newProcessMethod = shizukuClass.getDeclaredMethod(
                    "newProcess", 
                    Array<String>::class.java, 
                    Array<String>::class.java, 
                    String::class.java
                )
                newProcessMethod.isAccessible = true
                
                val process = newProcessMethod.invoke(
                    null, 
                    arrayOf("sh", "-c", cmd), 
                    null, 
                    null
                ) as Process
                
                lastProcess = process
                process.waitFor()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }.start()
    }
}
