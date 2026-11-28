package com.nyx.ffaim

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.graphics.Color
import androidx.core.content.ContextCompat

class MainActivity : Activity() {

    private val REQUEST_CAPTURE = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // ISSO VAI MOSTRAR O ERRO NA TELA SE O APP FECHAR
        Thread.setDefaultUncaughtExceptionHandler { _, e ->
            val sw = java.io.StringWriter()
            e.printStackTrace(java.io.PrintWriter(sw))
            val errorMsg = sw.toString()
            
            runOnUiThread {
                val tv = TextView(this).apply {
                    text = "ERRO DETECTADO:\n\n$errorMsg"
                    textSize = 12f
                    setTextColor(Color.RED)
                    setBackgroundColor(Color.WHITE)
                    setPadding(20, 20, 20, 20)
                }
                setContentView(ScrollView(this).apply { addView(tv) })
            }
            try { Thread.sleep(15000) } catch (ignored: Exception) {}
            System.exit(2)
        }

        try {
            if (Build.VERSION.SDK_INT >= 33) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }

            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(60, 160, 60, 60)
            }

            fun btn(text: String, onClick: () -> Unit) =
                Button(this).apply { this.text = text; setOnClickListener { onClick() } }

            col.addView(btn("1. Permitir overlay") {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                )
            })

            col.addView(btn("2. Ativar acessibilidade") {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            })

            col.addView(btn("3. Iniciar") {
                val mgr = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                startActivityForResult(mgr.createScreenCaptureIntent(), REQUEST_CAPTURE)
            })

            col.addView(btn("Parar") {
                stopService(Intent(this, CaptureService::class.java))
                stopService(Intent(this, OverlayService::class.java))
            })

            setContentView(ScrollView(this).apply { addView(col) })
        } catch (e: Exception) {
            val sw = java.io.StringWriter()
            e.printStackTrace(java.io.PrintWriter(sw))
            val tv = TextView(this).apply {
                text = "ERRO NO ONCREATE:\n\n${sw.toString()}"
                textSize = 12f
                setTextColor(Color.RED)
                setBackgroundColor(Color.WHITE)
                setPadding(20, 20, 20, 20)
            }
            setContentView(ScrollView(this).apply { addView(tv) })
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CAPTURE && resultCode == RESULT_OK && data != null) {
            val i = Intent(this, CaptureService::class.java)
                .putExtra("code", resultCode)
                .putExtra("data", data)
            ContextCompat.startForegroundService(this, i)
            startService(Intent(this, OverlayService::class.java))
        }
    }
}
