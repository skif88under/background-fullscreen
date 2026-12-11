package com.skif88under.backgroundfullscreen

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import rikka.shizuku.Shizuku
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private val prefs by lazy { getSharedPreferences("fullscreen", MODE_PRIVATE) }
    private lateinit var status: TextView
    private lateinit var list: LinearLayout
    private val selected = linkedSetOf<String>()
    private val permissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == REQUEST_CODE) {
            if (grantResult == PackageManager.PERMISSION_GRANTED) {
                status.text = "Shizuku: разрешение получено"
                applyPolicy()
            } else {
                status.text = "Shizuku: разрешение не выдано"
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selected.addAll(prefs.getStringSet(KEY_SELECTED, emptySet()) ?: emptySet())
        Shizuku.addRequestPermissionResultListener(permissionListener)
        buildUi()
        refreshStatus()
        renderApps()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        worker.shutdown()
        super.onDestroy()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 20)
            setBackgroundColor(0xFFF5F6F8.toInt())
        }
        val title = TextView(this).apply {
            text = "Background Fullscreen"
            textSize = 25f
            setTextColor(0xFF15171A.toInt())
            typeface = Typeface.DEFAULT_BOLD
        }
        root.addView(title)
        root.addView(TextView(this).apply {
            text = "Выбери приложения, для которых нужно попробовать включить immersive fullscreen."
            textSize = 14f
            setTextColor(0xFF555B65.toInt())
            setPadding(0, 8, 0, 14)
        })
        status = TextView(this).apply {
            textSize = 14f
            setTextColor(0xFF245B43.toInt())
            setPadding(0, 10, 0, 14)
        }
        root.addView(status)
        val permissionButton = Button(this).apply {
            text = "Подключить Shizuku"
            setOnClickListener { requestShizukuPermission() }
        }
        root.addView(permissionButton)
        root.addView(Button(this).apply {
            text = "Обновить список приложений"
            setOnClickListener { renderApps() }
        })
        root.addView(Button(this).apply {
            text = "Применить выбранные"
            setOnClickListener { applyPolicy() }
        })
        root.addView(Button(this).apply {
            text = "Отключить fullscreen для всех"
            setOnClickListener {
                selected.clear()
                saveSelection()
                renderApps()
                applyPolicy()
            }
        })
        root.addView(TextView(this).apply {
            text = "Приложения"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFF15171A.toInt())
            setPadding(0, 18, 0, 8)
        })
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply { addView(list) }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun refreshStatus() {
        status.text = when {
            !Shizuku.pingBinder() -> "Shizuku: не запущен. Запусти службу Shizuku."
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> "Shizuku: подключён, разрешение есть."
            else -> "Shizuku: запущен, требуется разрешение."
        }
    }

    private fun requestShizukuPermission() {
        if (!Shizuku.pingBinder()) {
            Toast.makeText(this, "Сначала запусти Shizuku", Toast.LENGTH_LONG).show()
            refreshStatus()
            return
        }
        when (Shizuku.checkSelfPermission()) {
            PackageManager.PERMISSION_GRANTED -> {
                Toast.makeText(this, "Разрешение уже выдано", Toast.LENGTH_SHORT).show()
                refreshStatus()
            }
            else -> Shizuku.requestPermission(REQUEST_CODE)
        }
    }

    @Suppress("DEPRECATION")
    private fun renderApps() {
        list.removeAllViews()
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = packageManager.queryIntentActivities(intent, 0)
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .sortedBy { it.loadLabel(packageManager).toString().lowercase() }

        for (app in apps) {
            val check = CheckBox(this).apply {
                text = app.loadLabel(packageManager).toString()
                textSize = 15f
                setTextColor(0xFF202329.toInt())
                isChecked = selected.contains(app.packageName)
                setPadding(4, 8, 4, 8)
                setOnCheckedChangeListener { _, checked ->
                    if (checked) selected.add(app.packageName) else selected.remove(app.packageName)
                    saveSelection()
                    applyPolicy()
                }
            }
            list.addView(check)
            list.addView(TextView(this).apply {
                text = app.packageName
                textSize = 11f
                setTextColor(0xFF7A808A.toInt())
                setPadding(34, 0, 0, 8)
            })
        }
        if (apps.isEmpty()) list.addView(TextView(this).apply { text = "Приложения не найдены." })
    }

    private fun saveSelection() {
        prefs.edit().putStringSet(KEY_SELECTED, selected.toSet()).apply()
    }

    private fun applyPolicy() {
        if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            refreshStatus()
            return
        }
        val packages = selected.joinToString(",")
        val command = if (packages.isBlank()) {
            "settings delete global policy_control"
        } else {
            "settings put global policy_control immersive.full=$packages"
        }
        status.text = "Применяю настройки…"
        worker.execute {
            try {
                val process = Shizuku.newProcess(arrayOf("sh", "-c", command), null, null)
                val output = process.inputStream.bufferedReader().use { it.readText() }
                val error = process.errorStream.bufferedReader().use { it.readText() }
                val exit = process.waitFor()
                runOnUiThread {
                    status.text = if (exit == 0) {
                        "Команда выполнена. Если интерфейс не изменился, прошивка может не поддерживать policy_control."
                    } else {
                        "Не удалось применить (код $exit): $error $output"
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { status.text = "Ошибка Shizuku: ${e.message}" }
            }
        }
    }

    companion object {
        private const val REQUEST_CODE = 1001
        private const val KEY_SELECTED = "selected_packages"
    }
}
