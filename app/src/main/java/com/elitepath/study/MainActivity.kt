package com.elitepath.study

import android.net.Uri
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.os.Bundle
import androidx.activity.ComponentActivity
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val Ink = Color(0xFF101522)
private val Panel = Color(0xFF1B2435)
private val Cyan = Color(0xFF55D6C2)
private val Gold = Color(0xFFFFC76A)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { StudyApp() }
    }
}

@Composable
private fun StudyApp() {
    var page by remember { mutableIntStateOf(0) }
    var dark by remember { mutableStateOf(true) }
    var sound by remember { mutableStateOf(true) }
    var alerts by remember { mutableStateOf(true) }
    val bg = if (dark) Ink else Color(0xFFF2F5F8)
    val panel = if (dark) Panel else Color.White
    val fg = if (dark) Color.White else Color(0xFF172033)
    MaterialTheme(colorScheme = if (dark) darkColorScheme(primary = Cyan, secondary = Gold, background = bg, surface = panel) else lightColorScheme(primary = Color(0xFF087F78), background = bg, surface = panel)) {
        Scaffold(containerColor = bg, bottomBar = {
            NavigationBar(containerColor = panel) {
                NavigationBarItem(page == 0, { page = 0 }, icon = { Icon(Icons.Default.CenterFocusStrong, null) }, label = { Text("التركيز") })
                NavigationBarItem(page == 1, { page = 1 }, icon = { Icon(Icons.Default.AutoAwesome, null) }, label = { Text("المذاكرة الذكية") })
                NavigationBarItem(page == 2, { page = 2 }, icon = { Icon(Icons.Default.Settings, null) }, label = { Text("الإعدادات") })
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(bg, if (dark) Color(0xFF172B3B) else Color(0xFFE6F0F4)))).padding(padding).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Text("STUDY SPACE", color = Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text(listOf("التركيز", "المذاكرة الذكية", "الإعدادات")[page], color = fg, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                when (page) {
                    0 -> FocusScreen(panel, fg)
                    1 -> PdfScreen(panel, fg)
                    else -> SettingsScreen(panel, fg, dark, { dark = it }, sound, { sound = it }, alerts, { alerts = it })
                }
            }
        }
    }
}

@Composable
private fun FocusScreen(panel: Color, fg: Color) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("study_focus", 0) }
    var allowedApps by remember { mutableStateOf(prefs.getStringSet("allowed_apps", emptySet())?.toSet() ?: emptySet()) }
    var showApps by remember { mutableStateOf(false) }
    val installedApps = remember { context.packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), PackageManager.MATCH_ALL).map { it.activityInfo.packageName to it.loadLabel(context.packageManager).toString() }.filter { it.first != context.packageName }.distinctBy { it.first }.sortedBy { it.second.lowercase() } }
    var study by remember { mutableIntStateOf(25) }
    var rest by remember { mutableIntStateOf(5) }
    var rounds by remember { mutableIntStateOf(4) }
    var continuous by remember { mutableStateOf(false) }
    var seconds by remember { mutableIntStateOf(1500) }
    var active by remember { mutableStateOf(false) }
    var onRest by remember { mutableStateOf(false) }
    var done by remember { mutableIntStateOf(0) }
    var config by remember { mutableStateOf(false) }
    LaunchedEffect(active) { prefs.edit().putBoolean("focus_active", active).apply() }
    LaunchedEffect(active, seconds) {
        if (active && seconds > 0) {
            delay(1000)
            seconds = (seconds - 1).coerceAtLeast(0)
        } else if (active && seconds == 0) {
            active = false
            if (onRest) {
                onRest = false
                seconds = study * 60
            } else {
                done++
                if (continuous || done >= rounds) {
                    onRest = false
                    seconds = study * 60
                } else {
                    onRest = true
                    seconds = rest * 60
                }
            }
        }
    }
    Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("التطبيقات المسموح بها", color = fg, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("اختار التطبيقات اللي تقدر تستخدمها أثناء الجلسة، مثل YouTube أو المتصفح.", color = fg)
            OutlinedButton(onClick = { showApps = true }, modifier = Modifier.fillMaxWidth()) { Text("اختيار التطبيقات (" + allowedApps.size + ")") }
            if (allowedApps.isNotEmpty()) installedApps.filter { it.first in allowedApps }.forEach { app -> Text("✓ " + app.second, color = Cyan) }
            Text(if (onRest) "وقت الراحة" else "جلسة التركيز", color = fg, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Text("%02d:%02d".format(seconds / 60, seconds % 60), color = Gold, fontSize = 48.sp, fontWeight = FontWeight.Bold)
            Text("الفترات المكتملة: " + done, color = fg)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { active = !active }, modifier = Modifier.weight(1f)) { Text(if (active) "إيقاف مؤقت" else "ابدأ") }
                OutlinedButton(onClick = { active = false; onRest = false; seconds = study * 60; done = 0 }, modifier = Modifier.weight(1f)) { Text("إعادة") }
            }
            OutlinedButton(onClick = { config = true }, modifier = Modifier.fillMaxWidth()) { Text("إعداد الجلسة") }
        }
    }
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
                            allowedApps = if (checked) allowedApps + app.first else allowedApps - app.first
                            prefs.edit().putStringSet("allowed_apps", allowedApps.toSet()).apply()
                        })
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { showApps = false }) { Text("تم") } },
        dismissButton = { TextButton(onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) { Text("تفعيل قفل التركيز") } }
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
        confirmButton = { Button(onClick = { config = false; active = false; onRest = false; seconds = study * 60; done = 0 }) { Text("حفظ") } }
    )
}

@Composable
private fun PdfScreen(panel: Color, fg: Color) {
    var pdf by remember { mutableStateOf<Uri?>(null) }
    var mcq by remember { mutableIntStateOf(10) }
    var essay by remember { mutableIntStateOf(2) }
    var grade by remember { mutableStateOf("الثالث الثانوي") }
    var term by remember { mutableStateOf("الفصل الدراسي الأول") }
    var expanded by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { pdf = it }
    Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("مكتبة الكتب", color = fg, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Text("اختر كتاب PDF من جهازك.", color = fg)
            Button(onClick = { picker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) { Text("اختيار ملف PDF") }
            if (pdf != null) Text("تم اختيار ملف: " + (pdf?.lastPathSegment ?: "PDF"), color = Cyan)
            HorizontalDivider()
            Text("الصف الدراسي", color = fg)
            Box {
                OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text(grade) }
                DropdownMenu(expanded, { expanded = false }) {
                    listOf("الأول الثانوي", "الثاني الثانوي", "الثالث الثانوي").forEach { item -> DropdownMenuItem(text = { Text(item) }, onClick = { grade = item; expanded = false }) }
                }
            }
            Text("الفصل الدراسي", color = fg)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(term.endsWith("الأول"), { term = "الفصل الدراسي الأول" }, label = { Text("الأول") })
                FilterChip(term.endsWith("الثاني"), { term = "الفصل الدراسي الثاني" }, label = { Text("الثاني") })
            }
            Text("أسئلة الاختيار من متعدد: " + mcq, color = fg)
            Slider(mcq.toFloat(), { mcq = it.toInt() }, valueRange = 0f..50f, steps = 49)
            Text("الأسئلة المقالية: " + essay, color = fg)
            Slider(essay.toFloat(), { essay = it.toInt() }, valueRange = 0f..20f, steps = 19)
            Text("اختيار الملف وضبط إعدادات التدريب متاحان. قراءة محتوى PDF وتوليد الأسئلة وتصحيحها بالذكاء الاصطناعي تحتاج خدمة خلفية آمنة، ولم يتم الادعاء بتفعيلها بعد.", color = Gold, fontSize = 12.sp)
        }
    }
}

@Composable
private fun SettingsScreen(panel: Color, fg: Color, dark: Boolean, setDark: (Boolean) -> Unit, sound: Boolean, setSound: (Boolean) -> Unit, alerts: Boolean, setAlerts: (Boolean) -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("تخصيص التجربة", color = fg, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            SettingRow("الوضع الداكن", dark, setDark, fg)
            SettingRow("الأصوات والمؤثرات", sound, setSound, fg)
            SettingRow("التنبيهات", alerts, setAlerts, fg)
            HorizontalDivider()
            Text("اللغة الحالية: العربية", color = fg)
            Text("صلاحيات إدارة التطبيقات والإشعارات ستحتاج موافقة صريحة، وتخضع لحدود نظام Android.", color = fg, fontSize = 13.sp)
            Text("STUDY SPACE • 0.1.0", color = Gold, fontSize = 12.sp)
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
