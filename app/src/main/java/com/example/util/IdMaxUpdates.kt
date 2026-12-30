package com.example.util

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.BuildConfig
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import org.json.JSONObject

object IdMaxUpdates {
    private const val repo = "manuelfersau-dotcom/idMax"

    fun check(activity: Activity, manual: Boolean = false) {
        val prefs = activity.getSharedPreferences("release", 0)
        if (!manual && System.currentTimeMillis() - prefs.getLong("last", 0) < 86400000L) return
        if (manual) Toast.makeText(activity, "Buscando actualizaciones…", Toast.LENGTH_SHORT).show()
        kotlin.concurrent.thread {
            val result = runCatching {
                val connection = URL("https://api.github.com/repos/$repo/releases/latest").openConnection() as HttpsURLConnection
                try {
                    connection.connectTimeout = 6000
                    connection.readTimeout = 6000
                    connection.setRequestProperty("User-Agent", "idMax-Android")
                    check(connection.responseCode == 200)
                    val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                    val tag = json.getString("tag_name").removePrefix("v")
                    val parts = tag.split('.').map { it.toInt() }
                    require(parts.size == 3 && parts.all { it >= 0 })
                    val current = BuildConfig.VERSION_NAME.split('.').map { it.toInt() }
                    val newer = parts.indices.firstOrNull { parts[it] != current[it] }?.let { parts[it] > current[it] } == true
                    prefs.edit().putLong("last", System.currentTimeMillis()).apply()
                    if (newer) tag else ""
                } finally { connection.disconnect() }
            }
            activity.runOnUiThread {
                if (activity.isFinishing || activity.isDestroyed) return@runOnUiThread
                val version = result.getOrNull()
                if (!version.isNullOrBlank()) {
                    AlertDialog.Builder(activity).setTitle("idMax $version disponible")
                        .setMessage("Consulta los cambios y el APK publicado en GitHub.")
                        .setNegativeButton("Después", null)
                        .setPositiveButton("Ver versión") { _, _ ->
                            runCatching { activity.startActivity(Intent(Intent.ACTION_VIEW,
                                Uri.parse("https://github.com/$repo/releases/latest"))) }
                        }.show()
                } else if (manual) {
                    Toast.makeText(activity, if (version == null) "No se pudo consultar una versión publicada."
                        else "idMax está al día.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
