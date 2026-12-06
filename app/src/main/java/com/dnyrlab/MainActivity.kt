package com.dnyrlab

import android.app.ActivityManager
import android.content.Context
import android.hardware.usb.UsbManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.StatFs
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DnyrLabScreen(this) }
    }
}

private data class DeviceSnapshot(
    val model: String,
    val android: String,
    val battery: String,
    val storage: String,
    val memory: String,
    val usb: String
)

private fun readSnapshot(context: Context): DeviceSnapshot {
    val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    val battery = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    val stat = StatFs(android.os.Environment.getDataDirectory().path)
    val totalStorage = stat.totalBytes / (1024.0 * 1024 * 1024)
    val freeStorage = stat.availableBytes / (1024.0 * 1024 * 1024)
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val memoryInfo = ActivityManager.MemoryInfo()
    activityManager.getMemoryInfo(memoryInfo)
    val totalRam = memoryInfo.totalMem / (1024.0 * 1024 * 1024)
    val freeRam = memoryInfo.availMem / (1024.0 * 1024 * 1024)
    val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
    val usbCount = usbManager.deviceList.size

    return DeviceSnapshot(
        model = "${Build.MANUFACTURER} ${Build.MODEL}",
        android = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
        battery = if (battery >= 0) "$battery%" else "غير متاح",
        storage = String.format(Locale.US, "%.1f / %.1f GB متاح", freeStorage, totalStorage),
        memory = String.format(Locale.US, "%.1f / %.1f GB متاح", freeRam, totalRam),
        usb = if (usbCount == 0) "لا توجد أجهزة USB متصلة" else "$usbCount جهاز USB متصل"
    )
}

@Composable
private fun DnyrLabScreen(context: Context) {
    var snapshot by remember { mutableStateOf(readSnapshot(context)) }
    val bg = Color(0xFF0B1020)
    val panel = Color(0xFF151E32)
    val accent = Color(0xFF61D6C5)

    MaterialTheme(colorScheme = darkColorScheme(
        primary = accent,
        background = bg,
        surface = panel,
        onBackground = Color.White,
        onSurface = Color.White
    )) {
        Column(
            modifier = Modifier.fillMaxSize().background(bg).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("DnyrLab", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black, color = accent)
                Text("مركز أدوات وتشخيص الهاتف", color = Color.LightGray)
            }
            Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("جهازك الحالي", style = MaterialTheme.typography.titleMedium, color = accent)
                    Text(snapshot.model, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(snapshot.android, color = Color.LightGray)
                }
            }
            Text("حالة الجهاز", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            InfoCard(Icons.Default.BatteryFull, "البطارية", snapshot.battery, panel)
            InfoCard(Icons.Default.Storage, "التخزين الداخلي", snapshot.storage, panel)
            InfoCard(Icons.Default.Memory, "الذاكرة العشوائية", snapshot.memory, panel)
            InfoCard(Icons.Default.Usb, "USB / OTG", snapshot.usb, panel)
            Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Build, contentDescription = null, tint = accent)
                        Spacer(Modifier.width(10.dp))
                        Text("مركز الصيانة", fontWeight = FontWeight.Bold)
                    }
                    Text("تشخيص أساسي يعمل دون إنترنت. أدوات ADB والتفليش المتقدمة تحتاج صلاحيات واتصالًا مدعومًا، ولا يمكن لتطبيق عادي تجاوز حماية الجهاز.", color = Color.LightGray)
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = accent)
                        Spacer(Modifier.width(10.dp))
                        Text("مكتبة المساعدة", fontWeight = FontWeight.Bold)
                    }
                    Text("• فحص التخزين والذاكرة\n• معرفة إصدار أندرويد\n• اكتشاف أجهزة USB المتصلة\n• إرشادات آمنة لاستكشاف الأعطال", color = Color.LightGray)
                }
            }
            OutlinedButton(onClick = { snapshot = readSnapshot(context) }, modifier = Modifier.fillMaxWidth()) {
                Text("تحديث بيانات الجهاز")
            }
            Text("DnyrLab • الإصدار 0.1.0", color = Color.Gray, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

@Composable
private fun InfoCard(icon: ImageVector, title: String, value: String, panel: Color) {
    Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(18.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Color(0xFF61D6C5), modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, fontWeight = FontWeight.Bold)
                Text(value, color = Color.LightGray, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
