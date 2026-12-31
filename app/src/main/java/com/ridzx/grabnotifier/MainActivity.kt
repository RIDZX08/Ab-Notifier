package com.ridzx.grabnotifier

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Bg = Color(0xFF06100A)
private val Panel = Color(0xFF102017)
private val Neon = Color(0xFF35F078)
private val Muted = Color(0xFFA7B9AC)

class MainActivity : ComponentActivity() {
    private val accessGranted = mutableStateOf(false)
    private val refreshKey = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        accessGranted.value = isListenerEnabled()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Neon, background = Bg, surface = Panel,
                onBackground = Color.White, onSurface = Color.White
            )) {
                Dashboard(
                    context = this,
                    onGrantAccess = {
                        startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    },
                    accessGranted = accessGranted.value,
                    refreshKey = refreshKey.intValue
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        accessGranted.value = isListenerEnabled()
        refreshKey.intValue++
    }

    private fun isListenerEnabled(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: return false
        return enabled.split(":").any {
            ComponentName.unflattenFromString(it)?.packageName == packageName
        }
    }
}

@Composable
private fun Dashboard(
    context: Context,
    onGrantAccess: () -> Unit,
    accessGranted: Boolean,
    refreshKey: Int
) {
    val history = remember { mutableStateListOf<String>() }
    val prefs = remember { context.getSharedPreferences("notifier_settings", Context.MODE_PRIVATE) }
    var soundEnabled by remember { mutableStateOf(prefs.getBoolean("sound_enabled", true)) }
    var vibrationEnabled by remember { mutableStateOf(prefs.getBoolean("vibration_enabled", true)) }
    var voiceEnabled by remember { mutableStateOf(prefs.getBoolean("voice_enabled", true)) }
    LaunchedEffect(refreshKey) {
        history.clear()
        history.addAll(BookingStore.readAll(context))
    }
    Column(
        Modifier.fillMaxSize().background(Bg).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("RIDZX", color = Neon, fontSize = 14.sp)
        Text("GRAB BOOKING ALERT", fontSize = 25.sp, color = Color.White)
        Text("ADVANCE BOOKING NOTIFIER", color = Muted, fontSize = 12.sp)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("MONITOR STATUS", color = Muted, fontSize = 12.sp)
                Text(if (accessGranted) "ACCESS ENABLED" else "ACCESS NOT ENABLED",
                    color = if (accessGranted) Neon else Color(0xFFFFC36B), fontSize = 20.sp)
                Text("Grant Notification Access so Android can deliver Grab Driver notifications to this app.",
                    color = Muted, fontSize = 13.sp)
                Button(onClick = onGrantAccess, modifier = Modifier.fillMaxWidth()) {
                    Text("OPEN NOTIFICATION ACCESS")
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ALERT SETTINGS", color = Neon, fontSize = 16.sp)
                SettingSwitch("Sound alert", soundEnabled) {
                    soundEnabled = it
                    prefs.edit().putBoolean("sound_enabled", it).apply()
                }
                SettingSwitch("Vibration", vibrationEnabled) {
                    vibrationEnabled = it
                    prefs.edit().putBoolean("vibration_enabled", it).apply()
                }
                SettingSwitch("Voice announcement", voiceEnabled) {
                    voiceEnabled = it
                    prefs.edit().putBoolean("voice_enabled", it).apply()
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("BOOKING HISTORY", color = Neon)
            Text("${history.size} alerts", color = Muted, fontSize = 12.sp)
        }
        if (history.isEmpty()) {
            Text("No advance booking alerts yet.", color = Muted)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(history) { item ->
                    Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                        Text(item, Modifier.fillMaxWidth().padding(12.dp), color = Color.White, fontSize = 13.sp)
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Text("Only notifications shown by Grab Driver can be detected. Detection wording will be tuned using a real, redacted sample.",
            color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color.White, fontSize = 14.sp)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
