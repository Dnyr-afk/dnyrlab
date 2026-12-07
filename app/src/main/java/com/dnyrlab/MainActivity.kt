package com.dnyrlab

import android.app.ActivityManager
import android.content.Context
import android.content.BroadcastReceiver
import android.app.PendingIntent
import android.hardware.usb.UsbDevice
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbManager
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ernest.ascrcpy.adb.DefaultAdbClient
import ernest.ascrcpy.adb.transport.UsbAdbTransport
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale

private val Ink = Color(0xFF090E1A)
private val Panel = Color(0xFF151F32)
private val Mint = Color(0xFF63E0C6)
private val Muted = Color(0xFFB7C2D3)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DnyrLabApp(this) }
    }
}

private data class DeviceReport(
    val manufacturer: String, val model: String, val device: String,
    val android: String, val sdk: String, val securityPatch: String,
    val battery: String, val batteryTemp: String, val batteryVoltage: String,
    val batteryStatus: String, val storageFree: String, val storageTotal: String,
    val ramFree: String, val ramTotal: String, val usb: String, val network: String,
    val isLowStorage: Boolean, val isLowMemory: Boolean
)

private fun gb(bytes: Long): String = String.format(Locale.US, "%.2f GB", bytes / 1073741824.0)

private fun report(context: Context): DeviceReport {
    val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    val level = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val temp = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
    val voltage = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
    val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val statusText = when (status) {
        BatteryManager.BATTERY_STATUS_CHARGING -> "قيد الشحن"
        BatteryManager.BATTERY_STATUS_FULL -> "ممتلئة"
        BatteryManager.BATTERY_STATUS_DISCHARGING -> "تعمل على البطارية"
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "غير قيد الشحن"
        else -> "غير معروف"
    }
    val stat = StatFs(Environment.getDataDirectory().path)
    val free = stat.availableBytes
    val total = stat.totalBytes
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val mi = ActivityManager.MemoryInfo()
    am.getMemoryInfo(mi)
    val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
    val usbCount = usbManager.deviceList.size
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    @Suppress("DEPRECATION")
    val network = cm.activeNetworkInfo
    val networkText = when {
        network == null || !network.isConnected -> "غير متصل بالإنترنت"
        network.type == ConnectivityManager.TYPE_WIFI -> "متصل عبر Wi‑Fi"
        network.type == ConnectivityManager.TYPE_MOBILE -> "متصل عبر بيانات الهاتف"
        else -> "متصل"
    }
    return DeviceReport(
        Build.MANUFACTURER.orEmpty(), Build.MODEL.orEmpty(), Build.DEVICE.orEmpty(),
        Build.VERSION.RELEASE ?: "غير معروف", Build.VERSION.SDK_INT.toString(),
        if (Build.VERSION.SDK_INT >= 23) Build.VERSION.SECURITY_PATCH else "غير متاح",
        if (level >= 0) "$level%" else "غير متاح",
        if (temp >= 0) String.format(Locale.US, "%.1f °C", temp / 10.0) else "غير متاح",
        if (voltage >= 0) "$voltage mV" else "غير متاح", statusText,
        gb(free), gb(total), gb(mi.availMem), gb(mi.totalMem),
        if (usbCount == 0) "لا يوجد جهاز USB مكتشف" else "$usbCount جهاز USB مكتشف",
        networkText, free < 2L * 1024 * 1024 * 1024, mi.lowMemory
    )
}

@Composable
private fun DnyrLabApp(context: Context) {
    var data by remember {
        mutableStateOf(
            runCatching { report(context) }.getOrElse {
                DeviceReport(
                    manufacturer = Build.MANUFACTURER.orEmpty(),
                    model = Build.MODEL.orEmpty(),
                    device = Build.DEVICE.orEmpty(),
                    android = Build.VERSION.RELEASE ?: "غير معروف",
                    sdk = Build.VERSION.SDK_INT.toString(),
                    securityPatch = "غير متاح",
                    battery = "غير متاح",
                    batteryTemp = "غير متاح",
                    batteryVoltage = "غير متاح",
                    batteryStatus = "غير متاح",
                    storageFree = "غير متاح",
                    storageTotal = "غير متاح",
                    ramFree = "غير متاح",
                    ramTotal = "غير متاح",
                    usb = "تعذر الفحص",
                    network = "غير متاح",
                    isLowStorage = false,
                    isLowMemory = false
                )
            }
        )
    }
    var page by remember { mutableStateOf(0) }
    var scanError by remember { mutableStateOf<String?>(null) }
    val refreshReport: () -> Unit = {
        runCatching { report(context) }
            .onSuccess { data = it; scanError = null }
            .onFailure { scanError = it.localizedMessage ?: "تعذر إكمال الفحص؛ جرّب مرة أخرى." }
    }
    MaterialTheme(colorScheme = darkColorScheme(primary = Mint, background = Ink, surface = Panel, onSurface = Color.White)) {
        Scaffold(containerColor = Ink, bottomBar = {
            NavigationBar(containerColor = Panel, contentColor = Mint) {
                NavigationBarItem(selected = page == 0, onClick = { page = 0 }, icon = { Icon(Icons.Default.Dashboard, null) }, label = { Text("الرئيسية") })
                NavigationBarItem(selected = page == 1, onClick = { page = 1 }, icon = { Icon(Icons.Default.MonitorHeart, null) }, label = { Text("التشخيص") })
                NavigationBarItem(selected = page == 2, onClick = { page = 2 }, icon = { Icon(Icons.Default.Build, null) }, label = { Text("الأدوات") })
                NavigationBarItem(selected = page == 3, onClick = { page = 3 }, icon = { Icon(Icons.Default.MenuBook, null) }, label = { Text("الدليل") })
                NavigationBarItem(selected = page == 4, onClick = { page = 4 }, icon = { Icon(Icons.Default.PhoneAndroid, null) }, label = { Text("إنقاذ الشاشة") })
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                DnyrLabBrandHeader(onRefresh = refreshReport)
                scanError?.let { message ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF48252B)), shape = RoundedCornerShape(14.dp)) {
                        Text("تعذر تحديث الفحص: $message", color = Color.White, modifier = Modifier.padding(14.dp))
                    }
                }
                when (page) {
                    0 -> HomePage(data)
                    1 -> DiagnosticsPage(data)
                    2 -> ToolsPage(context, onRefresh = refreshReport, currentReport = data)
                    3 -> GuidePage()
                    else -> BrokenScreenPage(context)
                }
                Text("DnyrLab 1.0 • يعمل محليًا ولا يرسل بياناتك", color = Color.Gray, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}

@Composable
private fun HomePage(d: DeviceReport) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text("جهازك الحالي", color = Mint, fontWeight = FontWeight.Bold)
            Text("${d.manufacturer} ${d.model}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Android ${d.android} • API ${d.sdk}", color = Muted)
            Text("رقعة الأمان: ${d.securityPatch}", color = Muted)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MetricCard("البطارية", d.battery, Icons.Default.BatteryFull, Modifier.weight(1f))
        MetricCard("المساحة الحرة", d.storageFree, Icons.Default.Storage, Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MetricCard("RAM المتاحة", d.ramFree, Icons.Default.Memory, Modifier.weight(1f))
        MetricCard("الاتصال", d.network, Icons.Default.Wifi, Modifier.weight(1f))
    }
    SectionTitle("ملخص سريع")
    StatusCard(if (d.isLowStorage) "المساحة منخفضة" else "المساحة تبدو جيدة", if (d.isLowStorage) "حرر مساحة من إعدادات التخزين بعد مراجعة ملفاتك." else "لا توجد إشارة لانخفاض شديد في مساحة التخزين.", !d.isLowStorage)
    StatusCard(if (d.isLowMemory) "الذاكرة تحت ضغط" else "الذاكرة مستقرة", if (d.isLowMemory) "أغلق التطبيقات الثقيلة التي لا تستخدمها." else "النظام لا يبلغ حاليًا عن حالة ذاكرة منخفضة.", !d.isLowMemory)
}

@Composable
private fun DiagnosticsPage(d: DeviceReport) {
    SectionTitle("تقرير الجهاز")
    InfoRow(Icons.Default.BatteryFull, "مستوى البطارية", d.battery)
    InfoRow(Icons.Default.Thermostat, "حرارة البطارية", d.batteryTemp)
    InfoRow(Icons.Default.Bolt, "جهد البطارية", d.batteryVoltage)
    InfoRow(Icons.Default.Power, "حالة الطاقة", d.batteryStatus)
    InfoRow(Icons.Default.Storage, "التخزين المتاح / الإجمالي", "${d.storageFree} / ${d.storageTotal}")
    InfoRow(Icons.Default.Memory, "RAM المتاحة / الإجمالية", "${d.ramFree} / ${d.ramTotal}")
    InfoRow(Icons.Default.Usb, "USB و OTG", d.usb)
    InfoRow(Icons.Default.Wifi, "الشبكة", d.network)
    InfoRow(Icons.Default.PhoneAndroid, "اسم الجهاز", d.device)
    InfoRow(Icons.Default.Security, "تصحيح الأمان", d.securityPatch)
    Text("ملاحظة: أندرويد لا يتيح للتطبيق العادي قراءة صحة البطارية الفعلية أو عدد دورات الشحن على كل الأجهزة. الحرارة والجهد قراءات لحظية وليست حكمًا على سلامة البطارية.", color = Muted, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun ToolsPage(context: Context, onRefresh: () -> Unit, currentReport: DeviceReport) {
    SectionTitle("أدوات تعمل فعليًا")
    ToolButton(Icons.Default.Refresh, "إعادة فحص الجهاز", "تحديث البطارية والذاكرة والتخزين والاتصال") { onRefresh() }
    ToolButton(Icons.Default.Share, "مشاركة تقرير الجهاز", "إنشاء تقرير نصي وإرساله إلى تطبيق تختاره") { shareDeviceReport(context, currentReport) }
    ToolButton(Icons.Default.Apps, "معلومات DnyrLab", "فتح صفحة التطبيق لإدارة الأذونات والتخزين") { launch(context, Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:" + context.packageName) }
    ToolButton(Icons.Default.BatteryChargingFull, "استهلاك البطارية", "فتح شاشة استهلاك البطارية في أندرويد") { launch(context, "android.settings.BATTERY_USAGE_SETTINGS") }
    ToolButton(Icons.Default.ManageSearch, "إدارة التطبيقات", "عرض التطبيقات المثبتة وإدارة ما تختاره يدويًا") { launch(context, Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS) }
    ToolButton(Icons.Default.Wifi, "فحص الاتصال", "فتح إعدادات الإنترنت والشبكات") { launch(context, Settings.ACTION_WIRELESS_SETTINGS) }
    SectionTitle("اختصارات إعدادات النظام")
    ToolButton(Icons.Default.Settings, "إعدادات الجهاز", "فتح إعدادات أندرويد") { launch(context, Settings.ACTION_SETTINGS) }
    ToolButton(Icons.Default.BatterySaver, "البطارية", "مراجعة استهلاك الطاقة") { launch(context, Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS).action ?: Settings.ACTION_SETTINGS) }
    ToolButton(Icons.Default.Storage, "التخزين", "إدارة الملفات والمساحة") { launch(context, Settings.ACTION_INTERNAL_STORAGE_SETTINGS) }
    ToolButton(Icons.Default.Apps, "التطبيقات", "إدارة التطبيقات والأذونات") { launch(context, Settings.ACTION_APPLICATION_SETTINGS) }
    ToolButton(Icons.Default.Wifi, "إعدادات الشبكة", "Wi‑Fi والاتصالات") { launch(context, Settings.ACTION_WIRELESS_SETTINGS) }
    ToolButton(Icons.Default.Info, "معلومات الهاتف", "عرض معلومات النظام") { launch(context, Settings.ACTION_DEVICE_INFO_SETTINGS) }
    ToolButton(Icons.Default.DeveloperMode, "خيارات المطور", "قد لا تكون متاحة قبل تفعيلها يدويًا") { launch(context, Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS) }
    Text("هذه الاختصارات تفتح صفحات النظام الرسمية. التطبيق لا يغير إعدادات حساسة من تلقاء نفسه.", color = Muted, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun GuidePage() {
    SectionTitle("دليل صيانة آمن")
    GuideCard("الهاتف بطيء", "أعد تشغيل الهاتف، حدّث التطبيقات، اترك مساحة فارغة، وراجع استهلاك البطارية والذاكرة. تجنب تطبيقات تنظيف RAM التي تعد بتحسينات سحرية.")
    GuideCard("البطارية تسخن", "أوقف الألعاب والشحن السريع مؤقتًا، افصل الشاحن إذا ارتفعت الحرارة بشدة، ولا تضع الهاتف في الثلاجة. إذا انتفخت البطارية أو ظهرت رائحة أو تلف، أوقف استخدامه واطلب فنيًا.")
    GuideCard("USB أو OTG لا يعمل", "جرّب كابل بيانات يدعم نقل البيانات، افحص اتجاه التوصيل، واستخدم محول OTG مناسبًا. بعض الهواتف لا تدعم كل الملحقات أو تحتاج طاقة إضافية.")
    GuideCard("الشاشة مكسورة", "إذا كانت الشاشة لا تعرض شيئًا، استخدم فقط طرق الاسترداد الرسمية المدعومة من الشركة أو مركز صيانة موثوق. قد لا يعمل USB debugging إذا لم يكن مفعّلًا ومصرحًا به مسبقًا.")
    GuideCard("قبل التفليش أو إعادة الضبط", "خذ نسخة احتياطية، تحقق من رقم الطراز والمنطقة وإصدار البرنامج، واشحن الهاتف. ملف firmware غير المطابق قد يعطل الجهاز. لا توجد أداة آمنة تضمن تفليش كل الأجهزة.")
    GuideCard("الخصوصية والأمان", "لا تشارك رمز القفل أو كلمة مرور Google مع أي شخص. لا يمكن لهذا التطبيق تجاوز قفل الشاشة أو FRP أو استخراج بيانات محمية.")
}


@Composable
private fun BrokenScreenPage(context: Context) {
    val appContext = context.applicationContext
    val usbManager = appContext.getSystemService(Context.USB_SERVICE) as UsbManager
    val hostSupported = remember { appContext.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_USB_HOST) }
    var scanVersion by remember { mutableIntStateOf(0) }
    val connected = remember(scanVersion) { usbManager.deviceList.values.toList() }
    var adbStatus by remember { mutableStateOf("لم يبدأ اختبار ADB بعد.") }
    var pendingDevice by remember { mutableStateOf<UsbDevice?>(null) }
    val scope = rememberCoroutineScope()
    val permissionAction = "com.dnyrlab.USB_ADB_PERMISSION"

    DisposableEffect(appContext) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action != permissionAction) return
                val device = pendingDevice ?: return
                val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                if (!granted) {
                    adbStatus = "لم تمنح إذن USB. لم يتم الاتصال."
                    return
                }
                scope.launch {
                    adbStatus = "تم منح إذن USB. جارٍ بدء مصافحة ADB..."
                    val client = DefaultAdbClient.factory(appContext).create()
                    try {
                        val result = withContext(Dispatchers.IO) {
                            client.connectUsb(device)
                            client.shell("getprop ro.product.model").text().trim()
                        }
                        adbStatus = if (result.isNotBlank()) "اتصال ADB ناجح. الجهاز يعرّف نفسه باسم: $result" else "تم اتصال ADB، لكن اسم الجهاز لم يصل."
                    } catch (error: Throwable) {
                        adbStatus = "فشل اتصال ADB: ${error.message ?: "خطأ غير معروف"}. قد يحتاج الهاتف إلى تفعيل USB debugging والموافقة على RSA من شاشته."
                    } finally {
                        client.close()
                        pendingDevice = null
                    }
                }
            }
        }
        val filter = IntentFilter(permissionAction)
        if (Build.VERSION.SDK_INT >= 33) appContext.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        else @Suppress("DEPRECATION") appContext.registerReceiver(receiver, filter)
        onDispose { runCatching { appContext.unregisterReceiver(receiver) } }
    }

    val adbDevices = remember(scanVersion, connected) { UsbAdbTransport.discover(usbManager) }
    val hostText = if (hostSupported) "هذا الهاتف يعلن دعم USB Host (OTG)." else "النظام لا يعلن دعم USB Host على هذا الهاتف."
    SectionTitle("إنقاذ الهاتف ذو الشاشة المكسورة")
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("تشخيص USB وADB", color = Mint, fontWeight = FontWeight.Bold)
            Text(hostText, color = Color.White)
            Text(if (connected.isEmpty()) "لا توجد أجهزة USB ظاهرة حاليًا." else "رصد أندرويد ${connected.size} جهاز USB.", color = if (connected.isEmpty()) Color(0xFFFFC36B) else Mint)
            Text("واجهات ADB المكتشفة: ${adbDevices.size}", color = Muted)
            Button(onClick = { scanVersion++ }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("إعادة فحص USB")
            }
            Button(
                onClick = {
                    val device = adbDevices.firstOrNull()
                    if (device == null) {
                        adbStatus = "لم يتم العثور على واجهة ADB عبر USB. تأكد من كابل بيانات، وأن USB debugging مفعّل على الهاتف الآخر."
                    } else if (usbManager.hasPermission(device)) {
                        pendingDevice = device
                        scope.launch {
                            val client = DefaultAdbClient.factory(appContext).create()
                            try {
                                adbStatus = "جارٍ الاتصال عبر ADB..."
                                val result = withContext(Dispatchers.IO) {
                                    client.connectUsb(device)
                                    client.shell("getprop ro.product.model").text().trim()
                                }
                                adbStatus = "اتصال ADB ناجح. الجهاز: ${result.ifBlank { "تم الاتصال دون اسم" }}"
                            } catch (error: Throwable) {
                                adbStatus = "فشل اتصال ADB: ${error.message ?: "خطأ غير معروف"}"
                            } finally { client.close(); pendingDevice = null }
                        }
                    } else {
                        pendingDevice = device
                        val permissionIntent = PendingIntent.getBroadcast(
                            appContext, 701, Intent(permissionAction).setPackage(appContext.packageName),
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                        )
                        adbStatus = "في انتظار موافقتك على إذن USB..."
                        usbManager.requestPermission(device, permissionIntent)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = hostSupported && pendingDevice == null
            ) {
                Icon(Icons.Default.PhoneAndroid, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("اختبار اتصال ADB الحقيقي")
            }
            Text(adbStatus, color = Mint, style = MaterialTheme.typography.bodyMedium)
            Text("الاختبار يطلب إذن USB ثم يحاول مصافحة ADB وقراءة طراز الهاتف. لن يتجاوز قفل الشاشة أو موافقة RSA.", color = Muted, style = MaterialTheme.typography.bodySmall)
        }
    }
    SectionTitle("الأجهزة المتصلة")
    if (connected.isEmpty()) {
        GuideCard("لا يوجد جهاز USB مكتشف", "كابل Type-C إلى Type-C لا يضمن أن A17 يعمل كمضيف. جرّب محول OTG مع ماوس أو ذاكرة USB أولًا.")
    } else {
        connected.forEach { device ->
            InfoRow(Icons.Default.Usb, device.deviceName, "Vendor ID: ${device.vendorId} • Product ID: ${device.productId} • Interfaces: ${device.interfaceCount}")
        }
    }
    SectionTitle("مهم بخصوص Oppo Reno2F")
    GuideCard("متى ينجح الاتصال؟", "يجب أن يدعم A17 وضع USB Host، وأن يظهر Oppo كواجهة ADB، وأن يكون USB debugging مفعّلًا. قد تظهر رسالة قبول RSA على شاشة Oppo؛ إذا كانت الشاشة سوداء ولا يمكن قبولها، قد يتعذر إكمال الاتصال.")
    GuideCard("ما الذي يفعله هذا التحديث؟", "ينفّذ اتصال ADB فعليًا ويقرأ طراز الجهاز عند نجاح المصادقة. لا يعرض بث الشاشة أو تحكم Scrcpy كاملًا حتى الآن، ولن يدّعي نجاح التحكم لمجرد اكتشاف USB.")
    GuideCard("حماية البيانات", "لا تعمل فورمات أو تفليش أو فتح bootloader. إذا كانت البيانات مهمة والشاشة سوداء تمامًا، إصلاح الشاشة مؤقتًا لدى فني موثوق مع طلب الحفاظ على البيانات هو المسار الأكثر أمانًا.")
}

@Composable
private fun MetricCard(title: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(icon, null, tint = Mint)
            Text(title, color = Muted, style = MaterialTheme.typography.bodySmall)
            Text(value, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun InfoRow(icon: ImageVector, title: String, value: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Mint, modifier = Modifier.size(25.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(value, color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun StatusCard(title: String, body: String, good: Boolean) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.Top) {
            Icon(if (good) Icons.Default.CheckCircle else Icons.Default.Warning, null, tint = if (good) Mint else Color(0xFFFFC36B))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(title, fontWeight = FontWeight.Bold)
                Text(body, color = Muted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ToolButton(icon: ImageVector, title: String, subtitle: String, action: () -> Unit) {
    Card(onClick = action, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Mint, modifier = Modifier.size(27.dp))
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold)
                Text(subtitle, color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            Icon(Icons.Default.ChevronRight, null, tint = Muted)
        }
    }
}

@Composable
private fun GuideCard(title: String, body: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, color = Mint, fontWeight = FontWeight.Bold)
            Text(body, color = Muted, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
}

private fun shareDeviceReport(context: Context, d: DeviceReport) {
    val reportText = """
        DnyrLab - تقرير الجهاز
        الجهاز: ${d.manufacturer} ${d.model}
        Android: ${d.android} (API ${d.sdk})
        رقعة الأمان: ${d.securityPatch}
        البطارية: ${d.battery} - ${d.batteryStatus}
        حرارة البطارية: ${d.batteryTemp}
        جهد البطارية: ${d.batteryVoltage}
        التخزين: ${d.storageFree} متاح من ${d.storageTotal}
        RAM: ${d.ramFree} متاح من ${d.ramTotal}
        USB: ${d.usb}
        الشبكة: ${d.network}
    """.trimIndent()
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "DnyrLab device report")
        putExtra(Intent.EXTRA_TEXT, reportText)
    }
    context.startActivity(Intent.createChooser(intent, "مشاركة تقرير الجهاز").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

private fun launch(context: Context, action: String, data: String? = null) {
    try {
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (data != null) intent.data = android.net.Uri.parse(data)
        context.startActivity(intent)
    } catch (_: Exception) {
        try {
            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            // This settings screen is not available on some Android builds.
        }
    }
}
