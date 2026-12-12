package com.gfemu.app

import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView

    private val pickRom = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) analyzeRom(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            setPadding(60, 80, 60, 60)
        }

        val title = TextView(this).apply {
            text = "GFEmu"
            setTextColor(Color.WHITE)
            textSize = 32f
        }

        val engineLabel = TextView(this).apply {
            text = getEngineInfo()
            setTextColor(Color.parseColor("#00E676"))
            textSize = 14f
            setPadding(0, 12, 0, 48)
        }

        tvStatus = TextView(this).apply {
            text = "Система готова.\nВыберите файл прошивки (.zip / .img) для анализа и подготовки песочницы."
            setTextColor(Color.LTGRAY)
            textSize = 15f
            setBackgroundColor(Color.parseColor("#121212"))
            setPadding(40, 40, 40, 40)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }

        val btnAdd = Button(this).apply {
            text = "+ ВЫБРАТЬ ПРОШИВКУ"
            setBackgroundColor(Color.parseColor("#1E1E1E"))
            setTextColor(Color.WHITE)
            textSize = 16f
            gravity = Gravity.CENTER
            setOnClickListener { pickRom.launch("*/*") }
        }

        root.addView(title)
        root.addView(engineLabel)
        root.addView(tvStatus)
        root.addView(btnAdd)
        setContentView(root)
    }

    private fun analyzeRom(uri: Uri) {
        var fileName = "firmware.bin"
        contentResolver.query(uri, null, null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) fileName = c.getString(idx)
            }
        }

        tvStatus.text = "Копирование образа:\n$fileName..."

        Thread {
            try {
                val dir = File(filesDir, "rom_sandbox").apply {
                    if (exists()) deleteRecursively()
                    mkdirs()
                }
                val outFile = File(dir, fileName)
                contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(outFile).use { output -> input.copyTo(output) }
                }

                val mb = outFile.length() / (1024 * 1024)
                var info = "Образ загружен!\nФайл: $fileName\nРазмер: $mb МБ\n"

                if (fileName.endsWith(".zip", true)) {
                    var count = 0
                    var androidVer = ""
                    ZipInputStream(outFile.inputStream()).use { zis ->
                        var entry = zis.nextEntry
                        while (entry != null) {
                            count++
                            if (entry.name.endsWith("build.prop")) {
                                val text = zis.bufferedReader().readText()
                                val ver = text.lines().find { it.startsWith("ro.build.version.release=") }
                                val abi = text.lines().find { it.startsWith("ro.product.cpu.abi=") }
                                androidVer = "\nОбнаружена прошивка:\n${ver ?: ""}\n${abi ?: ""}"
                            }
                            entry = zis.nextEntry
                        }
                    }
                    info += "Файлов в архиве: $count$androidVer"
                }

                runOnUiThread { tvStatus.text = info }
            } catch (e: Exception) {
                runOnUiThread { tvStatus.text = "Ошибка: ${e.message}" }
            }
        }.start()
    }

    external fun getEngineInfo(): String

    companion object {
        init { System.loadLibrary("gfemu") }
    }
}
