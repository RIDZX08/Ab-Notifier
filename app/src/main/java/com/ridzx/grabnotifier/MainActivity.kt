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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
            MaterialTheme(colorScheme = darkColorScheme(primary = Neon, background = Bg, surface = Panel, onBackground = Color.White, onSurface = Color.White)) {
                Dashboard(this, { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }, accessGranted.value, refreshKey.intValue)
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
        return enabled.split(":").any { ComponentName.unflattenFromString(it)?.packageName == packageName }
    }
}

@Composable
private fun Dashboard(context: Context, onGrantAccess: () -> Unit, accessGranted: Boolean, refreshKey: Int) {
    val prefs = remember { context.getSharedPreferences("notifier_settings", Context.MODE_PRIVATE) }
    var sound by remember { mutableStateOf(prefs.getBoolean("sound_enabled", true)) }
    var vibration by remember { mutableStateOf(prefs.getBoolean("vibration_enabled", true)) }
    var voice by remember { mutableStateOf(prefs.getBoolean("voice_enabled", true)) }
    var repeat by remember { mutableStateOf(prefs.getInt("repeat_count", 1)) }
    var quietStart by remember { mutableStateOf(prefs.getString("quiet_start", "23:00") ?: "23:00") }
    var quietEnd by remember { mutableStateOf(prefs.getString("quiet_end", "07:00") ?: "07:00") }
    var records by remember { mutableStateOf(BookingStore.readAll(context)) }
    var query by remember { mutableStateOf("") }
    var backupText by remember { mutableStateOf("") }
    var showRestore by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Sedia") }
    LaunchedEffect(refreshKey) { records = BookingStore.readAll(context) }
    val realRecords = records.filterNot { it.test }
    val filtered = records.filter { it.text.contains(query, ignoreCase = true) }
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val todayCount = realRecords.count { it.timestamp > 0 && SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(it.timestamp)) == today }

    Column(Modifier.fillMaxSize().background(Bg).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("RIDZX", color = Neon, fontSize = 14.sp)
        Text("AB-NOTIFIER PRO", fontSize = 25.sp, color = Color.White)
        Text("GRAB ADVANCE BOOKING MONITOR", color = Muted, fontSize = 11.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricCard("TODAY", todayCount.toString(), Modifier.weight(1f))
            MetricCard("TOTAL", realRecords.size.toString(), Modifier.weight(1f))
            MetricCard("TEST", records.count { it.test }.toString(), Modifier.weight(1f))
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("MONITOR STATUS", color = Muted, fontSize = 12.sp)
                    Text(if (accessGranted) "ACTIVE PERMISSION" else "PERMISSION OFF", color = if (accessGranted) Neon else Color(0xFFFFC36B), fontSize = 12.sp)
                }
                Text(if (accessGranted) "Notification access enabled" else "Notification access required", color = Color.White)
                Button(onClick = onGrantAccess, modifier = Modifier.fillMaxWidth()) { Text("OPEN NOTIFICATION ACCESS") }
                Text("Service state is based on Android permission status; actual delivery must be verified with a real Grab notification.", color = Muted, fontSize = 11.sp)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("ALERT SETTINGS", color = Neon)
                SettingSwitch("Sound", sound) { sound = it; prefs.edit().putBoolean("sound_enabled", it).apply() }
                SettingSwitch("Vibration", vibration) { vibration = it; prefs.edit().putBoolean("vibration_enabled", it).apply() }
                SettingSwitch("Voice announcement", voice) { voice = it; prefs.edit().putBoolean("voice_enabled", it).apply() }
                Text("Repeat alert: $repeat time(s)", color = Color.White, fontSize = 13.sp)
                Slider(value = repeat.toFloat(), onValueChange = { repeat = it.toInt().coerceIn(1, 5); prefs.edit().putInt("repeat_count", repeat).apply() }, valueRange = 1f..5f, steps = 3)
                Text("Quiet hours (24-hour format)", color = Muted, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(quietStart, { quietStart = it.take(5); prefs.edit().putString("quiet_start", quietStart).apply() }, label = { Text("Start HH:mm") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(quietEnd, { quietEnd = it.take(5); prefs.edit().putString("quiet_end", quietEnd).apply() }, label = { Text("End HH:mm") }, modifier = Modifier.weight(1f), singleLine = true)
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("TOOLS & DIAGNOSTICS", color = Neon)
                Button(onClick = {
                    BookingStore.add(context, "TEST: Advance booking detected — sample notification", true)
                    records = BookingStore.readAll(context)
                    status = "Test record added to history"
                }, modifier = Modifier.fillMaxWidth()) { Text("RUN TEST DETECTION") }
                Text("Last check: $status", color = Muted, fontSize = 11.sp)
                Text("Listener permission: " + if (accessGranted) "Granted" else "Not granted", color = Muted, fontSize = 12.sp)
                Text("Grab package filter: com.grabtaxi.driver2", color = Muted, fontSize = 12.sp)
                Text("Battery optimisation and device-specific background limits should be checked in Android settings.", color = Muted, fontSize = 11.sp)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("BOOKING HISTORY", color = Neon)
            Text("${realRecords.size} real alerts", color = Muted, fontSize = 11.sp)
        }
        OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Search history") }, singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                val send = Intent(Intent.ACTION_SEND).setType("text/csv").putExtra(Intent.EXTRA_SUBJECT, "RIDZX AB-Notifier history").putExtra(Intent.EXTRA_TEXT, BookingStore.exportCsv(context))
                context.startActivity(Intent.createChooser(send, "Export CSV"))
            }, modifier = Modifier.weight(1f)) { Text("EXPORT CSV") }
            OutlinedButton(onClick = {
                val send = Intent(Intent.ACTION_SEND).setType("application/json").putExtra(Intent.EXTRA_SUBJECT, "RIDZX AB-Notifier backup").putExtra(Intent.EXTRA_TEXT, BookingStore.backupJson(context))
                context.startActivity(Intent.createChooser(send, "Backup data"))
            }, modifier = Modifier.weight(1f)) { Text("BACKUP") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { showRestore = true }, modifier = Modifier.weight(1f)) { Text("RESTORE BACKUP") }
            OutlinedButton(onClick = { BookingStore.clear(context); records = emptyList(); status = "History cleared" }, modifier = Modifier.weight(1f)) { Text("CLEAR HISTORY") }
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filtered) { item ->
                Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                    Column(Modifier.fillMaxWidth().padding(10.dp)) {
                        Text(if (item.test) "TEST RECORD" else "GRAB NOTIFICATION", color = if (item.test) Color(0xFFFFC36B) else Neon, fontSize = 10.sp)
                        Text(if (item.timestamp > 0) SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.getDefault()).format(Date(item.timestamp)) else "Legacy record", color = Muted, fontSize = 10.sp)
                        Text(item.text, color = Color.White, fontSize = 12.sp)
                    }
                }
            }
        }
        Text("RIDZX AB-NOTIFIER • Detection is limited to notification content exposed by Android.", color = Muted, fontSize = 10.sp)
    }
    if (showRestore) {
        AlertDialog(onDismissRequest = { showRestore = false }, title = { Text("Restore backup") },
            text = { Column { Text("Paste the JSON backup text below."); OutlinedTextField(backupText, { backupText = it }, minLines = 4, maxLines = 8) } },
            confirmButton = { TextButton(onClick = {
                try { val count = BookingStore.restoreJson(context, backupText); records = BookingStore.readAll(context); status = "Restored $count records"; showRestore = false; backupText = "" }
                catch (e: Exception) { status = "Restore failed: ${e.message}" }
            }) { Text("RESTORE") } },
            dismissButton = { TextButton(onClick = { showRestore = false }) { Text("CANCEL") } })
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) { Text(label, color = Muted, fontSize = 10.sp); Text(value, color = Neon, fontSize = 22.sp) }
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White, fontSize = 13.sp)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
