package com.elitepath.study

import android.net.Uri
import android.content.Intent
import android.content.ComponentName
import android.content.pm.PackageManager
import android.view.accessibility.AccessibilityManager
import android.provider.Settings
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
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.core.content.FileProvider
import android.content.ClipData
import java.io.File
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.graphics.Bitmap
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.google.firebase.messaging.FirebaseMessaging

private val Ink = Color(0xFF05070D)
private val Panel = Color(0xFF101522)
private val Cyan = Color(0xFF4B9BFF)
private val Gold = Color(0xFFFFC52F)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                "study_space_updates",
                "تحديثات STUDY SPACE",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "تنبيهات توفر تحديثات التطبيق ورسائل الإدارة" }
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }
        // Only devices with the locally saved owner credential join the private preview-notification topic.
        if (OwnerTokenVault.load(this).isNullOrBlank()) {
            FirebaseMessaging.getInstance().unsubscribeFromTopic("study_space_owner")
        } else {
            FirebaseMessaging.getInstance().subscribeToTopic("study_space_owner")
        }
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
    val bg = if (dark) Ink else Color(0xFFF2F4F8)
    val panel = if (dark) Panel else Color.White
    val fg = if (dark) Color(0xFFFFF8E8) else Color(0xFF171B27)
    val appColors = if (dark) darkColorScheme(primary = Gold, onPrimary = Color(0xFF17120A), secondary = Cyan, tertiary = Color(0xFFFFD66B), background = bg, surface = panel, onSurface = fg) else lightColorScheme(primary = Color(0xFF9B6800), secondary = Color(0xFF2869B4), tertiary = Gold, background = bg, surface = panel)
    MaterialTheme(colorScheme = appColors, shapes = Shapes(
        extraSmall = RoundedCornerShape(10.dp), small = RoundedCornerShape(16.dp),
        medium = RoundedCornerShape(22.dp), large = RoundedCornerShape(30.dp),
        extraLarge = RoundedCornerShape(36.dp)
    )) {
        Scaffold(containerColor = bg, bottomBar = {
            NavigationBar(containerColor = panel.copy(alpha = 0.97f), tonalElevation = 14.dp, windowInsets = NavigationBarDefaults.windowInsets) {
                NavigationBarItem(page == 0, { playClick(); page = 0 }, icon = { Icon(Icons.Default.CenterFocusStrong, null) }, label = { Text("التركيز", fontWeight = if (page == 0) FontWeight.Bold else FontWeight.Medium) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Gold, selectedTextColor = Gold, indicatorColor = Cyan.copy(alpha = 0.16f), unselectedIconColor = fg.copy(alpha = 0.65f), unselectedTextColor = fg.copy(alpha = 0.65f)))
                NavigationBarItem(page == 1, { playClick(); page = 1 }, icon = { Icon(Icons.Default.Settings, null) }, label = { Text("الإعدادات", fontWeight = if (page == 1) FontWeight.Bold else FontWeight.Medium) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Gold, selectedTextColor = Gold, indicatorColor = Cyan.copy(alpha = 0.16f), unselectedIconColor = fg.copy(alpha = 0.65f), unselectedTextColor = fg.copy(alpha = 0.65f)))
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(bg, if (dark) Color(0xFF101B30) else Color(0xFFE4EAF3), if (dark) Color(0xFF171321) else Color(0xFFF7F8FB)))).padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1D263F)),
                    shape = RoundedCornerShape(34.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 22.dp),
                    modifier = Modifier.fillMaxWidth().animateContentSize(animationSpec = tween(420))
                ) {
                    Column(
                        Modifier.fillMaxWidth()
                            .background(Brush.linearGradient(listOf(Color(0xFF101827), Color(0xFF1C2942), Color(0xFF38270F), Color(0xFF111827))))
                            .padding(horizontal = 24.dp, vertical = 25.dp),
                        verticalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("STUDY SPACE  •  2026/2027", color = Gold, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
                                Text(listOf("التركيز", "الإعدادات")[page], color = Color.White, fontSize = 31.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.3.sp)
                                Text(
                                    listOf("نظّم وقتك وابدأ جلسة إنجاز جديدة", "خصص تجربتك الدراسية كما تحب")[page],
                                    color = Color.White.copy(alpha = 0.84f), fontSize = 14.sp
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
                            Text("مساحتك الذكية لإنجاز أفضل", color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Surface(color = Color.White.copy(alpha = 0.14f), shape = RoundedCornerShape(30.dp)) {
                                Text("FOCUS  •  RESET  •  ACHIEVE", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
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
                        }, ringtoneUri, { playClick(); ringtonePicker.launch(arrayOf("audio/*")) })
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
    Card(colors = CardDefaults.cardColors(containerColor = panel.copy(alpha = 0.96f)), shape = RoundedCornerShape(32.dp), elevation = CardDefaults.cardElevation(defaultElevation = 24.dp), modifier = Modifier.fillMaxWidth().border(1.2.dp, Gold.copy(alpha = 0.34f), RoundedCornerShape(32.dp))) {
        Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(panel, Color(0xFF111A2A))), RoundedCornerShape(32.dp)).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(19.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("مساحة التركيز", color = fg, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                    Text("رتّب بيئتك وابدأ جلسة أكثر هدوءًا", color = fg.copy(alpha = 0.68f), fontSize = 13.sp)
                }
                Surface(color = Cyan.copy(alpha = 0.12f), shape = RoundedCornerShape(30.dp)) {
                    Text("FOCUS MODE", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                }
            }
            HorizontalDivider(color = Gold.copy(alpha = 0.24f), thickness = 1.dp)
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF172238)), shape = RoundedCornerShape(26.dp), elevation = CardDefaults.cardElevation(10.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Gold.copy(alpha = 0.24f), RoundedCornerShape(26.dp))) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(42.dp).background(Gold.copy(alpha = 0.14f), CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Default.CenterFocusStrong, null, tint = Gold, modifier = Modifier.size(23.dp)) }
                        Column(Modifier.weight(1f).padding(start = 11.dp)) {
                            Text("مساحة التطبيقات", color = fg, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                            Text("اختياراتك تظهر هنا قبل بدء الجلسة", color = fg.copy(alpha = 0.62f), fontSize = 12.sp)
                        }
                        Surface(color = Gold.copy(alpha = 0.13f), shape = RoundedCornerShape(30.dp)) { Text("${allowedApps.size} محدد", color = Gold, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) }
                    }
                    Text("التطبيقات المسموح بها", color = fg, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF172238)), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Cyan.copy(alpha = 0.20f), RoundedCornerShape(24.dp))) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                when {
                    guardEnabled -> "حماية التطبيقات مفعّلة"
                    allowedApps.isEmpty() -> "اختار التطبيقات المسموح بها أولًا، ثم فعّل خدمة الحماية"
                    else -> "تم حفظ ${allowedApps.size} تطبيقًا مسموحًا، لكن الحماية لن تعمل قبل تفعيل خدمة إمكانية الوصول"
                },
                color = if (guardEnabled) Cyan else Gold,
                fontWeight = FontWeight.SemiBold
            )
            OutlinedButton(onClick = { click(); refreshProtectionState(); showProtectionHelp = true }, modifier = Modifier.fillMaxWidth()) { Text(if (guardEnabled) "إدارة خدمة الحماية" else "تفعيل الحماية") }
            Card(
                colors = CardDefaults.cardColors(containerColor = if (guardEnabled) panel.copy(alpha = 0.82f) else Gold.copy(alpha = 0.10f)),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, Gold.copy(alpha = 0.24f), RoundedCornerShape(20.dp))
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("لو خيار تفعيل الحماية مش بيشتغل", color = fg, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(
                        "جرّب تسمح بالإعدادات المقيّدة يدويًا: افتح إعدادات الهاتف ← التطبيقات أو إدارة التطبيقات ← STUDY SPACE ← اضغط على ⋮ أعلى الشاشة ← السماح بالإعدادات المقيّدة. بعد كده ارجع إلى إمكانية الوصول وفعّل خدمة STUDY SPACE.",
                        color = fg,
                        fontSize = 14.sp
                    )
                    Text(
                        "قد تختلف أسماء القوائم حسب نوع الهاتف وإصدار Android. لو الخيار مش ظاهر، افتح «معلومات التطبيق» من الزر أعلاه ثم راجع قائمة ⋮.",
                        color = fg.copy(alpha = 0.76f),
                        fontSize = 13.sp
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("تقليل الإشعارات أثناء التركيز", color = fg, fontWeight = FontWeight.SemiBold)
                    Text("يستخدم وضع عدم الإزعاج بعد إذنك، ويعيد الوضع السابق عند انتهاء الجلسة.", color = fg.copy(alpha = 0.72f), fontSize = 13.sp)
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
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF172238)), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Gold.copy(alpha = 0.20f), RoundedCornerShape(24.dp))) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("اختار التطبيقات اللي تقدر تستخدمها أثناء الجلسة، مثل YouTube أو المتصفح.", color = fg, fontSize = 14.sp)
            OutlinedButton(onClick = { click(); showApps = true }, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(20.dp)) {
                Text("اختيار التطبيقات (" + allowedApps.size + ")", fontWeight = FontWeight.Bold)
            }
            if (allowedApps.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    installedApps.filter { it.first in allowedApps }.take(5).forEach { app ->
                        Box(Modifier.size(38.dp).background(Gold.copy(alpha = 0.12f), RoundedCornerShape(12.dp)).border(1.dp, Gold.copy(alpha = 0.45f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                            InstalledAppIcon(app.first, Modifier.size(25.dp))
                        }
                    }
                    if (allowedApps.size > 5) Text("+${allowedApps.size - 5}", color = Gold, fontWeight = FontWeight.Bold)
                }
                    Text("يمكنك تعديل الاختيارات في أي وقت قبل تشغيل الحماية.", color = fg.copy(alpha = 0.58f), fontSize = 11.sp)
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF121C2E)), shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Gold.copy(alpha = 0.20f), RoundedCornerShape(28.dp))) {
                Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("مؤقت الجلسة", color = fg.copy(alpha = 0.62f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(if (onRest) "وقت الراحة" else "جلسة التركيز", color = fg, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Surface(color = if (active) Gold.copy(alpha = 0.15f) else Cyan.copy(alpha = 0.12f), shape = RoundedCornerShape(30.dp)) {
                            Text(if (active) "● مباشر" else "جاهز", color = if (active) Gold else Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                        }
                    }
            val periodDuration = (if (onRest) rest else study) * 60
            val timerProgress = if (periodDuration > 0) 1f - seconds.toFloat() / periodDuration.toFloat() else 0f
            val animatedTimerProgress by animateFloatAsState(
                targetValue = timerProgress.coerceIn(0f, 1f),
                animationSpec = tween(durationMillis = 320),
                label = "focusTimerProgress"
            )
            AnimatedFocusDial(seconds = seconds, progress = animatedTimerProgress, isRest = onRest, foreground = fg)
            Text("الفترات المكتملة: " + done, color = fg)
            Text("إجمالي تركيز اليوم: $todayMinutes دقيقة", color = Cyan, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("الفترة ${done + 1}", color = fg.copy(alpha = 0.58f), fontSize = 11.sp)
                    Text(if (continuous) "وضع مستمر" else "من $rounds فترات", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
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
            Text(
                if (guardEnabled) "الحماية جاهزة. ستُطبّق قائمة السماح أثناء جلسة التركيز النشطة فقط."
                else "مهم: اختيار التطبيقات يحفظ القائمة فقط ولا يفعّل الحماية تلقائيًا. اضغط «تفعيل الحماية» ثم فعّل خدمة STUDY SPACE من إعدادات إمكانية الوصول، وارجع للتطبيق للتأكد من ظهور «حماية التطبيقات مفعّلة».",
                color = Gold,
                fontSize = 13.sp
            )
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
                        fontSize = 14.sp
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
            LazyColumn(Modifier.heightIn(max = 430.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                items(installedApps, key = { it.first }) { app ->
                    val selected = app.first in allowedApps
                    val itemScale by animateFloatAsState(if (selected) 1.025f else 1f, animationSpec = tween(180), label = "appSelectionScale")
                    Row(
                        Modifier.fillMaxWidth().graphicsLayer { scaleX = itemScale; scaleY = itemScale }
                            .background(if (selected) Gold.copy(alpha = 0.12f) else fg.copy(alpha = 0.035f), RoundedCornerShape(17.dp))
                            .then(if (selected) Modifier.border(1.dp, Gold.copy(alpha = 0.72f), RoundedCornerShape(17.dp)) else Modifier)
                            .padding(start = 10.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(44.dp).background(panel, RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
                            InstalledAppIcon(app.first, Modifier.size(31.dp))
                        }
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(app.second, color = fg, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                            Text(if (selected) "مسموح أثناء التركيز" else "غير محدد", color = if (selected) Gold else fg.copy(alpha = 0.55f), fontSize = 11.sp)
                        }
                        Checkbox(checked = selected, onCheckedChange = { checked ->
                            click()
                            allowedApps = if (checked) allowedApps + app.first else allowedApps - app.first
                            prefs.edit().putStringSet("allowed_apps", allowedApps.toSet()).apply()
                        }, colors = CheckboxDefaults.colors(checkedColor = Gold, checkmarkColor = Ink, uncheckedColor = fg.copy(alpha = 0.55f)))
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { click(); showApps = false }) { Text("تم") } },
        dismissButton = { TextButton(onClick = { click(); showApps = false; context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) { Text("فتح إعدادات تفعيل الحماية") } }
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

}
}

@Composable
private fun SettingsScreen(panel: Color, fg: Color, updateStatus: String, updateBusy: Boolean, updateUrl: String?, checkUpdates: () -> Unit, dark: Boolean, setDark: (Boolean) -> Unit, sound: Boolean, setSound: (Boolean) -> Unit, alerts: Boolean, setAlerts: (Boolean) -> Unit, ringtoneUri: String?, chooseRingtone: () -> Unit) {
    val context = LocalContext.current
    Card(colors = CardDefaults.cardColors(containerColor = panel.copy(alpha = 0.97f)), shape = RoundedCornerShape(30.dp), elevation = CardDefaults.cardElevation(defaultElevation = 20.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Gold.copy(alpha = 0.28f), RoundedCornerShape(30.dp))) {
        Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Text("تخصيص التجربة", color = fg, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            Text("تحكم في تفاصيل مساحتك الدراسية", color = fg.copy(alpha = 0.68f), fontSize = 14.sp)
            HorizontalDivider(color = Gold.copy(alpha = 0.24f))
            SettingRow("الوضع الداكن", dark, setDark, fg)
            SettingRow("صوت النقر داخل التطبيق", sound, setSound, fg)
            SettingRow("التنبيهات", alerts, setAlerts, fg)
            OutlinedButton(onClick = chooseRingtone, modifier = Modifier.fillMaxWidth(), enabled = alerts) { Text(if (ringtoneUri == null) "اختيار نغمة التنبيه من الجهاز" else "تغيير نغمة التنبيه") }
            Text(if (ringtoneUri == null) "سيستخدم Android نغمة الإشعارات الافتراضية." else "تم اختيار نغمة مخصصة لهذا الجهاز.", color = fg, fontSize = 14.sp)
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
            Text("يتم تجهيز نسخة التطبيق المثبتة على جهازك لمشاركتها مع الطلاب أو المدرس.", color = fg.copy(alpha = 0.72f), fontSize = 14.sp)
            HorizontalDivider()
            Text("تحديثات التطبيق", color = fg, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(updateStatus, color = fg, fontSize = 14.sp)
            OutlinedButton(onClick = checkUpdates, enabled = !updateBusy, modifier = Modifier.fillMaxWidth()) {
                Text(if (updateBusy) "جارٍ الفحص..." else "التحقق من وجود تحديث")
            }
            if (updateUrl != null) {
                Button(onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(updateUrl))) }
                        .onFailure { Toast.makeText(context, "تعذر فتح رابط التحديث", Toast.LENGTH_SHORT).show() }
                }, modifier = Modifier.fillMaxWidth()) { Text("تنزيل التحديث") }
            }
            Text("يفحص التطبيق الإصدارات المنشورة عند فتحه، ويمكنك الفحص يدويًا من هنا. إذا وُجد إصدار أحدث فسيظهر تنبيه على هذا الجهاز عند السماح بالإشعارات. تثبيت التحديث يحتاج موافقتك من Android.", color = fg.copy(alpha = 0.72f), fontSize = 14.sp)
            HorizontalDivider()
            var ownerTokenInput by remember { mutableStateOf(OwnerTokenVault.load(context).orEmpty()) }
            var ownerTokenSaved by remember { mutableStateOf(OwnerTokenVault.load(context).orEmpty().isNotBlank()) }
            var ownerBusy by remember { mutableStateOf(false) }
            var ownerPreviewUrl by remember { mutableStateOf<String?>(null) }
            var ownerStatus by remember { mutableStateOf(if (ownerTokenSaved) "تم العثور على رمز المالك المحفوظ على هذا الجهاز." else "إدارة النشر متاحة للمالك بعد إعداد صلاحية المستودع.") }
            var withdrawTag by remember { mutableStateOf("") }
            var rollbackRef by remember { mutableStateOf("") }
            val ownerScope = rememberCoroutineScope()
            fun runOwnerWorkflow(action: String, values: Map<String, String> = emptyMap()) {
                val token = OwnerTokenVault.load(context)
                if (token.isNullOrBlank() || ownerBusy) {
                    ownerStatus = "احفظ رمز المالك أولًا."
                    return
                }
                ownerBusy = true
                ownerStatus = when (action) {
                    "publish" -> "جارٍ إرسال طلب بناء ونشر التحديث..."
                    "withdraw" -> "جارٍ إرسال طلب سحب الإصدار..."
                    "test_notification" -> "جارٍ إرسال إشعار اختبار للطلاب المشتركين..."
                    else -> "جارٍ إرسال طلب استرجاع الإصدار المستقر..."
                }
                ownerScope.launch {
                    val result = dispatchStudyWorkflow(token, action, values)
                    ownerStatus = result
                    ownerPreviewUrl = if (action == "prepare") result.substringAfter("APK مباشر: ", "").takeIf { it.startsWith("https://") } else null
                    ownerBusy = false
                }
            }
            Text("إدارة نشر التحديثات للطلاب", color = fg, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(
                "إعداد المالك لمرة واحدة: أنشئ Fine-grained token، واختر المستودع STUDY-APP فقط، ثم Repository permissions ← Actions ← Read and write. لا تمنح صلاحيات أخرى. احفظ الرمز هنا؛ سيُشفّر على هذا الجهاز ولا يدخل في APK الذي تشاركه. لا ترسله في المحادثات.",
                color = fg.copy(alpha = 0.76f),
                fontSize = 14.sp
            )
            OutlinedButton(
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/settings/personal-access-tokens/new")))
                    }.onFailure { Toast.makeText(context, "تعذر فتح صفحة إعداد رمز المالك", Toast.LENGTH_SHORT).show() }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("إعداد رمز المالك مرة واحدة") }
            OutlinedTextField(
                value = ownerTokenInput,
                onValueChange = {
                    ownerTokenInput = it
                    ownerTokenSaved = it == OwnerTokenVault.load(context)
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("رمز وصول GitHub للمالك") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        runCatching {
                            OwnerTokenVault.save(context, ownerTokenInput)
                            ownerTokenSaved = true
                            FirebaseMessaging.getInstance().subscribeToTopic("study_space_owner")
                            ownerStatus = "تم حفظ رمز المالك مشفرًا على هذا الجهاز، وتم تفعيل إشعارات تجهيز النسخ على هذا الجهاز."
                        }.onFailure { ownerStatus = "تعذر حفظ الرمز. تأكد من إدخال رمز صالح." }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = ownerTokenInput.isNotBlank() && !ownerBusy
                ) { Text("حفظ الرمز") }
                OutlinedButton(
                    onClick = {
                        OwnerTokenVault.clear(context)
                        FirebaseMessaging.getInstance().unsubscribeFromTopic("study_space_owner")
                        ownerTokenInput = ""
                        ownerTokenSaved = false
                        ownerStatus = "تم مسح صلاحية المالك وإيقاف إشعارات تجهيز النسخ على هذا الجهاز."
                    },
                    enabled = ownerTokenSaved && !ownerBusy
                ) { Text("مسح الرمز") }
            }
            OutlinedButton(
                onClick = {
                    val token = OwnerTokenVault.load(context)
                    if (token.isNullOrBlank()) {
                        ownerStatus = "احفظ رمز المالك أولًا."
                    } else {
                        ownerBusy = true
                        ownerStatus = "جارٍ اختبار صلاحية النشر..."
                        ownerScope.launch {
                            val valid = verifyStudyOwnerToken(token)
                            if (valid) {
                                FirebaseMessaging.getInstance().subscribeToTopic("study_space_owner")
                                ownerStatus = "تم التحقق من صلاحية المالك وتفعيل إشعار تجهيز التحديث على هذا الجهاز."
                            } else {
                                FirebaseMessaging.getInstance().unsubscribeFromTopic("study_space_owner")
                                ownerStatus = "فشل التحقق. راجع الرمز وصلاحية Actions: Read and write وإتاحة المستودع."
                            }
                            ownerBusy = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = ownerTokenSaved && !ownerBusy
            ) { Text("اختبار صلاحية المالك") }
            OutlinedButton(
                onClick = { runOwnerWorkflow("prepare") },
                modifier = Modifier.fillMaxWidth(),
                enabled = ownerTokenSaved && !ownerBusy
            ) { Text(if (ownerBusy) "جارٍ تنفيذ العملية..." else "تجهيز تحديث للتجربة") }
            Button(
                onClick = { runOwnerWorkflow("publish") },
                modifier = Modifier.fillMaxWidth(),
                enabled = ownerTokenSaved && !ownerBusy
            ) { Text("نشر التحديث للطلاب") }
            OutlinedButton(
                onClick = { runOwnerWorkflow("test_notification") },
                modifier = Modifier.fillMaxWidth(),
                enabled = ownerTokenSaved && !ownerBusy
            ) { Text("اختبار إشعار الطلاب") }
            Text("يرسل الاختبار رسالة تجريبية إلى الأجهزة المشتركة في قناة تحديثات STUDY SPACE. لا تستخدمه إلا بعد إعداد بيانات إرسال Firebase.", color = fg.copy(alpha = 0.72f), fontSize = 13.sp)
            Text("جهّز نسخة تجريبية أولًا واختبرها على جهازك. لن تُنشر للطلاب ولن يصلهم إشعار إلا عند الضغط على «نشر التحديث للطلاب». زر النشر يبني ويفحص ثم ينشر بعد نجاح الفحوصات.", color = fg.copy(alpha = 0.72f), fontSize = 13.sp)
            OutlinedTextField(
                value = withdrawTag,
                onValueChange = { withdrawTag = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("رقم الإصدار المراد سحبه، مثال v24") }
            )
            OutlinedButton(
                onClick = { runOwnerWorkflow("withdraw", mapOf("release_tag" to withdrawTag.trim())) },
                modifier = Modifier.fillMaxWidth(),
                enabled = ownerTokenSaved && !ownerBusy && withdrawTag.isNotBlank()
            ) { Text("سحب التحديث المحدد") }
            OutlinedTextField(
                value = rollbackRef,
                onValueChange = { rollbackRef = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("وسم أو SHA لإصدار مستقر، مثال v23") }
            )
            OutlinedButton(
                onClick = { runOwnerWorkflow("rollback", mapOf("stable_ref" to rollbackRef.trim())) },
                modifier = Modifier.fillMaxWidth(),
                enabled = ownerTokenSaved && !ownerBusy && rollbackRef.isNotBlank()
            ) { Text("استرجاع إصدار مستقر") }
            Text(ownerStatus, color = if (ownerStatus.contains("فشل") || ownerStatus.contains("تعذر")) Gold else Cyan, fontSize = 14.sp)
            if (ownerPreviewUrl != null) {
                Button(onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ownerPreviewUrl))) }
                        .onFailure { Toast.makeText(context, "تعذر فتح رابط APK", Toast.LENGTH_SHORT).show() }
                }, modifier = Modifier.fillMaxWidth()) { Text("تحميل نسخة التجربة APK مباشرة") }
            }
            HorizontalDivider()
            Text("اللغة الحالية: العربية", color = fg)
            Text("صلاحيات إدارة التطبيقات والإشعارات ستحتاج موافقة صريحة، وتخضع لحدود نظام Android.", color = fg, fontSize = 14.sp)
            Text("STUDY SPACE • ${BuildConfig.VERSION_NAME}", color = Gold, fontSize = 14.sp)
        }
    }
}


}

@Composable
private fun AnimatedFocusDial(seconds: Int, progress: Float, isRest: Boolean, foreground: Color) {
    val pulse = rememberInfiniteTransition(label = "focusDialPulse")
    val scale by pulse.animateFloat(0.975f, 1.025f, infiniteRepeatable(tween(1500), RepeatMode.Reverse), label = "dialScale")
    val orbit by pulse.animateFloat(0f, 360f, infiniteRepeatable(tween(9000), RepeatMode.Restart), label = "dialOrbit")
    val accent = if (isRest) Cyan else Gold
    Box(Modifier.size(250.dp).graphicsLayer { scaleX = scale; scaleY = scale }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 13.dp.toPx()
            drawCircle(color = accent.copy(alpha = 0.08f), radius = size.minDimension * 0.48f)
            drawCircle(color = foreground.copy(alpha = 0.10f), style = Stroke(width = stroke))
            drawArc(color = accent.copy(alpha = 0.95f), startAngle = -90f, sweepAngle = 360f * progress.coerceIn(0f, 1f), useCenter = false, style = Stroke(width = stroke, cap = StrokeCap.Round))
            drawArc(color = Color.White.copy(alpha = 0.75f), startAngle = orbit, sweepAngle = 22f, useCenter = false, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        }
        Box(Modifier.size(204.dp).background(Brush.radialGradient(listOf(accent.copy(alpha = 0.18f), Color(0xFF111A2A), Color(0xFF080D17))), CircleShape).border(1.dp, accent.copy(alpha = 0.28f), CircleShape), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(if (isRest) "استراحة" else "تركيز عميق", color = foreground.copy(alpha = 0.62f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("%02d:%02d".format(seconds / 60, seconds % 60), color = accent, fontSize = 39.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                Text(if (progress >= 1f) "اكتملت الفترة" else "الوقت المتبقي", color = foreground.copy(alpha = 0.55f), fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun InstalledAppIcon(packageName: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val icon = remember(packageName) {
        runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val bitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bitmap)
            drawable.setBounds(0, 0, 96, 96)
            drawable.draw(canvas)
            bitmap.asImageBitmap()
        }.getOrNull()
    }
    if (icon != null) Image(bitmap = icon, contentDescription = null, modifier = modifier)
    else Box(modifier.background(Gold.copy(alpha = 0.16f), RoundedCornerShape(10.dp)))
}

@Composable
private fun SettingRow(label: String, value: Boolean, change: (Boolean) -> Unit, fg: Color) {
    val iconScale by animateFloatAsState(if (value) 1.08f else 1f, animationSpec = tween(220), label = "settingIconScale")
    val icon = when (label) {
        "الوضع الداكن" -> Icons.Default.DarkMode
        "صوت النقر داخل التطبيق" -> Icons.Default.VolumeUp
        else -> Icons.Default.NotificationsActive
    }
    Row(
        Modifier.fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(Gold.copy(alpha = if (value) 0.15f else 0.055f), fg.copy(alpha = 0.025f))), RoundedCornerShape(23.dp))
            .border(1.dp, if (value) Gold.copy(alpha = 0.42f) else fg.copy(alpha = 0.09f), RoundedCornerShape(23.dp))
            .padding(horizontal = 15.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(46.dp).graphicsLayer { scaleX = iconScale; scaleY = iconScale }
            .background(if (value) Gold.copy(alpha = 0.18f) else fg.copy(alpha = 0.06f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = if (value) Gold else fg.copy(alpha = 0.7f), modifier = Modifier.size(23.dp))
        }
        Column(Modifier.weight(1f).padding(horizontal = 13.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, color = fg, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(if (value) "مفعّل على هذا الجهاز" else "متوقف حاليًا", color = if (value) Gold else fg.copy(alpha = 0.48f), fontSize = 11.sp)
        }
        Switch(checked = value, onCheckedChange = change, colors = SwitchDefaults.colors(checkedThumbColor = Gold, checkedTrackColor = Cyan.copy(alpha = 0.65f)))
    }
}

private data class StudyUpdate(val versionCode: Int, val versionName: String, val apkUrl: String)

private suspend fun verifyStudyOwnerToken(token: String): Boolean = withContext(Dispatchers.IO) {
    var connection: java.net.HttpURLConnection? = null
    try {
        connection = URL("https://api.github.com/repos/zeidsherif93-hue/STUDY-APP/actions/workflows/android.yml")
            .openConnection() as java.net.HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 10000
        connection.readTimeout = 12000
        connection.setRequestProperty("Authorization", "Bearer $token")
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        connection.setRequestProperty("User-Agent", "Study-Space-Android")
        connection.responseCode == 200
    } catch (_: Exception) {
        false
    } finally {
        connection?.disconnect()
    }
}

private suspend fun dispatchStudyWorkflow(
    token: String,
    action: String,
    values: Map<String, String> = emptyMap()
): String = withContext(Dispatchers.IO) {
    var connection: java.net.HttpURLConnection? = null
    val requestedAt = System.currentTimeMillis() - 15000L
    try {
        connection = URL("https://api.github.com/repos/zeidsherif93-hue/STUDY-APP/actions/workflows/android.yml/dispatches")
            .openConnection() as java.net.HttpURLConnection
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.connectTimeout = 12000
        connection.readTimeout = 15000
        connection.setRequestProperty("Authorization", "Bearer $token")
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        connection.setRequestProperty("Content-Type", "application/json")
        connection.setRequestProperty("User-Agent", "Study-Space-Android")
        val inputs = JSONObject().put("release_action", action)
        values.forEach { (key, value) -> inputs.put(key, value) }
        val body = JSONObject().put("ref", "main").put("inputs", inputs).toString()
        connection.outputStream.use { output ->
            output.write(body.toByteArray(Charsets.UTF_8))
        }
        val responseCode = connection.responseCode
        connection.disconnect()
        connection = null
        when (responseCode) {
            204 -> pollStudyWorkflowResult(token, action, requestedAt)
            401, 403 -> "فشل الإذن: الرمز غير صالح أو لا يملك صلاحية Actions: Read and write لهذا المستودع."
            404 -> "لم يتم العثور على سير العمل. تأكد من صلاحية الرمز وإعداد المستودع."
            422 -> "رفض GitHub الطلب. راجع رقم الإصدار أو الوسم المدخل."
            else -> "لم يقبل GitHub الطلب الآن (HTTP $responseCode). راجع إعدادات الرمز وحاول مرة أخرى."
        }
    } catch (_: Exception) {
        "تعذر الاتصال بخدمة GitHub. تحقق من الإنترنت ثم أعد المحاولة."
    } finally {
        connection?.disconnect()
    }
}

private suspend fun pollStudyWorkflowResult(token: String, action: String, requestedAt: Long): String {
    repeat(50) {
        val run = withContext(Dispatchers.IO) {
            var connection: java.net.HttpURLConnection? = null
            try {
                connection = URL("https://api.github.com/repos/zeidsherif93-hue/STUDY-APP/actions/workflows/android.yml/runs?branch=main&event=workflow_dispatch&per_page=10")
                    .openConnection() as java.net.HttpURLConnection
                connection.connectTimeout = 10000
                connection.readTimeout = 12000
                connection.setRequestProperty("Authorization", "Bearer $token")
                connection.setRequestProperty("Accept", "application/vnd.github+json")
                connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                connection.setRequestProperty("User-Agent", "Study-Space-Android")
                if (connection.responseCode != 200) return@withContext null
                val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                val runs = json.optJSONArray("workflow_runs") ?: return@withContext null
                var newest: JSONObject? = null
                for (index in 0 until runs.length()) {
                    val candidate = runs.optJSONObject(index) ?: continue
                    val createdMillis = runCatching {
                        java.time.Instant.parse(candidate.optString("created_at")).toEpochMilli()
                    }.getOrDefault(0L)
                    if (createdMillis >= requestedAt) {
                        newest = candidate
                        break
                    }
                }
                newest
            } catch (_: Exception) {
                null
            } finally {
                connection?.disconnect()
            }
        }
        if (run != null && run.optString("status") == "completed") {
            if (run.optString("conclusion") == "success") {
                return when (action) {
                    "prepare" -> {
                        val previewUrl = "https://github.com/zeidsherif93-hue/STUDY-APP/releases/download/owner-preview-${run.optInt("run_number")}/app-release.apk"
                        "تم تجهيز نسخة التجربة وفحص توقيعها. لم تُنشر للطلاب. APK مباشر: $previewUrl"
                    }
                    "publish" -> "تم بناء التحديث وفحص توقيعه ونشره للطلاب بنجاح. افتح «التحقق من وجود تحديث» لتنزيل النسخة المنشورة."
                    "withdraw" -> "تم سحب الإصدار المحدد بنجاح من صفحة تنزيلات الطلاب."
                    "test_notification" -> "نجح اختبار الإشعار: قبلت Firebase رسالة الاختبار."
                    else -> "نجحت إعادة بناء الإصدار المستقر ونشره برقم إصدار أعلى."
                }
            }
            return "انتهت العملية لكن GitHub سجّل فشلًا في إحدى خطواتها. لم نعتبر التحديث منشورًا؛ راجع سجل Actions لمعرفة الخطوة الفاشلة."
        }
        kotlinx.coroutines.delay(3000)
    }
    return "تم إرسال الطلب، لكن البناء ما زال جاريًا أو تعذّر جلب نتيجته. افتح GitHub Actions للتأكد قبل اعتبار التحديث منشورًا."
}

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
