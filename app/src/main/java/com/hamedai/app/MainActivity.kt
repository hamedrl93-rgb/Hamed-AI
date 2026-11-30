package com.hamedai.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

private data class ChatMessage(val text: String, val fromUser: Boolean)
private data class Reminder(val title: String, val dateTime: String)

private enum class AppPage(val title: String) {
    HOME("خانه"),
    AI("دستیار هوشمند"),
    REMINDERS("یادآوری‌ها"),
    WEBSITE("مدیریت سایت"),
    JOURNALISM("ابزار خبرنگاری"),
    IT("ابزار فناوری اطلاعات")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme {
                    HamedAiApp()
                }
            }
        }
    }
}

@Composable
private fun HamedAiApp() {
    var page by remember { mutableStateOf(AppPage.HOME) }
    Scaffold(
        bottomBar = {
            NavigationBar {
                listOf(AppPage.HOME, AppPage.AI, AppPage.REMINDERS).forEach { item ->
                    NavigationBarItem(
                        selected = page == item,
                        onClick = { page = item },
                        icon = { Text(when (item) {
                            AppPage.HOME -> "⌂"
                            AppPage.AI -> "✦"
                            else -> "◷"
                        }, fontSize = 20.sp) },
                        label = { Text(item.title) }
                    )
                }
            }
        }
    ) { padding ->
        Surface(
            modifier = Modifier.fillMaxSize().padding(padding),
            color = MaterialTheme.colorScheme.background
        ) {
            when (page) {
                AppPage.HOME -> HomePage(onOpen = { page = it })
                AppPage.AI -> ChatPage()
                AppPage.REMINDERS -> RemindersPage()
                AppPage.WEBSITE -> FeaturePage(
                    "مدیریت سایت",
                    listOf("مدیریت مطالب و نوشته‌ها", "آماده‌سازی خبر برای انتشار", "مدیریت تصاویر و دسته‌بندی‌ها", "اتصال امن به وردپرس در مرحله بعد")
                )
                AppPage.JOURNALISM -> FeaturePage(
                    "ابزار خبرنگاری",
                    listOf("تنظیم و بازنویسی خبر", "تیتر و لید خبری", "خلاصه‌سازی متن", "تبدیل گفتار و فایل صوتی به متن", "آماده‌سازی کپشن شبکه‌های اجتماعی")
                )
                AppPage.IT -> FeaturePage(
                    "ابزار فناوری اطلاعات",
                    listOf("راهنمای عیب‌یابی ویندوز و سخت‌افزار", "ابزارهای شبکه و IP", "چک‌لیست پشتیبانی کاربران", "ثبت تجهیزات و گزارش اقدامات IT")
                )
            }
        }
    }
}

@Composable
private fun HomePage(onOpen: (AppPage) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("حامد AI", fontSize = 30.sp, color = MaterialTheme.colorScheme.primary)
        Text("دستیار هوشمند شخصی", style = MaterialTheme.typography.titleMedium)
        Text("چه کاری می‌خواهی انجام بدهی؟", style = MaterialTheme.typography.bodyLarge)
        FeatureCard("دستیار هوش مصنوعی", "گفت‌وگو و دریافت کمک هوشمند", "✦") { onOpen(AppPage.AI) }
        FeatureCard("یادآوری‌ها", "ثبت و پیگیری کارها و قرارها", "◷") { onOpen(AppPage.REMINDERS) }
        FeatureCard("مدیریت سایت", "ابزارهای مدیریت وب‌سایت و انتشار محتوا", "▣") { onOpen(AppPage.WEBSITE) }
        FeatureCard("ابزار خبرنگاری", "خبر، تیتر، لید، کپشن و تبدیل صوت به متن", "✎") { onOpen(AppPage.JOURNALISM) }
        FeatureCard("فناوری اطلاعات", "عیب‌یابی، شبکه و پشتیبانی IT", "⌘") { onOpen(AppPage.IT) }
        Text(
            "نسخه فعلی در حال توسعه است؛ قابلیت اتصال آنلاین هوش مصنوعی و سرویس‌های سایت در مراحل بعد اضافه می‌شود.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun FeatureCard(title: String, subtitle: String, icon: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(icon, fontSize = 26.sp, color = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
            Text("‹", fontSize = 24.sp)
        }
    }
}

@Composable
private fun FeaturePage(title: String, features: List<String>) {
    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(title, fontSize = 26.sp, color = MaterialTheme.colorScheme.primary)
        Text("امکانات این بخش به‌تدریج فعال می‌شوند.", style = MaterialTheme.typography.bodyMedium)
        features.forEach { feature ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Text(feature, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun ChatPage() {
    val messages = remember {
        mutableStateListOf(ChatMessage("سلام! من حامد AI هستم. چطور می‌توانم کمکت کنم؟", false))
    }
    var input by remember { mutableStateOf("") }
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("دستیار هوشمند", fontSize = 25.sp, color = MaterialTheme.colorScheme.primary)
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(messages) { _, message ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (message.fromUser) Arrangement.Start else Arrangement.End
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(0.88f),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (message.fromUser) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.secondaryContainer
                        )
                    ) {
                        Text(message.text, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("پیامت را بنویس...") },
                maxLines = 3
            )
            Button(
                onClick = {
                    val sent = input.trim()
                    if (sent.isNotEmpty()) {
                        messages.add(ChatMessage(sent, true))
                        messages.add(ChatMessage("پیامت دریافت شد. اتصال آنلاین به هوش مصنوعی را در مرحله بعد فعال می‌کنیم.", false))
                        input = ""
                    }
                },
                enabled = input.isNotBlank()
            ) { Text("ارسال") }
        }
    }
}

@Composable
private fun RemindersPage() {
    val context = LocalContext.current
    val reminders = remember { mutableStateListOf<Reminder>().apply { addAll(loadReminders(context)) } }
    var title by remember { mutableStateOf("") }
    var dateTime by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("یادآوری‌ها", fontSize = 26.sp, color = MaterialTheme.colorScheme.primary)
        Text("یادآوری‌ها فعلاً روی همین گوشی ذخیره می‌شوند.", style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("عنوان یادآوری") },
            singleLine = true
        )
        OutlinedTextField(
            value = dateTime,
            onValueChange = { dateTime = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("تاریخ و ساعت (مثلاً ۱۴۰۵/۰۹/۱۵ - ۱۰:۳۰)") },
            singleLine = true
        )
        Button(
            onClick = {
                if (title.isNotBlank()) {
                    reminders.add(Reminder(title.trim(), dateTime.trim()))
                    saveReminders(context, reminders)
                    title = ""
                    dateTime = ""
                }
            },
            enabled = title.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) { Text("ثبت یادآوری") }

        if (reminders.isEmpty()) {
            Text("هنوز یادآوری‌ای ثبت نکرده‌ای.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(reminders) { index, reminder ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(reminder.title, style = MaterialTheme.typography.titleMedium)
                                if (reminder.dateTime.isNotBlank()) {
                                    Text(reminder.dateTime, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            TextButton(onClick = {
                                reminders.removeAt(index)
                                saveReminders(context, reminders)
                            }) { Text("حذف") }
                        }
                    }
                }
            }
        }
    }
}

private fun loadReminders(context: Context): List<Reminder> {
    return try {
        val raw = context.getSharedPreferences("hamed_ai", Context.MODE_PRIVATE)
            .getString("reminders", "[]") ?: "[]"
        val array = JSONArray(raw)
        (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            Reminder(item.optString("title"), item.optString("dateTime"))
        }
    } catch (_: Exception) {
        emptyList()
    }
}

private fun saveReminders(context: Context, reminders: List<Reminder>) {
    val array = JSONArray()
    reminders.forEach { reminder ->
        array.put(JSONObject().put("title", reminder.title).put("dateTime", reminder.dateTime))
    }
    context.getSharedPreferences("hamed_ai", Context.MODE_PRIVATE)
        .edit().putString("reminders", array.toString()).apply()
}
