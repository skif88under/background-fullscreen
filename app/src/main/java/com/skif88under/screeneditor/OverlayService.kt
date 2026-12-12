package com.skif88under.screeneditor

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private var panel: View? = null
    private var preview: TextView? = null
    private lateinit var params: WindowManager.LayoutParams

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        if (!android.provider.Settings.canDrawOverlays(this)) { stopSelf(); return }
        showEditor()
    }

    private fun showEditor() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 14, 18, 14)
            setBackgroundColor(Color.rgb(28, 30, 34))
        }
        val header = TextView(this).apply {
            text = "SCREEN EDITOR • DEMO"
            setTextColor(Color.WHITE)
            textSize = 14f
            setPadding(0, 0, 0, 10)
        }
        val input = EditText(this).apply {
            hint = "Тестовое значение"
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            isFocusable = true
            isFocusableInTouchMode = true
        }
        input.setOnClickListener {
            input.requestFocus()
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                .showSoftInput(input, InputMethodManager.SHOW_IMPLICIT)
        }
        val apply = Button(this).apply {
            text = "Показать DEMO-метку"
            setOnClickListener {
                val value = input.text.toString().take(32)
                preview?.text = if (value.isBlank()) "DEMO" else "$value  •  DEMO"
                preview?.visibility = View.VISIBLE
            }
        }
        val hide = Button(this).apply {
            text = "Скрыть значение"
            setOnClickListener { preview?.visibility = View.GONE }
        }
        val close = Button(this).apply {
            text = "Закрыть панель"
            setOnClickListener { stopSelf() }
        }
        box.addView(header); box.addView(input); box.addView(apply); box.addView(hide); box.addView(close)
        preview = TextView(this).apply {
            text = "DEMO"
            textSize = 25f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(150, 35, 35))
            setPadding(12, 8, 12, 8)
            visibility = View.GONE
        }
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(box)
            addView(preview)
        }
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE
        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            // The overlay must be focusable so EditText can receive the soft keyboard.
            // NOT_TOUCH_MODAL lets taps outside the panel reach the app underneath.
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 140
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or
                WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
        }
        header.setOnTouchListener(object : View.OnTouchListener {
            private var sx = 0
            private var sy = 0
            private var tx = 0f
            private var ty = 0f
            override fun onTouch(v: View, e: MotionEvent): Boolean {
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        sx = params.x
                        sy = params.y
                        tx = e.rawX
                        ty = e.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = sx + (e.rawX - tx).toInt()
                        params.y = sy + (e.rawY - ty).toInt()
                        wm.updateViewLayout(container, params)
                        return true
                    }
                }
                return e.action == MotionEvent.ACTION_UP
            }
        })
        panel = container
        wm.addView(container, params)
    }

    override fun onDestroy() {
        panel?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        panel = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
