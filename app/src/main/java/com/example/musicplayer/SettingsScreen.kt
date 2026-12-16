package com.example.musicplayer

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, playerManager: PlayerManager) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }

    var notifications by remember { mutableStateOf(prefs.getBoolean("notifications", true)) }
    var darkMode by remember { mutableStateOf(prefs.getBoolean("dark_mode", false)) }
    var sleepTimer by remember { mutableStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Настройки") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Назад")
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Уведомления")
                Switch(checked = notifications, onCheckedChange = {
                    notifications = it
                    prefs.edit().putBoolean("notifications", it).apply()
                })
            }

            Spacer(Modifier.height(16.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Тёмная тема")
                Switch(checked = darkMode, onCheckedChange = {
                    darkMode = it
                    prefs.edit().putBoolean("dark_mode", it).apply()
                })
            }

            Spacer(Modifier.height(24.dp))

            Text("Таймер сна", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "Выкл", 15 to "15 мин", 30 to "30 мин", 60 to "60 мин").forEach { (min, label) ->
                    FilterChip(
                        selected = sleepTimer == min,
                        onClick = {
                            sleepTimer = min
                            playerManager.setSleepTimer(min)
                        },
                        label = { Text(label) }
                    )
                }
            }
        }
    }
}
