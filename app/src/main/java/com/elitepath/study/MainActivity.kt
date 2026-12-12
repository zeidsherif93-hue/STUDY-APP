package com.elitepath.study

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
    var selected by remember { mutableIntStateOf(0) }
    val titles = listOf("التركيز", "المذاكرة الذكية", "الإعدادات")
    MaterialTheme(colorScheme = darkColorScheme(background = Ink, surface = Panel, primary = Cyan, secondary = Gold)) {
        Scaffold(containerColor = Ink, bottomBar = {
            NavigationBar(containerColor = Panel) {
                NavigationBarItem(selected == 0, { selected = 0 }, icon = { Icon(Icons.Default.CenterFocusStrong, null) }, label = { Text("التركيز") })
                NavigationBarItem(selected == 1, { selected = 1 }, icon = { Icon(Icons.Default.AutoAwesome, null) }, label = { Text("المذاكرة الذكية") })
                NavigationBarItem(selected == 2, { selected = 2 }, icon = { Icon(Icons.Default.Settings, null) }, label = { Text("الإعدادات") })
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Ink, Color(0xFF172B3B)))).padding(padding).padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Text("STUDY SPACE", color = Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text(titles[selected], color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                when (selected) { 0 -> FocusHome(); 1 -> SmartStudyHome(); else -> SettingsHome() }
            }
        }
    }
}

@Composable
private fun FocusHome() {
    Text("مساحة هادئة تساعدك تبدأ وتكمل.", color = Color.LightGray)
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("جلسة تركيز جديدة", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("حدد وقت الجلسة وفترات المذاكرة والراحة والتطبيقات المسموح بها.", color = Color.LightGray)
            OutlinedButton(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text("إعداد الجلسة") }
            Text("إدارة التطبيقات والإشعارات ستحتاج أذونات واضحة من نظام Android.", color = Gold, fontSize = 12.sp)
        }
    }
}

@Composable
private fun SmartStudyHome() {
    Text("حوّل كتابك إلى تدريب منظم مبني على محتواه.", color = Color.LightGray)
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("مكتبة الكتب", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("ارفع ملف PDF لتجهيزه وتقسيمه إلى فصول ودروس.", color = Color.LightGray)
            OutlinedButton(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text("إضافة كتاب PDF") }
            Text("إنشاء الأسئلة والتصحيح الذكي يتطلب ربط خدمة معالجة آمنة.", color = Gold, fontSize = 12.sp)
        }
    }
}

@Composable
private fun SettingsHome() {
    Text("خصص تجربة المذاكرة بالطريقة المناسبة لك.", color = Color.LightGray)
    listOf("اللغة", "المظهر", "الصوت والمؤثرات", "الإشعارات", "الخصوصية والأذونات", "حول التطبيق").forEach {
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
            Text(it, Modifier.fillMaxWidth().padding(18.dp), color = Color.White)
        }
    }
}
