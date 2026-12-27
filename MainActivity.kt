package com.regeditjp.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.*

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("jp_settings", Context.MODE_PRIVATE) }
    private val blue = Color.rgb(41, 148, 255)
    private val bg = Color.rgb(8, 13, 24)
    private val panel = Color.rgb(17, 30, 50)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        showLogin()
    }

    private fun base(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(24, 28, 24, 24)
        setBackgroundColor(bg)
    }

    private fun label(text: String, size: Float = 16f, color: Int = Color.WHITE): TextView = TextView(this).apply {
        this.text = text; textSize = size; setTextColor(color); setPadding(0, 8, 0, 8)
    }

    private fun button(text: String, action: () -> Unit): Button = Button(this).apply {
        this.text = text; setOnClickListener { action() }
    }

    private fun showLogin() {
        val root = base()
        root.gravity = Gravity.CENTER_VERTICAL
        root.addView(label("REGEDIT JP", 30f, blue))
        root.addView(label("PAINEL DE CONFIGURAÇÕES", 12f, Color.LTGRAY))
        val pass = EditText(this).apply {
            hint = "Senha de acesso"; setSingleLine(true); inputType =  classInputPassword()
            setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
        }
        root.addView(pass)
        root.addView(button("ENTRAR") {
            if (pass.text.toString() == "regeditjp") showDashboard()
            else Toast.makeText(this, "Senha incorreta", Toast.LENGTH_SHORT).show()
        })
        root.addView(label("Ferramenta independente de configurações. Não modifica o Free Fire.", 12f, Color.LTGRAY))
        setContentView(root)
    }

    private fun classInputPassword(): Int = 0x00000081

    private fun showDashboard() {
        val root = base()
        root.addView(label("REGEDIT JP", 28f, blue))
        root.addView(label("PAINEL PRINCIPAL • ANDROID", 12f, Color.LTGRAY))
        val wifi = label(wifiStatus(), 14f, Color.rgb(120, 200, 255))
        root.addView(wifi)
        root.addView(label("CONFIGURAÇÕES", 17f, Color.WHITE))
        addToggle(root, "Sensibilidade personalizada", "sensitivity", true)
        addSlider(root, "Suavidade do controle", "smoothness", 65)
        addSlider(root, "Sensibilidade personalizada", "aim_sensitivity", 75)
        addSlider(root, "Resposta ao arrastar", "drag_response", 50)
        addToggle(root, "Configuração de HUD", "hud", true)
        addToggle(root, "Otimizador informativo de Wi-Fi", "wifi_info", false)
        addToggle(root, "Avisos de integridade do app", "integrity", true)
        root.addView(label("Os ajustes são salvos neste aparelho e servem como referência para configuração manual. Não controlam a mira nem alteram o Free Fire.", 12f, Color.LTGRAY))
        root.addView(button("ATIVAR PAINEL FLUTUANTE") { requestOverlayAndStart() })
        root.addView(button("SAIR") { showLogin() })
        setContentView(root)
    }

    private fun addToggle(root: LinearLayout, title: String, key: String, default: Boolean) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(12, 8, 12, 8); setBackgroundColor(panel)
        }
        val text = TextView(this).apply { this.text = title; textSize = 14f; setTextColor(Color.WHITE) }
        row.addView(text, LinearLayout.LayoutParams(0, -2, 1f))
        val sw = Switch(this).apply {
            isChecked = prefs.getBoolean(key, default)
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean(key, checked).apply() }
        }
        row.addView(sw)
        val lp = LinearLayout.LayoutParams(-1, -2); lp.setMargins(0, 6, 0, 6)
        root.addView(row, lp)
    }


    private fun addSlider(root: LinearLayout, title: String, key: String, default: Int) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 8, 12, 8)
            setBackgroundColor(panel)
        }
        val current = prefs.getInt(key, default)
        val heading = TextView(this).apply {
            text = "$title: $current%"
            textSize = 14f
            setTextColor(Color.WHITE)
        }
        val seek = SeekBar(this).apply {
            max = 100
            progress = current
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar?, value: Int, fromUser: Boolean) {
                    heading.text = "$title: $value%"
                    if (fromUser) prefs.edit().putInt(key, value).apply()
                }
                override fun onStartTrackingTouch(bar: SeekBar?) {}
                override fun onStopTrackingTouch(bar: SeekBar?) {}
            })
        }
        card.addView(heading)
        card.addView(seek)
        val lp = LinearLayout.LayoutParams(-1, -2)
        lp.setMargins(0, 6, 0, 6)
        root.addView(card, lp)
    }

    private fun wifiStatus(): String {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return "Rede: desconectado"
        val caps = cm.getNetworkCapabilities(network) ?: return "Rede: indisponível"
        return if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) "Wi-Fi: conectado à rede local" else "Rede: conectada (não é Wi-Fi)"
    }

    private fun requestOverlayAndStart() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            Toast.makeText(this, "Autorize 'Exibir sobre outros apps' e volte ao REGEDIT JP.", Toast.LENGTH_LONG).show()
            return
        }
        startService(Intent(this, FloatingPanelService::class.java))
        Toast.makeText(this, "Painel flutuante iniciado", Toast.LENGTH_SHORT).show()
    }
}
