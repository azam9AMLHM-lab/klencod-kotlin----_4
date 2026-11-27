package com.example.darknesskeyboard

import android.app.Activity
import android.app.Service
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class FloatingTurboService : Service() {

    private lateinit var windowManager: WindowManager
    private var floatingView: View? = null
    private var isTurboOn = true

    override fun onBind(intent: Intent?): IBinder? = null

    private fun boxBg(colorHex: String, strokeHex: String, radius: Float = 24f): GradientDrawable {
        return GradientDrawable().apply {
            cornerRadius = radius
            setColor(Color.parseColor(colorHex))
            setStroke(3, Color.parseColor(strokeHex))
        }
    }

    private fun pushTurboPayloadToClipboard() {
        val prefs = getSharedPreferences("turbo_text_70_slots", Context.MODE_PRIVATE)
        val enabledList = (1..70).mapNotNull { i ->
            val enabled = prefs.getBoolean("slot_enabled_$i", false)
            val txt = prefs.getString("slot_text_$i", "") ?: ""
            if (enabled && txt.isNotBlank()) txt else null
        }
        val payload = if (enabledList.isNotEmpty()) enabledList.joinToString(" ") else "وضع الطيارة مفعل"
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("turbo_mode", payload))
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = boxBg("#09090B", "#3F3F46", 26f)
            setPadding(28, 22, 28, 22)
        }

        val titleTv = TextView(this).apply {
            text = "الملاأاك ظلااآم تام ):"
            textSize = 15f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 14)
        }

        val toggleBtn = Button(this).apply {
            text = "ON"
            textSize = 16f
            setTextColor(Color.WHITE)
            background = boxBg("#15803D", "#4ADE80", 18f)
            layoutParams = LinearLayout.LayoutParams(240, 100)
        }

        val statusTv = TextView(this).apply {
            text = "طياره شغال"
            textSize = 12f
            setTextColor(Color.parseColor("#4ADE80"))
            gravity = Gravity.CENTER
            setPadding(0, 10, 0, 0)
        }

        fun syncState() {
            if (isTurboOn) {
                toggleBtn.text = "ON"
                toggleBtn.background = boxBg("#15803D", "#4ADE80", 18f)
                container.background = boxBg("#09090B", "#22C55E", 26f)
                statusTv.text = "طياره شغال"
                statusTv.setTextColor(Color.parseColor("#4ADE80"))
                pushTurboPayloadToClipboard()
            } else {
                toggleBtn.text = "OFF"
                toggleBtn.background = boxBg("#991B1B", "#F87171", 18f)
                container.background = boxBg("#09090B", "#52525B", 26f)
                statusTv.text = "متوقف"
                statusTv.setTextColor(Color.parseColor("#A1A1AA"))
            }
        }

        toggleBtn.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            isTurboOn = !isTurboOn
            syncState()
        }

        container.addView(titleTv)
        container.addView(toggleBtn)
        container.addView(statusTv)

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 60
            y = 260
        }

        // سحب المربع بإصبعك لأي مكان على الشاشة
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f

        container.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    windowManager.updateViewLayout(v, params)
                    true
                }
                else -> false
            }
        }

        syncState()
        floatingView = container
        windowManager.addView(floatingView, params)
    }

    override fun onDestroy() {
        floatingView?.let {
            windowManager.removeView(it)
            floatingView = null
        }
        super.onDestroy()
    }
}

class MainActivity : Activity() {

    private val overlayRequestCode = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#060608"))
            setPadding(32, 32, 32, 32)
        }

        val info = TextView(this).apply {
            text = "الملاأاك ظلااآم تام ):\nتشغيل المربع العائم فوق الشاشة"
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 24)
        }

        val startBtn = Button(this).apply {
            text = "إظهار المربع ON / OFF"
            textSize = 16f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#15803D"))
            setOnClickListener { ensureOverlayAndStart() }
        }

        val stopBtn = Button(this).apply {
            text = "إخفاء المربع"
            textSize = 15f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#991B1B"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 20, 0, 0)
            }
            setOnClickListener {
                stopService(Intent(this@MainActivity, FloatingTurboService::class.java))
            }
        }

        root.addView(info)
        root.addView(startBtn)
        root.addView(stopBtn)
        setContentView(root)

        ensureOverlayAndStart()
    }

    private fun ensureOverlayAndStart() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "فعّل الظهور فوق التطبيقات ثم ارجع", Toast.LENGTH_LONG).show()
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivityForResult(intent, overlayRequestCode)
        } else {
            startService(Intent(this, FloatingTurboService::class.java))
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == overlayRequestCode) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && Settings.canDrawOverlays(this)) {
                startService(Intent(this, FloatingTurboService::class.java))
            } else {
                Toast.makeText(this, "لم يتم تفعيل الصلاحية بعد", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
