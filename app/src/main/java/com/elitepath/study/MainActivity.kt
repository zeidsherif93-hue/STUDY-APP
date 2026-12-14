package com.elitepath.study

import android.net.Uri
import android.graphics.Bitmap
import android.content.Intent
import android.content.ContentValues
import android.content.ComponentName
import android.content.pm.PackageManager
import android.view.accessibility.AccessibilityManager
import android.provider.Settings
import android.provider.MediaStore
import android.os.Bundle
import android.media.AudioManager
import android.media.ToneGenerator
import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.AlarmManager
import android.content.Context
import android.media.RingtoneManager
import android.os.Build
import java.time.LocalDate
import java.net.URL
import org.json.JSONObject
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.core.content.FileProvider
import android.content.ClipData
import java.io.File
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.google.firebase.messaging.FirebaseMessaging

private val Ink = Color(0xFF100E18)
private val Panel = Color(0xFF211B2A)
private val Cyan = Color(0xFF75AFFF)
private val Gold = Color(0xFFFFC76A)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseMessaging.getInstance().subscribeToTopic("study_space_updates")
        setContent { StudyApp() }
    }
}

@Composable
private fun StudyApp() {
    val context = LocalContext.current
    // Query installed launcher apps off the main thread once at app scope.
    // FocusScreen is recreated during tab navigation; reuse this result when returning to Focus.
    val installedApps by produceState(initialValue = emptyList<Pair<String, String>>(), context) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.packageManager.queryIntentActivities(
                    Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
                    PackageManager.MATCH_ALL
                ).map { it.activityInfo.packageName to it.loadLabel(context.packageManager).toString() }
                    .filter { it.first != context.packageName }
                    .distinctBy { it.first }
                    .sortedBy { it.second.lowercase() }
            }.getOrDefault(emptyList())
        }
    }
    val prefs = remember { context.getSharedPreferences("study_settings", 0) }
    val academicPrefs = remember { context.getSharedPreferences("study_academic", 0) }
    val savedSystem = academicPrefs.getString("system", "التعليم العام") ?: "التعليم العام"
    val initialSystem = savedSystem.takeIf { it in CurriculumCatalog.systems } ?: "التعليم العام"
    val savedTrack = academicPrefs.getString("track", "") ?: ""
    val initialTrack = savedTrack.takeIf { it in CurriculumCatalog.tracks(initialSystem, "الثالث الثانوي") }
        ?: CurriculumCatalog.tracks(initialSystem, "الثالث الثانوي").first()
    var selectedGrade by remember { mutableStateOf("الثالث الثانوي") }
    var selectedSystem by remember { mutableStateOf(initialSystem) }
    var selectedTrack by remember { mutableStateOf(initialTrack) }
    fun saveAcademic(grade: String, system: String, track: String) {
        selectedGrade = grade
        selectedSystem = system
        selectedTrack = track
        academicPrefs.edit().putString("grade", grade).putString("system", system).putString("track", track).apply()
    }
    var page by remember { mutableIntStateOf(0) }
    var updateStatus by remember { mutableStateOf("لم يتم فحص التحديثات بعد") }
    var updateUrl by remember { mutableStateOf<String?>(null) }
    var updateBusy by remember { mutableStateOf(false) }
    val updateScope = rememberCoroutineScope()
    fun checkUpdates() {
        if (updateBusy) return
        updateBusy = true
        updateStatus = "جارٍ التحقق من وجود تحديث..."
        updateScope.launch {
            val result = withContext(Dispatchers.IO) { fetchLatestStudyUpdate() }
            updateBusy = false
            if (result == null) {
                updateStatus = "تعذر التحقق الآن. جرّب مرة أخرى عند توفر الإنترنت."
                updateUrl = null
            } else if (result.versionCode > BuildConfig.VERSION_CODE) {
                updateStatus = "يتوفر تحديث ${result.versionName}"
                updateUrl = result.apkUrl
                val lastNotified = prefs.getInt("last_update_notified_version", 0)
                val notificationsAllowed = Build.VERSION.SDK_INT < 33 ||
                    context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                if (notificationsAllowed && result.versionCode > lastNotified) {
                    postStudyUpdateNotification(context, result.versionName, result.apkUrl)
                    prefs.edit().putInt("last_update_notified_version", result.versionCode).apply()
                }
            } else {
                updateStatus = "أنت تستخدم أحدث إصدار متاح."
                updateUrl = null
            }
        }
    }
    LaunchedEffect(Unit) {
        delay(1800)
        checkUpdates()
    }
    var showWelcome by remember { mutableStateOf(!prefs.getBoolean("welcome_seen", false)) }
    var dark by remember { mutableStateOf(prefs.getBoolean("dark_mode", true)) }
    var sound by remember { mutableStateOf(prefs.getBoolean("sound_enabled", true)) }
    var alerts by remember { mutableStateOf(prefs.getBoolean("alerts_enabled", true)) }
    var ringtoneUri by remember { mutableStateOf(prefs.getString("alert_ringtone_uri", null)) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        alerts = granted
        if (!granted) Toast.makeText(context, "لم يتم تفعيل التنبيهات لأن صلاحية الإشعارات لم تُمنح.", Toast.LENGTH_LONG).show()
    }
    val ringtonePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            ringtoneUri = uri.toString()
            prefs.edit().putString("alert_ringtone_uri", ringtoneUri).apply()
        }
    }
    val clickTone = remember { ToneGenerator(AudioManager.STREAM_SYSTEM, 90) }
    DisposableEffect(Unit) { onDispose { clickTone.release() } }
    fun playClick() { if (sound) clickTone.startTone(ToneGenerator.TONE_PROP_BEEP, 70) }
    var showSectionIntro by remember { mutableStateOf(false) }
    LaunchedEffect(page, showWelcome) {
        if (!showWelcome && page != 1 && !prefs.getBoolean("section_seen_" + page, false)) showSectionIntro = true
    }
    LaunchedEffect(dark, sound, alerts) {
        prefs.edit().putBoolean("dark_mode", dark).putBoolean("sound_enabled", sound).putBoolean("alerts_enabled", alerts).apply()
    }
    val bg = if (dark) Ink else Color(0xFFF2F5F8)
    val panel = if (dark) Panel else Color.White
    val fg = if (dark) Color.White else Color(0xFF172033)
    MaterialTheme(colorScheme = if (dark) darkColorScheme(primary = Cyan, secondary = Gold, background = bg, surface = panel) else lightColorScheme(primary = Color(0xFF7C315D), secondary = Color(0xFF4D82C3), background = bg, surface = panel)) {
        Scaffold(containerColor = bg, bottomBar = {
            NavigationBar(containerColor = panel, tonalElevation = 8.dp, windowInsets = NavigationBarDefaults.windowInsets) {
                NavigationBarItem(page == 0, { playClick(); page = 0 }, icon = { Icon(Icons.Default.CenterFocusStrong, null) }, label = { Text("التركيز", fontWeight = if (page == 0) FontWeight.Bold else FontWeight.Medium) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Gold, selectedTextColor = Gold, indicatorColor = Cyan.copy(alpha = 0.16f), unselectedIconColor = fg.copy(alpha = 0.65f), unselectedTextColor = fg.copy(alpha = 0.65f)))
                NavigationBarItem(page == 1, { playClick(); page = 1 }, icon = { Icon(Icons.Default.Settings, null) }, label = { Text("الإعدادات", fontWeight = if (page == 1) FontWeight.Bold else FontWeight.Medium) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Gold, selectedTextColor = Gold, indicatorColor = Cyan.copy(alpha = 0.16f), unselectedIconColor = fg.copy(alpha = 0.65f), unselectedTextColor = fg.copy(alpha = 0.65f)))
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(bg, if (dark) Color(0xFF172B3B) else Color(0xFFE6F0F4)))).padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF102A43)),
                    shape = RoundedCornerShape(30.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 9.dp),
                    modifier = Modifier.fillMaxWidth().animateContentSize(animationSpec = tween(420))
                ) {
                    Column(
                        Modifier.fillMaxWidth()
                            .background(Brush.linearGradient(listOf(Color(0xFF241324), Color(0xFF56314D), Color(0xFF172B43))))
                            .padding(horizontal = 20.dp, vertical = 21.dp),
                        verticalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("STUDY SPACE  •  2026/2027", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
                                Text(listOf("التركيز", "الإعدادات")[page], color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.ExtraBold)
                                Text(
                                    listOf("نظّم وقتك وابدأ جلسة إنجاز جديدة", "خصص تجربتك الدراسية كما تحب")[page],
                                    color = Color.White.copy(alpha = 0.84f), fontSize = 12.sp
                                )
                            }
                            Box(
                                Modifier.size(66.dp).background(
                                    Brush.linearGradient(listOf(Gold.copy(alpha = 0.28f), Cyan.copy(alpha = 0.24f))),
                                    RoundedCornerShape(22.dp)
                                ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.CenterFocusStrong, contentDescription = null, tint = Gold, modifier = Modifier.size(35.dp))
                            }
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.18f))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("مساحتك الذكية لإنجاز أفضل", color = Color.White.copy(alpha = 0.9f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Surface(color = Color.White.copy(alpha = 0.14f), shape = RoundedCornerShape(30.dp)) {
                                Text("FOCUS  •  RESET  •  ACHIEVE", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                            }
                        }
                    }
                }
                AnimatedContent(
                    targetState = page,
                    transitionSpec = { fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(160)) },
                    label = "studySpacePageTransition"
                ) { targetPage ->
                    when (targetPage) {
                        0 -> FocusScreen(panel, fg, alerts, ringtoneUri, installedApps, ::playClick)
                        else -> SettingsScreen(panel, fg, updateStatus, updateBusy, updateUrl, ::checkUpdates, dark, { playClick(); dark = it }, sound, { playClick(); sound = it }, alerts, { enabled ->
                            playClick()
                            if (enabled && Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else alerts = enabled
                        }, ringtoneUri, { playClick(); ringtonePicker.launch(arrayOf("audio/*")) }, selectedGrade, selectedSystem, selectedTrack, ::saveAcademic)
                    }
                }
                if (showSectionIntro) {
                    val introTitle = listOf("ابدأ جلسة تركيز", "خصص التطبيق")[page]
                    val introText = listOf(
                        "حدد التطبيقات المسموح بها واضبط مدة الدراسة والراحة. تفعيل خدمة إمكانية الوصول اختياري ويخضع لقيود Android.",
                        "غيّر المظهر والصوت والتنبيهات. يتم حفظ اختيارات المظهر والصوت والتنبيهات على هذا الجهاز."
                    )[page]
                    AlertDialog(
                        onDismissRequest = { showSectionIntro = false; prefs.edit().putBoolean("section_seen_" + page, true).apply() },
                        title = { Text(introTitle, color = fg) },
                        text = { Text(introText, color = fg) },
                        confirmButton = {
                            Button(onClick = { showSectionIntro = false; prefs.edit().putBoolean("section_seen_" + page, true).apply() }) { Text("فهمت") }
                        }
                    )
                }
            }
        }
        if (showWelcome) {
            AlertDialog(
                onDismissRequest = { },
                containerColor = Panel,
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text("STUDY SPACE", color = Gold, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                        Text("مساحتك الذكية للمذاكرة", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                },
                text = {
                    Text(
                        "نظّم وقتك، قلّل المشتتات، وتابع جلسات تركيزك داخل مساحة دراسية هادئة.",
                        color = Color.White
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        prefs.edit().putBoolean("welcome_seen", true).apply()
                        showWelcome = false
                    }, modifier = Modifier.fillMaxWidth()) { Text("ابدأ المذاكرة") }
                }
            )
        }
    }
}

@Composable
private fun FocusScreen(panel: Color, fg: Color, alerts: Boolean, ringtoneUri: String?, installedApps: List<Pair<String, String>>, click: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("study_focus", 0) }
    var allowedApps by remember { mutableStateOf(prefs.getStringSet("allowed_apps", emptySet())?.toSet() ?: emptySet()) }
    var showApps by remember { mutableStateOf(false) }
    var showProtectionHelp by remember { mutableStateOf(false) }
    var guardEnabled by remember { mutableStateOf(false) }
    var muteNotifications by remember { mutableStateOf(prefs.getBoolean("mute_notifications", false)) }
    var notificationPolicyAccess by remember {
        mutableStateOf((context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).isNotificationPolicyAccessGranted)
    }
    fun refreshProtectionState() {
        val manager = context.getSystemService(android.content.Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val managerEnabled = manager.getEnabledAccessibilityServiceList(android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { info ->
                val service = info.resolveInfo?.serviceInfo
                service?.packageName == context.packageName && service?.name == FocusGuardService::class.java.name
            }
        val secureEnabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
            .split(':')
            .any { entry ->
                val component = ComponentName.unflattenFromString(entry)
                component?.packageName == context.packageName && component.className == FocusGuardService::class.java.name
            }
        guardEnabled = managerEnabled || secureEnabled
    }
    DisposableEffect(context) {
        val activity = context as? ComponentActivity
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshProtectionState()
                notificationPolicyAccess = (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).isNotificationPolicyAccessGranted
            }
        }
        activity?.lifecycle?.addObserver(observer)
        refreshProtectionState()
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }
    var study by remember { mutableIntStateOf(prefs.getInt("study_minutes", 25)) }
    var rest by remember { mutableIntStateOf(prefs.getInt("rest_minutes", 5)) }
    var rounds by remember { mutableIntStateOf(prefs.getInt("round_count", 4)) }
    var continuous by remember { mutableStateOf(prefs.getBoolean("continuous_mode", false)) }
    val restoredActive = remember { prefs.getBoolean("focus_active", false) }
    val restoredDeadline = remember { prefs.getLong("focus_deadline_ms", 0L) }
    var deadline by remember { mutableLongStateOf(restoredDeadline) }
    var seconds by remember {
        mutableIntStateOf(
            if (restoredActive && restoredDeadline > 0L)
                FocusSessionClock.remainingSeconds(restoredDeadline, System.currentTimeMillis())
            else prefs.getInt("focus_remaining_seconds", study * 60)
        )
    }
    var active by remember { mutableStateOf(restoredActive && restoredDeadline > 0L) }
    LaunchedEffect(muteNotifications) {
        prefs.edit().putBoolean("mute_notifications", muteNotifications).apply()
    }
    LaunchedEffect(active, muteNotifications, notificationPolicyAccess) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val ownsFilter = prefs.getBoolean("dnd_owned_by_study_space", false)
        if (active && muteNotifications && notificationPolicyAccess) {
            if (!ownsFilter) {
                prefs.edit()
                    .putInt("dnd_previous_filter", manager.currentInterruptionFilter)
                    .putBoolean("dnd_owned_by_study_space", true)
                    .apply()
            }
            runCatching { manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY) }
        } else if (ownsFilter && notificationPolicyAccess) {
            val previous = prefs.getInt("dnd_previous_filter", NotificationManager.INTERRUPTION_FILTER_ALL)
            runCatching { manager.setInterruptionFilter(previous) }
            prefs.edit().putBoolean("dnd_owned_by_study_space", false).apply()
        }
    }
    var onRest by remember { mutableStateOf(prefs.getBoolean("focus_on_rest", false)) }
    var done by remember { mutableIntStateOf(prefs.getInt("focus_completed_rounds", 0)) }
    val todayKey = LocalDate.now().toString()
    var todayMinutes by remember { mutableIntStateOf(if (prefs.getString("stats_day", "") == todayKey) prefs.getInt("stats_minutes", 0) else 0) }
    var config by remember { mutableStateOf(false) }
    var periodFinished by remember { mutableStateOf(prefs.getBoolean("focus_period_finished", false)) }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(active, deadline, onRest, alerts, ringtoneUri) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val alarmIntent = PendingIntent.getBroadcast(context, 4102, Intent(context, FocusAlarmReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        if (active && alerts && deadline > System.currentTimeMillis()) {
            val alarmAction = PendingIntent.getBroadcast(context, 4102, Intent(context, FocusAlarmReceiver::class.java).putExtra("is_rest", onRest).putExtra("ringtone_uri", ringtoneUri), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, deadline, alarmAction)
        } else {
            alarmManager.cancel(alarmIntent)
        }
        if (active) {
            while (true) {
                val remaining = FocusSessionClock.remainingSeconds(deadline, System.currentTimeMillis())
                seconds = remaining
                if (remaining == 0) break
                delay(250)
            }
        }
    }
    LaunchedEffect(active, seconds, onRest, done, periodFinished) {
        prefs.edit()
            .putBoolean("focus_active", active)
            .putLong("focus_deadline_ms", deadline)
            .putInt("focus_remaining_seconds", seconds)
            .putBoolean("focus_on_rest", onRest)
            .putInt("focus_completed_rounds", done)
            .putBoolean("focus_period_finished", periodFinished)
            .apply()
    }
    LaunchedEffect(study, rest, rounds, continuous) {
        prefs.edit().putInt("study_minutes", study).putInt("rest_minutes", rest)
            .putInt("round_count", rounds).putBoolean("continuous_mode", continuous).apply()
    }
    LaunchedEffect(active, seconds, alerts) {
        if (active && seconds == 0) {
            active = false
            if (!onRest) {
                done++
                todayMinutes += study
                prefs.edit().putString("stats_day", todayKey).putInt("stats_minutes", todayMinutes).apply()
            }
            // Also post immediately when the foreground timer reaches zero.
            if (alerts) {
                context.sendBroadcast(
                    Intent(context, FocusAlarmReceiver::class.java)
                        .putExtra("is_rest", onRest)
                        .putExtra("ringtone_uri", ringtoneUri)
                )
            }
            periodFinished = true
            prefs.edit().putBoolean("focus_period_finished", true).putBoolean("focus_active", false).apply()
        }
    }
    Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(22.dp), elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("التطبيقات المسموح بها", color = fg, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(if (guardEnabled) "حماية التطبيقات مفعّلة" else "حماية التطبيقات غير مفعّلة — فعّل خدمة إمكانية الوصول", color = if (guardEnabled) Cyan else Gold, fontWeight = FontWeight.SemiBold)
            OutlinedButton(onClick = { click(); refreshProtectionState(); showProtectionHelp = true }, modifier = Modifier.fillMaxWidth()) { Text(if (guardEnabled) "إدارة خدمة الحماية" else "تفعيل الحماية") }
            Card(
                colors = CardDefaults.cardColors(containerColor = if (guardEnabled) panel else Gold.copy(alpha = 0.10f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("لو خيار تفعيل الحماية مش بيشتغل", color = fg, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(
                        "جرّب تسمح بالإعدادات المقيّدة يدويًا: افتح إعدادات الهاتف ← التطبيقات أو إدارة التطبيقات ← STUDY SPACE ← اضغط على ⋮ أعلى الشاشة ← السماح بالإعدادات المقيّدة. بعد كده ارجع إلى إمكانية الوصول وفعّل خدمة STUDY SPACE.",
                        color = fg,
                        fontSize = 12.sp
                    )
                    Text(
                        "قد تختلف أسماء القوائم حسب نوع الهاتف وإصدار Android. لو الخيار مش ظاهر، افتح «معلومات التطبيق» من الزر أعلاه ثم راجع قائمة ⋮.",
                        color = fg.copy(alpha = 0.76f),
                        fontSize = 11.sp
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("تقليل الإشعارات أثناء التركيز", color = fg, fontWeight = FontWeight.SemiBold)
                    Text("يستخدم وضع عدم الإزعاج بعد إذنك، ويعيد الوضع السابق عند انتهاء الجلسة.", color = fg.copy(alpha = 0.72f), fontSize = 11.sp)
                }
                Switch(checked = muteNotifications, onCheckedChange = { click(); muteNotifications = it })
            }
            if (muteNotifications && !notificationPolicyAccess) {
                OutlinedButton(
                    onClick = {
                        click()
                        runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }
                            .onFailure { Toast.makeText(context, "تعذر فتح إعدادات عدم الإزعاج", Toast.LENGTH_SHORT).show() }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("السماح لـ STUDY SPACE بإدارة عدم الإزعاج") }
            }
            Text("اختار التطبيقات اللي تقدر تستخدمها أثناء الجلسة، مثل YouTube أو المتصفح.", color = fg)
            OutlinedButton(onClick = { click(); showApps = true }, modifier = Modifier.fillMaxWidth()) { Text("اختيار التطبيقات (" + allowedApps.size + ")") }
            if (allowedApps.isNotEmpty()) installedApps.filter { it.first in allowedApps }.forEach { app -> Text("✓ " + app.second, color = Cyan) }
            Text(if (onRest) "وقت الراحة" else "جلسة التركيز", color = fg, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            val periodDuration = (if (onRest) rest else study) * 60
            val timerProgress = if (periodDuration > 0) 1f - seconds.toFloat() / periodDuration.toFloat() else 0f
            val animatedTimerProgress by animateFloatAsState(
                targetValue = timerProgress.coerceIn(0f, 1f),
                animationSpec = tween(durationMillis = 320),
                label = "focusTimerProgress"
            )
            Box(Modifier.size(176.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = animatedTimerProgress,
                    modifier = Modifier.fillMaxSize(),
                    strokeWidth = 10.dp,
                    color = if (onRest) Cyan else Gold,
                    trackColor = fg.copy(alpha = 0.12f)
                )
                Text("%02d:%02d".format(seconds / 60, seconds % 60), color = Gold, fontSize = 38.sp, fontWeight = FontWeight.Bold)
            }
            Text("الفترات المكتملة: " + done, color = fg)
            Text("إجمالي تركيز اليوم: $todayMinutes دقيقة", color = Cyan, fontWeight = FontWeight.SemiBold)
            if (periodFinished) Text("انتهت الفترة. اختر الخطوة التالية.", color = Gold, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = {
                    click()
                    if (active) {
                        seconds = FocusSessionClock.remainingSeconds(deadline, System.currentTimeMillis())
                        active = false
                    } else {
                        deadline = FocusSessionClock.deadlineAfter(System.currentTimeMillis(), seconds)
                        active = true
                        periodFinished = false
                    }
                }, modifier = Modifier.weight(1f)) { Text(if (active) "إيقاف مؤقت" else "ابدأ") }
                OutlinedButton(onClick = { click(); active = false; onRest = false; periodFinished = false; seconds = study * 60; deadline = 0L; done = 0 }, modifier = Modifier.weight(1f)) { Text("إعادة") }
            }
            OutlinedButton(onClick = { click(); config = true }, modifier = Modifier.fillMaxWidth()) { Text("إعداد الجلسة") }
            if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                OutlinedButton(onClick = { click(); notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }, modifier = Modifier.fillMaxWidth()) { Text("السماح بتنبيهات انتهاء الفترة") }
            }
            Text("الحظر يعتمد على خدمة إمكانية الوصول وقد يتوقف إذا عُطّلت من إعدادات Android.", color = Gold, fontSize = 11.sp)
        }
    }
    if (showProtectionHelp) AlertDialog(
        onDismissRequest = { showProtectionHelp = false },
        containerColor = panel,
        title = { Text(if (guardEnabled) "خدمة الحماية مفعّلة" else "تفعيل حماية التطبيقات", color = fg) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (guardEnabled)
                        "النظام أكد أن خدمة STUDY SPACE مفعّلة. ارجع للتطبيق وابدأ جلسة التركيز لتطبيق قائمة السماح."
                    else
                        "افتح إعدادات إمكانية الوصول وفعّل خدمة STUDY SPACE ثم وافق على رسالة النظام. إذا رفض Android تفعيلها أو ظهر خيار محظور، فقد يكون ذلك بسبب حماية التطبيقات المثبتة من خارج المتجر.",
                    color = fg
                )
                if (!guardEnabled) {
                    Text(
                        "على Android 13 أو أحدث: افتح معلومات تطبيق STUDY SPACE، واضغط القائمة ⋮ ثم السماح بالإعدادات المقيّدة (Allow restricted settings)، وبعدها ارجع وفعّل الخدمة من إمكانية الوصول.",
                        color = Gold,
                        fontSize = 13.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                showProtectionHelp = false
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }) { Text(if (guardEnabled) "فتح إعدادات إمكانية الوصول" else "فتح إمكانية الوصول") }
        },
        dismissButton = {
            if (!guardEnabled) {
                TextButton(onClick = {
                    showProtectionHelp = false
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + context.packageName))
                    )
                }) { Text("معلومات التطبيق") }
            } else {
                TextButton(onClick = { showProtectionHelp = false; refreshProtectionState() }) { Text("إغلاق") }
            }
        }
    )
    if (showApps) AlertDialog(
        onDismissRequest = { showApps = false },
        containerColor = panel,
        title = { Text("اختار التطبيقات المسموح بها", color = fg) },
        text = {
            LazyColumn(Modifier.heightIn(max = 380.dp)) {
                items(installedApps) { app ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(app.second, color = fg, modifier = Modifier.weight(1f))
                        Checkbox(checked = app.first in allowedApps, onCheckedChange = { checked ->
                            click()
                            allowedApps = if (checked) allowedApps + app.first else allowedApps - app.first
                            prefs.edit().putStringSet("allowed_apps", allowedApps.toSet()).apply()
                        })
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { click(); showApps = false }) { Text("تم") } },
        dismissButton = { TextButton(onClick = { click(); context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) { Text("تفعيل قفل التركيز") } }
    )
    if (periodFinished) AlertDialog(
        onDismissRequest = { },
        containerColor = panel,
        title = { Text(if (onRest) "انتهت الراحة" else "انتهت فترة الدراسة", color = fg) },
        text = { Text("الفترات المكتملة: $done من " + if (continuous) "∞" else rounds.toString(), color = fg) },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!continuous && done >= rounds) {
                    Button(onClick = { periodFinished = false; active = false; onRest = false; seconds = study * 60; deadline = 0L }) { Text("إنهاء") }
                } else {
                    Button(onClick = { periodFinished = false; onRest = false; seconds = study * 60; deadline = FocusSessionClock.deadlineAfter(System.currentTimeMillis(), seconds); active = true }) { Text(if (onRest) "ابدأ الدراسة" else "الفترة التالية") }
                }
                if (!continuous && !onRest && done < rounds) {
                    OutlinedButton(onClick = { periodFinished = false; onRest = true; seconds = rest * 60; deadline = FocusSessionClock.deadlineAfter(System.currentTimeMillis(), seconds); active = true }) { Text("راحة") }
                }
            }
        },
        dismissButton = { TextButton(onClick = { periodFinished = false; active = false; onRest = false; seconds = study * 60; deadline = 0L }) { Text("إنهاء الجلسة") } }
    )
    if (config) AlertDialog(
        onDismissRequest = { config = false }, containerColor = panel,
        title = { Text("إعداد الجلسة", color = fg) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("مدة الدراسة: " + study + " دقيقة", color = fg)
                Slider(study.toFloat(), { study = it.toInt() }, valueRange = 5f..120f, steps = 22)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("جلسة متواصلة بلا راحة", color = fg, modifier = Modifier.weight(1f))
                    Switch(continuous, { continuous = it })
                }
                if (!continuous) {
                    Text("مدة الراحة: " + rest + " دقائق", color = fg)
                    Slider(rest.toFloat(), { rest = it.toInt() }, valueRange = 1f..30f, steps = 28)
                    Text("عدد الفترات: " + rounds, color = fg)
                    Slider(rounds.toFloat(), { rounds = it.toInt() }, valueRange = 1f..12f, steps = 10)
                }
            }
        },
        confirmButton = { Button(onClick = { config = false; active = false; onRest = false; periodFinished = false; seconds = study * 60; deadline = 0L; done = 0 }) { Text("حفظ") } }
    )
}

@Composable
private fun PdfScreen(panel: Color, fg: Color, click: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val documentPrefs = remember { context.getSharedPreferences("study_documents", 0) }
    var pdf by remember { mutableStateOf(documentPrefs.getString("last_pdf_uri", null)?.let { runCatching { Uri.parse(it) }.getOrNull() }) }
    var pdfText by remember { mutableStateOf("") }
    var lessons by remember { mutableStateOf<List<String>>(emptyList()) }
    var lessonIndex by remember { mutableIntStateOf(pdf?.let { documentPrefs.getInt("last_lesson_index_" + it.toString().hashCode(), 0) } ?: 0) }
    val progressKey = remember(pdf?.toString(), lessonIndex) {
        "quiz_progress_" + (pdf?.toString()?.hashCode() ?: 0) + "_" + lessonIndex
    }
    var quizAttempts by remember(progressKey) { mutableIntStateOf(documentPrefs.getInt(progressKey + "_attempts", 0)) }
    var lastQuizScore by remember(progressKey) { mutableIntStateOf(documentPrefs.getInt(progressKey + "_last", -1)) }
    var bestQuizScore by remember(progressKey) { mutableIntStateOf(documentPrefs.getInt(progressKey + "_best", 0)) }
    var mcq by remember { mutableIntStateOf(documentPrefs.getInt("mcq_count", 10)) }
    var essay by remember { mutableIntStateOf(documentPrefs.getInt("essay_count", 2)) }
    var difficulty by remember { mutableIntStateOf(documentPrefs.getInt("difficulty", 2)) }
    var studyCommand by remember { mutableStateOf("") }
    var grade by remember { mutableStateOf(documentPrefs.getString("grade", "الثالث الثانوي") ?: "الثالث الثانوي") }
    var term by remember { mutableStateOf(documentPrefs.getString("term", "الفصل الدراسي الأول") ?: "الفصل الدراسي الأول") }
    var gradeExpanded by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var questions by remember { mutableStateOf<List<StudyQuestion>>(emptyList()) }
    var questionIndex by remember { mutableIntStateOf(0) }
    var selectedAnswer by remember { mutableIntStateOf(-1) }
    var correctCount by remember { mutableIntStateOf(0) }
    var quizStarted by remember { mutableStateOf(false) }
    var essayDraft by remember { mutableStateOf("") }
    var savedEssay by remember { mutableStateOf("") }
    var essayReference by remember { mutableStateOf("") }
    var photoOcrText by remember { mutableStateOf("") }
    var photoOcrConfidence by remember { mutableIntStateOf(-1) }
    var photoOcrLoading by remember { mutableStateOf(false) }
    val essayPhotoKey = remember(pdf?.toString(), lessonIndex) {
        "essay_photo_uri_" + (pdf?.toString()?.hashCode() ?: 0) + "_" + lessonIndex
    }
    var essayPhoto by remember(essayPhotoKey) {
        mutableStateOf(documentPrefs.getString(essayPhotoKey, null)?.let { runCatching { Uri.parse(it) }.getOrNull() })
    }
    var essayPhotoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var photoLoading by remember { mutableStateOf(false) }
    val essayPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            essayPhoto = uri
            documentPrefs.edit().putString(essayPhotoKey, uri.toString()).apply()
        }
    }
    var cameraOutputUri by remember { mutableStateOf<Uri?>(null) }
    val essayCamera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { captured ->
        val uri = cameraOutputUri
        if (captured && uri != null) {
            essayPhoto = uri
            documentPrefs.edit().putString(essayPhotoKey, uri.toString()).apply()
        } else if (uri != null) {
            runCatching { context.contentResolver.delete(uri, null, null) }
        }
        cameraOutputUri = null
    }
    val essayPrefs = remember { context.getSharedPreferences("study_essays", 0) }
    val essayStorageKey = remember(pdf?.toString(), lessonIndex) {
        (pdf?.toString() ?: "none") + "_" + lessonIndex
    }
    var essayEvaluation by remember(essayStorageKey) { mutableStateOf<EssayMatchResult?>(null) }
    LaunchedEffect(essayPhoto?.toString()) {
        val uri = essayPhoto ?: run { essayPhotoBitmap = null; return@LaunchedEffect }
        photoLoading = true
        essayPhotoBitmap = withContext(Dispatchers.IO) {
            runCatching { EssayPhotoLoader.decode(context, uri) }.getOrNull()
        }
        photoLoading = false
    }
    LaunchedEffect(pdf?.toString(), lessonIndex) {
        essayDraft = essayPrefs.getString(essayStorageKey, "") ?: ""
        savedEssay = essayDraft
        essayReference = essayPrefs.getString(essayStorageKey + "_reference", "") ?: ""
        photoOcrText = ""
        photoOcrConfidence = -1
        pdf?.let { uri ->
            documentPrefs.edit().putInt("last_lesson_index_" + uri.toString().hashCode(), lessonIndex).apply()
        }
    }
    LaunchedEffect(pdf?.toString()) {
        val uri = pdf ?: return@LaunchedEffect
        busy = true
        error = null
        try {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            pdfText = PdfStudyEngine.extractText(context, uri)
            lessons = PdfStudyEngine.splitIntoLessons(pdfText)
            lessonIndex = documentPrefs.getInt("last_lesson_index_" + uri.toString().hashCode(), 0)
                .coerceIn(0, (lessons.size - 1).coerceAtLeast(0))
            questions = emptyList()
            quizStarted = false
            if (pdfText.isBlank()) error = "الملف لا يحتوي على نص قابل للاستخراج. قد يكون PDF عبارة عن صور ممسوحة ضوئيًا."
        } catch (e: Exception) {
            error = "تعذر قراءة الملف: ${e.message ?: "خطأ غير معروف"}"
            pdfText = ""
            lessons = emptyList()
        } finally { busy = false }
    }
    LaunchedEffect(mcq, essay, grade, term, difficulty) {
        documentPrefs.edit().putInt("mcq_count", mcq).putInt("essay_count", essay)
            .putString("grade", grade).putString("term", term).putInt("difficulty", difficulty).apply()
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            lessonIndex = documentPrefs.getInt("last_lesson_index_" + uri.toString().hashCode(), 0)
            pdf = uri
            documentPrefs.edit().putString("last_pdf_uri", uri.toString()).apply()
        }
    }
    Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(22.dp), elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("مكتبة الكتب", color = fg, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Text("ارفع ملف PDF لاستخراج النص وتقسيمه إلى وحدات تدريبية محلية.", color = fg)
            Button(onClick = { click(); picker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth(), enabled = !busy) { Text("اختيار ملف PDF") }
            if (pdf != null) {
                Text("الملف المحدد: ${pdf?.lastPathSegment ?: "PDF"}", color = Cyan)
                TextButton(onClick = {
                    click()
                    pdf = null
                    pdfText = ""
                    lessons = emptyList()
                    questions = emptyList()
                    quizStarted = false
                    documentPrefs.edit().remove("last_pdf_uri").apply()
                }) { Text("إزالة الملف المحدد") }
            }
            if (busy) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator()
                Text("جارٍ استخراج نص الكتاب...", color = fg)
            }
            error?.let { Text(it, color = Gold) }
            if (pdfText.isNotBlank()) {
                Text("تم استخراج ${pdfText.length} حرفًا • ${lessons.size} وحدة نصية", color = Cyan, fontWeight = FontWeight.Bold)
                if (quizAttempts > 0) {
                    Text("تقدم الوحدة: $quizAttempts محاولة • آخر نتيجة $lastQuizScore% • أفضل نتيجة $bestQuizScore%", color = Cyan, fontSize = 13.sp)
                }
                HorizontalDivider()
                Text("الصف الدراسي", color = fg)
                Box {
                    OutlinedButton(onClick = { click(); gradeExpanded = true }, modifier = Modifier.fillMaxWidth()) { Text(grade) }
                    DropdownMenu(expanded = gradeExpanded, onDismissRequest = { gradeExpanded = false }) {
                        CurriculumCatalog.grades.forEach { item ->
                            DropdownMenuItem(text = { Text(item) }, onClick = { click(); grade = item; gradeExpanded = false })
                        }
                    }
                }
                Text("الفصل الدراسي", color = fg)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = term.endsWith("الأول"), onClick = { click(); term = "الفصل الدراسي الأول" }, label = { Text("الأول") })
                    FilterChip(selected = term.endsWith("الثاني"), onClick = { click(); term = "الفصل الدراسي الثاني" }, label = { Text("الثاني") })
                }
                if (lessons.isNotEmpty()) {
                    Text("الوحدة النصية: ${lessonIndex + 1} من ${lessons.size}", color = fg)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { lessonIndex = (lessonIndex - 1).coerceAtLeast(0) }, enabled = lessonIndex > 0) { Text("السابقة") }
                        OutlinedButton(onClick = { lessonIndex = (lessonIndex + 1).coerceAtMost(lessons.lastIndex) }, enabled = lessonIndex < lessons.lastIndex) { Text("التالية") }
                    }
                    Text(lessons[lessonIndex].take(700), color = fg, fontSize = 13.sp)
                }
                Text("مستوى التدريب: " + listOf("سهل", "متوسط", "صعب")[(difficulty - 1).coerceIn(0, 2)], color = fg, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = difficulty == 1, onClick = { click(); difficulty = 1 }, label = { Text("سهل") })
                    FilterChip(selected = difficulty == 2, onClick = { click(); difficulty = 2 }, label = { Text("متوسط") })
                    FilterChip(selected = difficulty == 3, onClick = { click(); difficulty = 3 }, label = { Text("صعب") })
                }
                OutlinedTextField(value = studyCommand, onValueChange = { studyCommand = it }, modifier = Modifier.fillMaxWidth(), label = { Text("عدّل التدريب بكلماتك") }, placeholder = { Text("مثال: صعّب الأسئلة أو زوّد اختر") }, singleLine = true)
                OutlinedButton(onClick = {
                    click()
                    val command = studyCommand.trim().lowercase()
                    when {
                        "صعب" in command -> difficulty = 3
                        "سهل" in command -> difficulty = 1
                        "متوسط" in command -> difficulty = 2
                        ("زود" in command || "زوّد" in command || "كثر" in command) && ("اختر" in command || "اختيار" in command) -> mcq = (mcq + 5).coerceAtMost(30)
                        ("قلل" in command || "قلّل" in command) && ("اختر" in command || "اختيار" in command) -> mcq = (mcq - 5).coerceAtLeast(1)
                        ("زود" in command || "زوّد" in command) && "مقال" in command -> essay = (essay + 1).coerceAtMost(10)
                    }
                    studyCommand = ""
                }, modifier = Modifier.fillMaxWidth()) { Text("تطبيق التعديل") }
                Text("عدد أسئلة الاختيار من متعدد: $mcq", color = fg)
                Slider(value = mcq.toFloat(), onValueChange = { mcq = it.toInt() }, valueRange = 1f..30f, steps = 28)
                Text("عدد الأسئلة المقالية المطلوبة: $essay", color = fg)
                Slider(value = essay.toFloat(), onValueChange = { essay = it.toInt() }, valueRange = 0f..10f, steps = 9)
                Button(
                    onClick = {
                        val source = lessons.getOrNull(lessonIndex)?.takeIf { it.length >= 80 } ?: pdfText
                        questions = PdfStudyEngine.makePracticeQuestions(source, mcq, difficulty + 2)
                        questionIndex = 0
                        selectedAnswer = -1
                        correctCount = 0
                        quizStarted = questions.isNotEmpty()
                        if (questions.isEmpty()) error = "النص المستخرج لا يحتوي على عبارات كافية لإنشاء أسئلة تدريبية موثوقة. جرّب وحدة أخرى أو ملفًا نصيًا أوضح."
                        else error = null
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("إنشاء تدريب من نص الملف") }
                if (essay > 0) {
                    HorizontalDivider()
                    Text("مساحة الإجابة المقالية", color = fg, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("تدريب كتابي من محتوى الوحدة — " + essay.coerceAtMost(lessons.size.coerceAtLeast(1)) + " موضوعات مقترحة. اكتب إجابتك واحفظها للرجوع إليها.", color = fg, fontSize = 13.sp)
                    val prompts = lessons.getOrNull(lessonIndex)?.split(Regex("(?<=[.!؟])\\s+|\\n+"))?.map { it.trim() }?.filter { it.length >= 60 }.orEmpty()
                    prompts.take(essay).forEachIndexed { index, paragraph ->
                        Text("موضوع " + (index + 1) + ": اشرح الفكرة الأساسية واذكر أهم التفاصيل الواردة في الفقرة التالية:", color = Cyan, fontWeight = FontWeight.SemiBold)
                        Text(paragraph.take(260), color = fg, fontSize = 13.sp)
                    }
                    OutlinedTextField(
                        value = essayReference,
                        onValueChange = { value ->
                            essayReference = value
                            essayEvaluation = null
                            essayPrefs.edit().putString(essayStorageKey + "_reference", value).apply()
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp),
                        label = { Text("نموذج الإجابة / عناصر التصحيح") },
                        placeholder = { Text("اكتب الإجابة النموذجية أو النقاط الأساسية التي يجب أن تتضمنها الإجابة...") }
                    )
                    OutlinedTextField(value = essayDraft, onValueChange = { value ->
                        essayDraft = value
                        essayEvaluation = null
                        essayPrefs.edit().putString(essayStorageKey, value).apply()
                    }, modifier = Modifier.fillMaxWidth().heightIn(min = 130.dp), label = { Text("اكتب إجابتك هنا") }, placeholder = { Text("اكتب شرحك وأفكارك...") })
                    Button(onClick = {
                        essayPrefs.edit().putString(essayStorageKey, essayDraft).apply()
                        savedEssay = essayDraft
                    }, modifier = Modifier.fillMaxWidth(), enabled = essayDraft.isNotBlank()) { Text("حفظ الإجابة") }
                    OutlinedButton(
                        onClick = {
                            val reference = lessons.getOrNull(lessonIndex) ?: pdfText
                            essayEvaluation = EssayAnswerEvaluator.evaluate(reference, essayDraft)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = essayDraft.isNotBlank() && EssayAnswerEvaluator.normalizeWords(essayReference).size >= 3
                    ) { Text("تصحيح الإجابة وفق النموذج") }
                    if (savedEssay.isNotBlank()) Text("تم حفظ إجابتك على هذا الجهاز.", color = Cyan, fontSize = 12.sp)
                    essayEvaluation?.let { result ->
                        Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(16.dp)) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    when {
                                        result.totalTerms == 0 -> "أدخل نموذج إجابة واضحًا أولًا"
                                        result.coveragePercent >= 80 -> "تغطية قوية لعناصر نموذج الإجابة"
                                        result.coveragePercent >= 50 -> "تغطية جزئية — راجع العناصر الناقصة"
                                        else -> "تغطية محدودة — راجع إجابتك"
                                    },
                                    color = if (result.coveragePercent >= 80) Cyan else Gold,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("مؤشر تغطية عناصر النموذج: ${result.coveragePercent}%", color = fg, fontWeight = FontWeight.SemiBold)
                                LinearProgressIndicator(progress = result.coveragePercent / 100f, modifier = Modifier.fillMaxWidth())
                                Text("تم العثور على ${result.matchedTerms} من ${result.totalTerms} مصطلحًا أساسيًا في نموذج الإجابة.", color = fg, fontSize = 13.sp)
                                if (result.missingTerms.isNotEmpty()) {
                                    Text("مصطلحات لم تظهر في إجابتك: ${result.missingTerms.joinToString("، ")}", color = Gold, fontSize = 12.sp)
                                }
                                Text("التقييم محلي ويقيس ظهور الكلمات الأساسية فقط؛ لا يفهم المعنى أو ترتيب الأفكار، لذلك راجع النتيجة ولا تعتبرها درجة امتحان رسمية.", color = fg, fontSize = 11.sp)
                            }
                        }
                    }
                    HorizontalDivider()
                    Text("إرسال صورة الحل المكتوب", color = Cyan, fontWeight = FontWeight.Bold)
                    Text("حل السؤال على ورقة، ثم صوّر الحل واختر الصورة من جهازك.", color = fg, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { click(); essayPhotoPicker.launch(arrayOf("image/*")) },
                            modifier = Modifier.weight(1f)
                        ) { Text(if (essayPhoto == null) "المعرض" else "تغيير الصورة") }
                        OutlinedButton(
                            onClick = {
                                click()
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    val values = ContentValues().apply {
                                        put(MediaStore.Images.Media.DISPLAY_NAME, "study_answer_${System.currentTimeMillis()}.jpg")
                                        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                                        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/StudySpace")
                                    }
                                    val output = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                                    if (output != null) {
                                        cameraOutputUri = output
                                        essayCamera.launch(output)
                                    } else {
                                        error = "تعذر تجهيز مكان لحفظ الصورة. استخدم المعرض بدلًا من ذلك."
                                    }
                                } else {
                                    error = "التقاط الصورة من داخل التطبيق يحتاج Android 10 أو أحدث؛ يمكنك اختيار الصورة من المعرض."
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("الكاميرا") }
                    }
                    if (photoLoading) CircularProgressIndicator()
                    if (essayPhotoBitmap != null) {
                        val bitmap = essayPhotoBitmap!!
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "صورة إجابة الطالب",
                            modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                            contentScale = ContentScale.Fit
                        )
                        Text("الصورة محفوظة على جهازك ولا يتم إرسالها إلى أي خدمة خارجية.", color = Cyan, fontSize = 12.sp)
                        OutlinedButton(
                            onClick = {
                                click()
                                scope.launch {
                                    photoOcrLoading = true
                                    try {
                                        val result = withContext(Dispatchers.IO) {
                                            EssayPhotoOcr.recognizeArabic(context, bitmap)
                                        }
                                        photoOcrText = result.text
                                        photoOcrConfidence = result.confidence
                                        if (result.text.isNotBlank()) {
                                            essayDraft = result.text
                                            essayPrefs.edit().putString(essayStorageKey, result.text).apply()
                                        } else {
                                            error = "لم يتمكن قارئ النص المحلي من استخراج كلمات واضحة. جرّب صورة أوضح أو اكتب الإجابة يدويًا."
                                        }
                                    } catch (e: Exception) {
                                        error = e.message ?: "تعذر قراءة الصورة على هذا الجهاز."
                                    } finally {
                                        photoOcrLoading = false
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !photoOcrLoading
                        ) { Text(if (photoOcrLoading) "جارٍ قراءة الصورة محليًا..." else "استخراج النص من الصورة") }
                        if (photoOcrLoading) CircularProgressIndicator()
                        if (photoOcrText.isNotBlank()) {
                            Text("النص المستخرج — راجعه وصحّح أي أخطاء قبل التصحيح:", color = Cyan, fontWeight = FontWeight.SemiBold)
                            Text(photoOcrText, color = fg, fontSize = 13.sp)
                            Text(
                                if (photoOcrConfidence >= 45) "وضوح القراءة الآلية: ${photoOcrConfidence}% — راجع النص يدويًا."
                                else "القراءة غير واثقة (${photoOcrConfidence}%). لا تعتمد عليها قبل مراجعة النص.",
                                color = Gold,
                                fontSize = 12.sp
                            )
                            OutlinedButton(onClick = {
                                essayEvaluation = if (EssayAnswerEvaluator.normalizeWords(essayReference).size >= 3)
                                    EssayAnswerEvaluator.evaluate(essayReference, essayDraft) else null
                            }, modifier = Modifier.fillMaxWidth(), enabled = EssayAnswerEvaluator.normalizeWords(essayReference).size >= 3) {
                                Text("تصحيح النص المستخرج وفق النموذج")
                            }
                        }
                        TextButton(onClick = {
                            essayPhoto = null
                            essayPhotoBitmap = null
                            documentPrefs.edit().remove(essayPhotoKey).apply()
                        }) { Text("إزالة الصورة") }
                    } else if (essayPhoto != null && !photoLoading) {
                        Text("تعذر عرض الصورة المختارة. جرّب صورة أخرى.", color = Gold, fontSize = 12.sp)
                    }
                }
                Text("التصحيح يعمل دون اشتراك أو إرسال بيانات للخارج. الاختيار من متعدد يُصحح بمفتاح الإجابة، والمقالي يعتمد على نموذج الإجابة الذي تدخله. قراءة الصور تتم محليًا وقد تخطئ مع خط اليد؛ راجع النص المستخرج قبل اعتماد مؤشر التغطية.", color = Gold, fontSize = 12.sp)
            }
        }
    }
    if (quizStarted && questions.isNotEmpty()) {
        val q = questions[questionIndex]
        Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(22.dp), elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("تدريب من ملفك • سؤال ${questionIndex + 1} / ${questions.size}", color = Cyan, fontWeight = FontWeight.Bold)
                LinearProgressIndicator(
                    progress = (questionIndex + 1).toFloat() / questions.size.toFloat(),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("الإجابات الصحيحة حتى الآن: $correctCount", color = Gold, fontSize = 13.sp)
                Text(q.prompt, color = fg, fontSize = 17.sp)
                q.options.forEachIndexed { index, option ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = selectedAnswer == index, onClick = { if (selectedAnswer == -1) { selectedAnswer = index; if (index == q.correctIndex) correctCount++ } }, enabled = selectedAnswer == -1)
                        Text(option, color = fg, modifier = Modifier.weight(1f))
                    }
                }
                if (selectedAnswer != -1) {
                    Text(if (selectedAnswer == q.correctIndex) "إجابة صحيحة" else "الإجابة الصحيحة: ${q.options[q.correctIndex]}", color = if (selectedAnswer == q.correctIndex) Cyan else Gold, fontWeight = FontWeight.Bold)
                    Text(q.explanation, color = fg, fontSize = 13.sp)
                    Button(onClick = {
                        if (questionIndex < questions.lastIndex) {
                            questionIndex++
                            selectedAnswer = -1
                        } else {
                            quizStarted = false
                            val rate = if (questions.isEmpty()) 0 else correctCount * 100 / questions.size
                            val updatedProgress = StudyProgressTracker.record(QuizProgress(quizAttempts, lastQuizScore, bestQuizScore), rate)
                            quizAttempts = updatedProgress.attempts
                            lastQuizScore = updatedProgress.lastScore
                            bestQuizScore = updatedProgress.bestScore
                            documentPrefs.edit()
                                .putInt(progressKey + "_attempts", quizAttempts)
                                .putInt(progressKey + "_last", lastQuizScore)
                                .putInt(progressKey + "_best", bestQuizScore)
                                .apply()
                            difficulty = StudyProgressTracker.nextDifficulty(difficulty, rate)
                            error = "انتهى التدريب: أجبت صحيحًا عن $correctCount من ${questions.size} بنسبة $rate%. تم حفظ نتيجتك وضبط المستوى التالي."
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (questionIndex == questions.lastIndex) "إنهاء التدريب" else "السؤال التالي") }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(panel: Color, fg: Color, updateStatus: String, updateBusy: Boolean, updateUrl: String?, checkUpdates: () -> Unit, dark: Boolean, setDark: (Boolean) -> Unit, sound: Boolean, setSound: (Boolean) -> Unit, alerts: Boolean, setAlerts: (Boolean) -> Unit, ringtoneUri: String?, chooseRingtone: () -> Unit, grade: String, system: String, track: String, saveAcademic: (String, String, String) -> Unit) {
    val context = LocalContext.current
    Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(22.dp), elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("تخصيص التجربة", color = fg, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            AcademicSettingsCard(panel, fg, grade, system, track, saveAcademic)
            SettingRow("الوضع الداكن", dark, setDark, fg)
            SettingRow("صوت النقر داخل التطبيق", sound, setSound, fg)
            SettingRow("التنبيهات", alerts, setAlerts, fg)
            OutlinedButton(onClick = chooseRingtone, modifier = Modifier.fillMaxWidth(), enabled = alerts) { Text(if (ringtoneUri == null) "اختيار نغمة التنبيه من الجهاز" else "تغيير نغمة التنبيه") }
            Text(if (ringtoneUri == null) "سيستخدم Android نغمة الإشعارات الافتراضية." else "تم اختيار نغمة مخصصة لهذا الجهاز.", color = fg, fontSize = 12.sp)
            HorizontalDivider()
            var sharingApk by remember { mutableStateOf(false) }
            val shareScope = rememberCoroutineScope()
            Button(
                onClick = {
                    if (!sharingApk) {
                        sharingApk = true
                        shareScope.launch {
                            val apkUri = withContext(Dispatchers.IO) {
                                runCatching {
                                    val source = File(context.applicationInfo.sourceDir)
                                    val folder = File(context.cacheDir, "shared_apk").apply { mkdirs() }
                                    val target = File(folder, "STUDY_SPACE.apk")
                                    source.copyTo(target, overwrite = true)
                                    FileProvider.getUriForFile(context, context.packageName + ".fileprovider", target)
                                }.getOrNull()
                            }
                            sharingApk = false
                            if (apkUri != null) {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/vnd.android.package-archive"
                                    putExtra(Intent.EXTRA_STREAM, apkUri)
                                    clipData = ClipData.newUri(context.contentResolver, "STUDY SPACE APK", apkUri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(send, "مشاركة STUDY SPACE"))
                            } else {
                                Toast.makeText(context, "تعذر تجهيز ملف المشاركة. حاول مرة أخرى.", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !sharingApk
            ) {
                Text(if (sharingApk) "جارٍ تجهيز ملف التطبيق..." else "مشاركة التطبيق APK")
            }
            Text("يتم تجهيز نسخة التطبيق المثبتة على جهازك لمشاركتها مع الطلاب أو المدرس.", color = fg.copy(alpha = 0.72f), fontSize = 12.sp)
            HorizontalDivider()
            Text("تحديثات التطبيق", color = fg, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(updateStatus, color = fg, fontSize = 13.sp)
            OutlinedButton(onClick = checkUpdates, enabled = !updateBusy, modifier = Modifier.fillMaxWidth()) {
                Text(if (updateBusy) "جارٍ الفحص..." else "التحقق من وجود تحديث")
            }
            if (updateUrl != null) {
                Button(onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(updateUrl))) }
                        .onFailure { Toast.makeText(context, "تعذر فتح رابط التحديث", Toast.LENGTH_SHORT).show() }
                }, modifier = Modifier.fillMaxWidth()) { Text("تنزيل التحديث") }
            }
            Text("يفحص التطبيق الإصدارات المنشورة عند فتحه، ويمكنك الفحص يدويًا من هنا. إذا وُجد إصدار أحدث فسيظهر تنبيه على هذا الجهاز عند السماح بالإشعارات. لا توجد إشعارات دفع فورية والتثبيت يحتاج موافقتك من Android.", color = fg.copy(alpha = 0.72f), fontSize = 12.sp)
            OutlinedButton(
                onClick = {
                    val publishPage = Uri.parse("https://github.com/zeidsherif93-hue/STUDY-APP/actions/workflows/android.yml")
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, publishPage)) }
                        .onFailure { Toast.makeText(context, "تعذر فتح صفحة نشر التحديث", Toast.LENGTH_SHORT).show() }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("نشر / سحب / استرجاع تحديث للطلاب") }
            Text("للمالك فقط: افتح صفحة GitHub Actions وسجّل الدخول بحساب يملك المستودع، ثم شغّل سير العمل واختر publish للنشر أو rollback لبناء الإصدار المستقر برقم أعلى أو withdraw لإزالة الإصدار المعيب من التنزيل. لا تُحفظ أي مفاتيح دخول داخل التطبيق. سحب الإصدار لا يحذفه من أجهزة الطلاب التي ثبّتته بالفعل.", color = fg.copy(alpha = 0.72f), fontSize = 11.sp)
            HorizontalDivider()
            Text("اللغة الحالية: العربية", color = fg)
            Text("صلاحيات إدارة التطبيقات والإشعارات ستحتاج موافقة صريحة، وتخضع لحدود نظام Android.", color = fg, fontSize = 13.sp)
            Text("STUDY SPACE • ${BuildConfig.VERSION_NAME}", color = Gold, fontSize = 12.sp)
        }
    }
}

@Composable
private fun SettingRow(label: String, value: Boolean, change: (Boolean) -> Unit, fg: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = fg, modifier = Modifier.weight(1f))
        Switch(value, change)
    }
}

private data class StudyUpdate(val versionCode: Int, val versionName: String, val apkUrl: String)

private suspend fun fetchLatestStudyUpdate(): StudyUpdate? = runCatching {
    val connection = URL("https://api.github.com/repos/zeidsherif93-hue/STUDY-APP/releases/latest")
        .openConnection() as java.net.HttpURLConnection
    connection.connectTimeout = 8000
    connection.readTimeout = 10000
    connection.setRequestProperty("Accept", "application/vnd.github+json")
    connection.setRequestProperty("User-Agent", "Study-Space-Android")
    try {
        if (connection.responseCode != 200) return null
        val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        val tag = json.optString("tag_name").removePrefix("v")
        val versionCode = tag.toIntOrNull() ?: return null
        val versionName = json.optString("name").ifBlank { tag }
        val assets = json.optJSONArray("assets") ?: return null
        var apkUrl: String? = null
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            val name = asset.optString("name")
            val url = asset.optString("browser_download_url")
            if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("https://")) {
                apkUrl = url
                break
            }
        }
        val download = apkUrl ?: return null
        StudyUpdate(versionCode, versionName, download)
    } finally {
        connection.disconnect()
    }
}.getOrNull()


private fun postStudyUpdateNotification(context: Context, versionName: String, apkUrl: String) {
    val channelId = "study_space_updates"
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (Build.VERSION.SDK_INT >= 26) {
        val channel = NotificationChannel(
            channelId,
            "تحديثات STUDY SPACE",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = "تنبيه عند توفر إصدار جديد من التطبيق" }
        manager.createNotificationChannel(channel)
    }
    val openDownload = Intent(Intent.ACTION_VIEW, Uri.parse(apkUrl))
    val pending = PendingIntent.getActivity(
        context,
        7301,
        openDownload,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val notification = Notification.Builder(context, channelId)
        .setSmallIcon(context.applicationInfo.icon)
        .setContentTitle("تحديث جديد متاح")
        .setContentText("يتوفر إصدار STUDY SPACE $versionName. اضغط لفتح صفحة التنزيل.")
        .setStyle(Notification.BigTextStyle().bigText("يتوفر إصدار STUDY SPACE $versionName. بياناتك المحلية تظل على جهازك عند تثبيت التحديث فوق النسخة الحالية."))
        .setContentIntent(pending)
        .setAutoCancel(true)
        .build()
    manager.notify(7301, notification)
}
