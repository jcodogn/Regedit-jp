package com.regeditjp.app

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class FloatingPanelService : Service() {
    private lateinit var wm: WindowManager
    private var floating: View? = null
    private val blue = Color.rgb(41, 148, 255)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (floating == null) createPanel()
        return START_NOT_STICKY
    }

    private fun createPanel() {
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(16, 12, 16, 12)
            setBackgroundColor(Color.rgb(10, 19, 34))
        }
        val header = TextView(this).apply {
            text = "REGEDIT JP   ⋮"; textSize = 16f; setTextColor(blue); setPadding(4, 4, 4, 12)
        }
        root.addView(header)
        val prefs = getSharedPreferences("jp_settings", Context.MODE_PRIVATE)
        listOf("Sensibilidade personalizada" to "sensitivity", "Configuração de HUD" to "hud", "Otimizador Wi-Fi" to "wifi_info", "Avisos de integridade" to "integrity").forEach { (title, key) ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            val tv = TextView(this).apply { text = title; textSize = 12f; setTextColor(Color.WHITE) }
            val sw = android.widget.Switch(this).apply {
                isChecked = prefs.getBoolean(key, false)
                setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean(key, checked).apply() }
            }
            row.addView(tv, LinearLayout.LayoutParams(0, -2, 1f)); row.addView(sw)
            root.addView(row)
        }
        val note = TextView(this).apply {
            text = "Ajustes locais • não modifica o jogo"
            textSize = 10f
            setTextColor(Color.LTGRAY)
            setPadding(4, 10, 4, 2)
        }
        root.addView(note)
        val close = TextView(this).apply {
            text = "FECHAR PAINEL"; textSize = 12f; setTextColor(blue); setPadding(4, 14, 4, 4)
            setOnClickListener { stopSelf() }
        }
        root.addView(close)
        val type = if (android.os.Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE
        val params = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT)
        params.gravity = Gravity.TOP or Gravity.END; params.x = 24; params.y = 180
        var startX = 0; var startY = 0; var touchX = 0f; var touchY = 0f
        header.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> { startX = params.x; startY = params.y; touchX = event.rawX; touchY = event.rawY; true }
                MotionEvent.ACTION_MOVE -> { params.x = startX - (event.rawX - touchX).toInt(); params.y = startY + (event.rawY - touchY).toInt(); wm.updateViewLayout(root, params); true }
                else -> false
            }
        }
        floating = root
        wm.addView(root, params)
    }

    override fun onDestroy() {
        floating?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        floating = null
        super.onDestroy()
    }
}
