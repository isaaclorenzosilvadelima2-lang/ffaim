package com.nyx.ffaim

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import kotlin.math.abs

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private lateinit var fovView: FovView
    private lateinit var panel: LinearLayout
    private lateinit var panelParams: WindowManager.LayoutParams
    private lateinit var fab: TextView
    private lateinit var fabParams: WindowManager.LayoutParams

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager

        // Camada do FOV
        fovView = FovView(this)
        val fovParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                    or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        wm.addView(fovView, fovParams)

        // Painel
        panel = buildPanel()
        panelParams = WindowManager.LayoutParams(
            520,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 260
        }
        wm.addView(panel, panelParams)
        panel.visibility = View.GONE
        dragView(panel, panelParams)

        // Botão flutuante
        fab = buildFab()
        fabParams = WindowManager.LayoutParams(
            140,
            140,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 400
        }
        wm.addView(fab, fabParams)
        dragView(fab, fabParams)
    }

    private fun togglePanel() {
        panel.visibility =
            if (panel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
    }

    private fun buildFab(): TextView = TextView(this).apply {
        text = "N"
        setTextColor(Color.WHITE)
        textSize = 22f
        gravity = Gravity.CENTER
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.argb(210, 0, 170, 90))
        }
    }

    private fun dragView(view: View, params: WindowManager.LayoutParams) {
        var startX = 0
        var startY = 0
        var downX = 0f
        var downY = 0f
        var moved = false

        view.setOnTouchListener { v, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    downX = e.rawX
                    downY = e.rawY
                    moved = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX
                    val dy = e.rawY - downY
                    if (abs(dx) > 8f || abs(dy) > 8f) moved = true
                    params.x = startX + dx.toInt()
                    params.y = startY + dy.toInt()
                    wm.updateViewLayout(view, params)
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved && view === fab) togglePanel()
                }
            }
            true
        }
    }

    private fun buildPanel(): LinearLayout {
        val ll = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 28, 28, 28)
            setBackgroundColor(Color.argb(185, 10, 10, 10))
        }

        val sw = Switch(this).apply {
            text = "Aimbot"
            setTextColor(Color.WHITE)
            setOnCheckedChangeListener { _, on -> AimEngine.enabled = on }
        }
        ll.addView(sw)

        ll.addView(label("FOV"))
        ll.addView(SeekBar(this).apply {
            max = 500
            progress = 220
            setOnSeekBarChangeListener(seek { p ->
                AimEngine.fovPx = p.toFloat()
                fovView.radius = p.toFloat()
                fovView.invalidate()
            })
        })

        ll.addView(label("FOV opacity"))
        ll.addView(SeekBar(this).apply {
            max = 255
            progress = 210
            setOnSeekBarChangeListener(seek { p ->
                fovView.alpha = p
                fovView.invalidate()
            })
        })

        ll.addView(label("Smooth"))
        ll.addView(SeekBar(this).apply {
            max = 100
            progress = 35
            setOnSeekBarChangeListener(seek { p -> AimEngine.smooth = p / 100f })
        })

        ll.addView(label("Delay (ms)"))
        ll.addView(SeekBar(this).apply {
            max = 300
            progress = 60
            setOnSeekBarChangeListener(seek { p -> AimEngine.delayMs = p.toLong() })
        })

        ll.addView(label("Head offset"))
        ll.addView(SeekBar(this).apply {
            max = 80
            progress = 22
            setOnSeekBarChangeListener(seek { p -> AimEngine.headOffset = p.toFloat() })
        })

        return ll
    }

    private fun label(t: String) = TextView(this).apply {
        text = t
        setTextColor(Color.WHITE)
        textSize = 13f
    }

    private fun seek(f: (Int) -> Unit) = object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) = f(p)
        override fun onStartTrackingTouch(sb: SeekBar?) {}
        override fun onStopTrackingTouch(sb: SeekBar?) {}
    }

    override fun onDestroy() {
        if (::fovView.isInitialized) wm.removeView(fovView)
        if (::panel.isInitialized) wm.removeView(panel)
        if (::fab.isInitialized) wm.removeView(fab)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

class FovView(context: Context) : View(context) {
    var radius = 220f
    var alpha = 210
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        paint.color = Color.argb(alpha, 0, 255, 120)
        canvas.drawCircle(width / 2f, height / 2f, radius, paint)
    }
}
