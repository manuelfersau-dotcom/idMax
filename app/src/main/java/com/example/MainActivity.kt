package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.ui.IdgitalApp
import com.example.util.AppUpdateManager
import com.example.util.ShipmentReminderManager
import com.example.util.configureAppCheck

class MainActivity : ComponentActivity() {
    private var pendingDestinationExtra by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.example.util.IdMaxUpdates.check(this)
        if (com.google.firebase.FirebaseApp.initializeApp(this) == null) {
            setContent {
                androidx.compose.material3.MaterialTheme {
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { finish() },
                        title = { androidx.compose.material3.Text("idMax · Configuración pendiente") },
                        text = { androidx.compose.material3.Text("Esta compilación no incluye Firebase de idMax. Instala una versión configurada para iniciar sesión.") },
                        confirmButton = { androidx.compose.material3.TextButton(onClick = { finish() }) {
                            androidx.compose.material3.Text("Cerrar")
                        } }
                    )
                }
            }
            return
        }
        configureAppCheck(this, intent)
        ShipmentReminderManager.ensureChannel(this)
        AppUpdateManager.ensureChannel(this)
        AppUpdateManager.checkAndNotifyAppUpdate(this)
        pendingDestinationExtra = intent?.getStringExtra(ShipmentReminderManager.EXTRA_OPEN_DESTINATION)
        enableEdgeToEdge()
        setContent {
            IdgitalApp(
                pendingDestinationExtra = pendingDestinationExtra,
                onConsumeDestinationExtra = { pendingDestinationExtra = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingDestinationExtra = intent.getStringExtra(ShipmentReminderManager.EXTRA_OPEN_DESTINATION)
    }
}
