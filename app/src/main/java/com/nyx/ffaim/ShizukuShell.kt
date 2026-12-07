package com.nyx.ffaim

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

object ShizukuShell {
    fun swipe(x1: Int, y1: Int, x2: Int, y2: Int, duration: Int) {
        if (Shizuku.isPreV11() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            return
        }
        
        Thread {
            try {
                // input swipe é o comando mais confiável do Android pra simular arrasto
                val cmd = "input swipe $x1 $y1 $x2 $y2 $duration"
                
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
                
                process.waitFor()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }.start()
    }
}
