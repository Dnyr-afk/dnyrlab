package com.dnyrlab

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbManager
import android.net.ConnectivityManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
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
    val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
    val connected = usbManager.deviceList.values.toList()
    SectionTitle("إنقاذ الهاتف ذو الشاشة المكسورة")
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("ابدأ بالأكثر أمانًا", color = Mint, fontWeight = FontWeight.Bold)
            Text("هذه الأداة ترشدك وتفحص ملحقات USB المتصلة بهذا الهاتف. لا تستطيع وحدها فتح قفل الهاتف الآخر أو التحكم فيه عن بُعد.", color = Color.White)
            Text("أولًا: لا تعمل إعادة ضبط مصنع، ولا تفليش، ولا تمسح بيانات الهاتف قبل محاولة النسخ الاحتياطي.", color = Color(0xFFFFC36B))
        }
    }
    SectionTitle("1. هل الهاتف المكسور يعمل؟")
    GuideCard("الشاشة سوداء والهاتف يهتز أو يرن", "اشحنه 20–30 دقيقة، واتصل به من هاتف آخر. إذا كان يعمل، جرّب ماوس USB عبر محول OTG مناسب للهاتف المكسور نفسه. قد تحتاج شاشة خارجية فقط إذا كان طراز الهاتف يدعم إخراج الفيديو عبر USB-C؛ كثير من الهواتف لا تدعم ذلك.")
    GuideCard("الصورة ظاهرة لكن اللمس لا يعمل", "وصّل ماوس USB بمحول OTG بالهاتف المكسور، وليس بهذا الهاتف. استخدم المؤشر لإدخال رمز القفل بنفسك ثم انسخ ملفاتك إلى سحابة أو كمبيوتر موثوق.")
    GuideCard("اللمس يعمل لكن الشاشة لا تعرض صورة", "لا تدخل رمز القفل عشوائيًا. قد تنجح شاشة خارجية أو إصلاح مؤقت للشاشة حسب طراز الهاتف ودعمه. USB debugging لا يمكن تفعيله من التطبيق إذا لم يكن مفعّلًا ومصرحًا به من قبل.")
    SectionTitle("2. فحص USB على هذا الهاتف")
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(if (connected.isEmpty()) "لم يتم اكتشاف ملحق USB حاليًا" else "تم اكتشاف " + connected.size + " جهاز USB", color = Mint, fontWeight = FontWeight.Bold)
            if (connected.isEmpty()) {
                Text("وصّل ماوس أو كيبورد أو ملحق USB عبر محول OTG بهذا الهاتف ثم أعد فتح الصفحة. كابل USB-C إلى USB-C وحده لا يضمن أن أحد الهاتفين سيعمل كمضيف USB.", color = Muted)
            } else {
                connected.forEach { device ->
                    Text("USB " + device.deviceName + " • Vendor " + device.vendorId + " • Product " + device.productId, color = Muted)
                }
            }
        }
    }
    SectionTitle("3. أدوات الاسترداد المسموح بها")
    ToolButton(Icons.Default.DeveloperMode, "خيارات المطور", "تحقق من إعدادات USB debugging إذا كان الهاتف قابلًا للاستخدام") { launch(context, Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS) }
    ToolButton(Icons.Default.Accessibility, "إعدادات إمكانية الوصول", "مفيدة فقط إذا أمكن رؤية الشاشة والتفاعل معها") { launch(context, Settings.ACTION_ACCESSIBILITY_SETTINGS) }
    ToolButton(Icons.Default.Settings, "إعدادات النظام", "راجع خيارات الاتصال والعرض المدعومة في الهاتف") { launch(context, Settings.ACTION_SETTINGS) }
    GuideCard("مهم بخصوص ADB", "يمكن استخدام ADB فقط إذا كان تصحيح USB مفعّلًا مسبقًا وتم قبول مفتاح الكمبيوتر على الهاتف. هذا التطبيق لا يتجاوز القفل ولا ينشئ موافقة ADB نيابةً عنك.")
    GuideCard("مهم بخصوص التوصيل بين هاتفين", "غالبًا ستحتاج محول OTG مناسبًا موصولًا بالهاتف المكسور لتوصيل الماوس. توصيل الهاتفين بكابل Type-C إلى Type-C قد لا يتيح التحكم، وقد يشحن أحدهما الآخر فقط. لا توصل شاحنًا ومحولًا غير معروفين معًا.")
    GuideCard("لو البيانات مهمة جدًا", "إذا الهاتف لا يعرض صورة ولا يستجيب للمس ولا يوجد ADB مفعّل مسبقًا، فالخيار الآمن هو إصلاح الشاشة مؤقتًا لدى فني موثوق مع طلب عدم عمل فورمات أو تغيير اللوحة الأم.")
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
