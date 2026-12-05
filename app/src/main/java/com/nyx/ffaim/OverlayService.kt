package com.nyx.ffaim

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import kotlin.math.abs

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private lateinit var fovView: FovView
    private lateinit var panel: LinearLayout
    private lateinit var panelParams: WindowManager.LayoutParams
    private lateinit var fab: TextView
    private lateinit var fabParams: WindowManager.LayoutParams
    private lateinit var aimKey: TextView
    private lateinit var aimKeyParams: WindowManager.LayoutParams
    private lateinit var statusText: TextView

    private val handler = Handler(Looper.getMainLooper())
    private val updateRunnable = object : Runnable {
        override fun run() {
            fovView.invalidate()
            statusText.text = AimEngine.serviceStatus
            handler.postDelayed(this, 33)
        }
    }

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager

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

        panel = buildPanel()
        panelParams = WindowManager.LayoutParams(
            600,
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

        // Texto de status embaixo do botão N
        statusText = TextView(this).apply {
            setTextColor(Color.RED)
            textSize = 10f
            text = "Acessibilidade: OFF"
            gravity = Gravity.CENTER
        }
        
        val fabContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            addView(buildFab())
            addView(statusText)
        }

        fabParams = WindowManager.LayoutParams(
            200,
            200,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 400
        }
        wm.addView(fabContainer, fabParams)
        dragView(fabContainer, fabParams)
        
        // Como o fab agora tá dentro do container, a lógica de clique tem que ser no container
        fabContainer.setOnTouchListener { v, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    val startX = fabParams.x
                    val startY = fabParams.y
                    val downX = e.rawX
                    val downY = e.rawY
                    var moved = false
                    v.setOnTouchListener { innerV, innerE ->
                        when (innerE.action) {
                            MotionEvent.ACTION_MOVE -> {
                                val dx = innerE.rawX - downX
                                val dy = innerE.rawY - downY
                                if (abs(dx) > 8f || abs(dy) > 8f) moved = true
                                fabParams.x = startX + dx.toInt()
                                fabParams.y = startY + dy.toInt()
                                wm.updateViewLayout(v, fabParams)
                            }
                            MotionEvent.ACTION_UP -> {
                                if (!moved) togglePanel()
                                v.setOnTouchListener(null) // Reseta pro original (isso é um hack simples)
                            }
                        }
                        true
                    }
                }
            }
            true
        }

        aimKey = buildAimKey()
        aimKeyParams = WindowManager.LayoutParams(
            140,
            140,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 600
        }
        wm.addView(aimKey, aimKeyParams)
        setupAimKeyTouch()

        handler.post(updateRunnable)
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

    private fun buildAimKey(): TextView = TextView(this).apply {
        text = "A"
        setTextColor(Color.WHITE)
        textSize = 22f
        gravity = Gravity.CENTER
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.argb(210, 200, 0, 0))
        }
    }

    private fun setupAimKeyTouch() {
        aimKey.setOnTouchListener(object : View.OnTouchListener {
            var startX = 0
            var startY = 0
            var downX = 0f
            var downY = 0f
            var moved = false

            override fun onTouch(v: View, e: MotionEvent): Boolean {
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = aimKeyParams.x
                        startY = aimKeyParams.y
                        downX = e.rawX
                        downY = e.rawY
                        moved = false
                        AimEngine.enabled = true
                        aimKey.alpha = 0.5f
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = e.rawX - downX
                        val dy = e.rawY - downY
                        if (abs(dx) > 8f || abs(dy) > 8f) moved = true
                        aimKeyParams.x = startX + dx.toInt()
                        aimKeyParams.y = startY + dy.toInt()
                        wm.updateViewLayout(v, aimKeyParams)
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        AimEngine.enabled = false
                        aimKey.alpha = 1.0f
                    }
                }
                return true
            }
        })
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

        val fovLabel = addLabel(ll, "FOV")
        ll.addView(SeekBar(this).apply {
            max = 500
            progress = 220
            fovLabel.text = "FOV: 220"
            setOnSeekBarChangeListener(seek { p ->
                AimEngine.fovPx = p.toFloat()
                fovView.radius = p.toFloat()
                fovView.invalidate()
                fovLabel.text = "FOV: $p"
            })
        })

        val smoothLabel = addLabel(ll, "Smooth")
        ll.addView(SeekBar(this).apply {
            max = 100
            progress = 80
            smoothLabel.text = "Smooth: 80"
            setOnSeekBarChangeListener(seek { p -> 
                AimEngine.smooth = p / 100f 
                smoothLabel.text = "Smooth: $p"
            })
        })

        val headLabel = addLabel(ll, "Head offset")
        ll.addView(SeekBar(this).apply {
            max = 80
            progress = 15
            headLabel.text = "Head offset: 15"
            setOnSeekBarChangeListener(seek { p -> 
                AimEngine.headOffset = p.toFloat() 
                headLabel.text = "Head offset: $p"
            })
        })

        return ll
    }

    private fun addLabel(parent: LinearLayout, text: String): TextView {
        val tv = TextView(this).apply {
            this.text = text
            setTextColor(Color.WHITE)
            textSize = 14f
            setPadding(0, 15, 0, 5)
        }
        parent.addView(tv)
        return tv
    }

    private fun seek(f: (Int) -> Unit) = object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) = f(p)
        override fun onStartTrackingTouch(sb: SeekBar?) {}
        override fun onStopTrackingTouch(sb: SeekBar?) {}
    }

    override fun onDestroy() {
        handler.removeCallbacks(updateRunnable)
        if (::fovView.isInitialized) wm.removeView(fovView)
        if (::panel.isInitialized) wm.removeView(panel)
        if (::aimKey.isInitialized) wm.removeView(aimKey)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

class FovView(context: Context) : View(context) {
    var radius = 220f
    var alpha = 210
    
    private val fovPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    
    private val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
        color = Color.RED
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.RED
    }
    private val healthBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.GREEN
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        if (AimEngine.targetFound) {
            fovPaint.color = Color.argb(alpha, 255, 0, 0)
        } else {
            fovPaint.color = Color.argb(alpha, 0, 255, 120)
        }
        canvas.drawCircle(width / 2f, height / 2f, radius, fovPaint)
        
        val scaleX = width.toFloat() / AimEngine.captureW
        val scaleY = height.toFloat() / AimEngine.captureH
        
        for (t in AimEngine.currentTargets) {
            val cx = t.x * scaleX
            val cy = (t.yBottom + AimEngine.headOffset) * scaleY
            
            val boxWidth = 100f
            val boxHeight = 200f
            
            val left = cx - boxWidth / 2
            val top = cy - boxHeight / 2
            val right = cx + boxWidth / 2
            val bottom = cy + boxHeight / 2
            
            canvas.drawRect(left, top, right, bottom, boxPaint)
            canvas.drawLine(width / 2f, height.toFloat(), cx, bottom, linePaint)
            
            // Barrinha de vida verde
            canvas.drawRect(right + 5f, top, right + 10f, bottom, healthBarPaint)
        }
    }
}
