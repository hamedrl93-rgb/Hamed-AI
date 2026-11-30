package com.hamedai.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Base64
import java.net.HttpURLConnection
import java.net.URL
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import org.json.JSONArray
import org.json.JSONObject

private data class Reminder(val title: String, val dateTime: String)

private enum class AppPage(val title: String) {
    HOME("خانه"), AI("دستیار هوشمند"), REMINDERS("یادآوری‌ها"),
    WEBSITE("مدیریت سایت"), JOURNALISM("ابزار خبرنگاری"), IT("ابزار فناوری اطلاعات")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme { HamedAiApp() }
            }
        }
    }
}

@Composable
private fun HamedAiApp() {
    val context = LocalContext.current
    var page by remember { mutableStateOf(AppPage.HOME) }
    Scaffold(bottomBar = {
        NavigationBar {
            listOf(AppPage.HOME, AppPage.AI, AppPage.REMINDERS).forEach { item ->
                NavigationBarItem(
                    selected = page == item, onClick = { if (item == AppPage.AI) openChatGPT(context) else page = item },
                    icon = { Text(when (item) {
                        AppPage.HOME -> "⌂"; AppPage.AI -> "✦"; else -> "◷"
                    }, fontSize = 20.sp) },
                    label = { Text(item.title) }
                )
            }
        }
    }) { padding ->
        Surface(
            modifier = Modifier.fillMaxSize().padding(padding),
            color = MaterialTheme.colorScheme.background
        ) {
            when (page) {
                AppPage.HOME -> HomePage(onOpen = { if (it == AppPage.AI) openChatGPT(context) else page = it })
                AppPage.AI -> FeaturePage("دستیار هوشمند", listOf("برای گفت‌وگو، ChatGPT باز می‌شود."))
                AppPage.REMINDERS -> RemindersPage()
                AppPage.WEBSITE -> WordPressSettingsPage()
                AppPage.JOURNALISM -> JournalismPage()
                AppPage.IT -> FeaturePage("ابزار فناوری اطلاعات", listOf(
                    "راهنمای عیب‌یابی ویندوز و سخت‌افزار", "ابزارهای شبکه و IP",
                    "چک‌لیست پشتیبانی کاربران", "ثبت تجهیزات و گزارش اقدامات IT"
                ))
            }
        }
    }
}

private fun openChatGPT(context: Context) {
    val launchIntent = context.packageManager.getLaunchIntentForPackage("com.openai.chatgpt")
    if (launchIntent != null) {
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launchIntent)
    } else {
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://chatgpt.com"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(webIntent)
    }
}

@Composable
private fun HomePage(onOpen: (AppPage) -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("حامد AI", fontSize = 30.sp, color = MaterialTheme.colorScheme.primary)
        Text("دستیار هوشمند شخصی", style = MaterialTheme.typography.titleMedium)
        Text("چه کاری می‌خواهی انجام بدهی؟", style = MaterialTheme.typography.bodyLarge)
        FeatureCard("دستیار هوش مصنوعی", "گفت‌وگو و دریافت کمک هوشمند", "✦") { onOpen(AppPage.AI) }
        FeatureCard("یادآوری‌ها", "ثبت و پیگیری کارها و قرارها", "◷") { onOpen(AppPage.REMINDERS) }
        FeatureCard("مدیریت سایت", "ابزارهای مدیریت وب‌سایت و انتشار محتوا", "▣") { onOpen(AppPage.WEBSITE) }
        FeatureCard("ابزار خبرنگاری", "خبر، تیتر، لید، کپشن و تبدیل صوت به متن", "✎") { onOpen(AppPage.JOURNALISM) }
        FeatureCard("فناوری اطلاعات", "عیب‌یابی، شبکه و پشتیبانی IT", "⌘") { onOpen(AppPage.IT) }
        Text("برای گفت‌وگو با هوش مصنوعی، بخش دستیار را انتخاب کن تا ChatGPT باز شود.", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun FeatureCard(title: String, subtitle: String, icon: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(icon, fontSize = 26.sp, color = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
            Text("‹", fontSize = 24.sp)
        }
    }
}

@Composable
private fun FeaturePage(title: String, features: List<String>) {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(title, fontSize = 26.sp, color = MaterialTheme.colorScheme.primary)
        Text("امکانات این بخش به‌تدریج فعال می‌شوند.", style = MaterialTheme.typography.bodyMedium)
        features.forEach { feature ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )) { Text(feature, Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge) }
        }
    }
}

@Composable
private fun JournalismPage() {
    val context = LocalContext.current
    var headline by remember { mutableStateOf("") }
    var lead by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var showPreview by remember { mutableStateOf(false) }

    val formattedNews = buildString {
        if (headline.isNotBlank()) append("📰 ").append(headline.trim()).append("\n\n")
        if (lead.isNotBlank()) append(lead.trim()).append("\n\n")
        if (body.isNotBlank()) append(body.trim()).append("\n\n")
        append("📲 ابریشم پرس")
    }
    val wordCount = (headline + " " + lead + " " + body).trim()
        .split(Regex("\\s+")).count { it.isNotBlank() }

    fun copyText(value: String, label: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("ابزار خبرنگاری", fontSize = 26.sp, color = MaterialTheme.colorScheme.primary)
        Text("متن خبر را وارد کن و نسخه آماده انتشار را تحویل بگیر. اطلاعات فقط در همین صفحه پردازش می‌شود.",
            style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(
            value = headline, onValueChange = { headline = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("تیتر خبر") },
            placeholder = { Text("تیتر کوتاه و روشن خبر") }, minLines = 2
        )
        OutlinedTextField(
            value = lead, onValueChange = { lead = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("لید خبر") },
            placeholder = { Text("خلاصه مهم‌ترین بخش خبر در یک یا دو جمله") }, minLines = 3
        )
        OutlinedTextField(
            value = body, onValueChange = { body = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("متن اصلی خبر") },
            placeholder = { Text("متن کامل خبر را اینجا وارد کن") }, minLines = 5
        )
        Text("تعداد کلمات: $wordCount  |  تعداد نویسه‌ها: ${headline.length + lead.length + body.length}",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(
            onClick = { showPreview = true },
            enabled = headline.isNotBlank() || lead.isNotBlank() || body.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) { Text("آماده‌سازی متن انتشار") }

        if (showPreview) {
            HorizontalDivider()
            Text("پیش‌نمایش خبر", style = MaterialTheme.typography.titleLarge)
            Card(Modifier.fillMaxWidth()) {
                Text(formattedNews, Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge)
            }
            Button(onClick = { copyText(formattedNews, "خبر آماده انتشار") },
                modifier = Modifier.fillMaxWidth()) { Text("کپی متن کامل برای تلگرام") }
            OutlinedButton(
                onClick = { copyText(listOf(headline, lead).filter { it.isNotBlank() }.joinToString("\n\n"), "کپشن شبکه اجتماعی") },
                modifier = Modifier.fillMaxWidth()
            ) { Text("کپی تیتر و لید برای کپشن") }
            var publishMessage by remember { mutableStateOf("") }
            var publishing by remember { mutableStateOf(false) }
            val scope = rememberCoroutineScope()
            Button(onClick = {
                scope.launch {
                    publishing = true
                    publishMessage = try {
                        withContext(Dispatchers.IO) { publishWordPress(context, headline, lead, body) }
                    } catch (e: Exception) {
                        "خطا در ارسال: " + (e.message ?: "ارتباط برقرار نشد")
                    }
                    publishing = false
                }
            }, enabled = !publishing && headline.isNotBlank() && body.isNotBlank(),
                modifier = Modifier.fillMaxWidth()) {
                Text(if (publishing) "در حال ارسال..." else "انتشار مستقیم در سایت")
            }
            if (publishMessage.isNotBlank()) Text(publishMessage, color = MaterialTheme.colorScheme.primary)
        }
        TextButton(onClick = {
            headline = ""; lead = ""; body = ""; showPreview = false
        }, modifier = Modifier.align(Alignment.End)) { Text("پاک‌کردن فرم") }
    }
}


private fun secureWordPressPrefs(context: Context): android.content.SharedPreferences {
    val masterKey = MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
    return EncryptedSharedPreferences.create(
        context, "wordpress_secure", masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )
}

private fun wordpressAuth(username: String, password: String): String =
    Base64.encodeToString("$username:$password".toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

private fun publishWordPress(context: Context, headline: String, lead: String, body: String): String {
    val prefs = secureWordPressPrefs(context)
    val baseUrl = prefs.getString("url", "")!!.trim().trimEnd('/')
    val username = prefs.getString("username", "")!!.trim()
    val password = prefs.getString("password", "")!!.replace(" ", "")
    val leadMetaKey = prefs.getString("lead_meta_key", "")!!.trim()
    if (baseUrl.isBlank() || username.isBlank() || password.isBlank()) {
        return "ابتدا تنظیمات اتصال را در بخش مدیریت سایت ذخیره کن."
    }
    val payload = JSONObject().put("title", headline.trim())
        .put("content", body.trim()).put("excerpt", lead.trim()).put("status", "publish")
    if (leadMetaKey.isNotBlank()) payload.put("meta", JSONObject().put(leadMetaKey, lead.trim()))
    val connection = URL("$baseUrl/wp-json/wp/v2/posts").openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "POST"
        connection.connectTimeout = 8000
        connection.readTimeout = 10000
        connection.doOutput = true
        connection.setRequestProperty("Authorization", "Basic \${wordpressAuth(username, password)}")
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        connection.setRequestProperty("Accept", "application/json")
        connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        if (code in 200..299) {
            val result = JSONObject(response)
            return "خبر با موفقیت منتشر شد.\\n" + result.optString("link")
        }
        val detail = try { JSONObject(response).optString("message", response) } catch (_: Exception) { response }
        return "خطای وردپرس ($code): $detail"
    } finally { connection.disconnect() }
}

@Composable
private fun WordPressSettingsPage() {
    val context = LocalContext.current
    val prefs = remember { secureWordPressPrefs(context) }
    var siteUrl by remember { mutableStateOf(prefs.getString("url", "https://abrishampress.ir") ?: "https://abrishampress.ir") }
    var username by remember { mutableStateOf(prefs.getString("username", "") ?: "") }
    var password by remember { mutableStateOf(prefs.getString("password", "") ?: "") }
    var leadMetaKey by remember { mutableStateOf(prefs.getString("lead_meta_key", "") ?: "") }
    var message by remember { mutableStateOf("") }
    var testing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun save() {
        prefs.edit().putString("url", siteUrl.trim().trimEnd('/'))
            .putString("username", username.trim()).putString("password", password.trim())
            .putString("lead_meta_key", leadMetaKey.trim()).apply()
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("اتصال به وردپرس", fontSize = 26.sp, color = MaterialTheme.colorScheme.primary)
        Text("از Application Password استفاده کن، نه رمز اصلی حساب وردپرس. اطلاعات اتصال در حافظه رمزگذاری‌شده همین گوشی ذخیره می‌شوند.",
            style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(siteUrl, { siteUrl = it }, Modifier.fillMaxWidth(),
            label = { Text("نشانی سایت") }, singleLine = true)
        OutlinedTextField(username, { username = it }, Modifier.fillMaxWidth(),
            label = { Text("نام کاربری وردپرس") }, singleLine = true)
        OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(),
            label = { Text("Application Password") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation())
        OutlinedTextField(leadMetaKey, { leadMetaKey = it }, Modifier.fillMaxWidth(),
            label = { Text("کلید فنی فیلد اختصاصی لید (اختیاری)") }, singleLine = true)
        Button(onClick = { save(); message = "تنظیمات به‌صورت رمزگذاری‌شده ذخیره شد." },
            enabled = siteUrl.startsWith("https://") && username.isNotBlank() && password.isNotBlank(),
            modifier = Modifier.fillMaxWidth()) { Text("ذخیره تنظیمات") }
        OutlinedButton(onClick = {
            save()
            scope.launch {
                testing = true
                message = try {
                    withContext(Dispatchers.IO) { testWordPressConnection(context) }
                } catch (e: Exception) {
                    "ارتباط برقرار نشد: " + (e.message ?: "خطای ناشناخته")
                } finally {
                    testing = false
                }
            }
        }, enabled = !testing && siteUrl.startsWith("https://") && username.isNotBlank() && password.isNotBlank(),
            modifier = Modifier.fillMaxWidth()) {
            Text(if (testing) "در حال بررسی..." else "بررسی اتصال")
        }
        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)
        Text("ساخت رمز: پیشخوان وردپرس ← کاربران ← شناسنامه ← Application Passwords. یک رمز جداگانه با نام Hamed AI بساز.",
            style = MaterialTheme.typography.bodySmall)
        Text("فعلاً لید در خلاصه وردپرس (Excerpt) قرار می‌گیرد. برای ثبت در کادر اختصاصی لید، کلید فنی آن باید مشخص شود.",
            style = MaterialTheme.typography.bodySmall)
    }
}

private fun testWordPressConnection(context: Context): String {
    val prefs = secureWordPressPrefs(context)
    val baseUrl = prefs.getString("url", "")!!.trim().trimEnd('/')
    val username = prefs.getString("username", "")!!.trim()
    val password = prefs.getString("password", "")!!.replace(" ", "")
    val connection = URL("$baseUrl/wp-json/wp/v2/users/me?context=edit").openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "GET"
        connection.connectTimeout = 8000
        connection.readTimeout = 10000
        connection.setRequestProperty("Authorization", "Basic \${wordpressAuth(username, password)}")
        connection.setRequestProperty("Accept", "application/json")
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        if (code in 200..299) return "اتصال موفق است: " + JSONObject(response).optString("name", username)
        val detail = try { JSONObject(response).optString("message", response) } catch (_: Exception) { response }
        return "اتصال ناموفق ($code): $detail"
    } finally { connection.disconnect() }
}

@Composable
private fun RemindersPage() {
    val context = LocalContext.current
    val reminders = remember { mutableStateListOf<Reminder>().apply { addAll(loadReminders(context)) } }
    var title by remember { mutableStateOf("") }
    var dateTime by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("یادآوری‌ها", fontSize = 26.sp, color = MaterialTheme.colorScheme.primary)
        Text("یادآوری‌ها فعلاً روی همین گوشی ذخیره می‌شوند.", style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(value = title, onValueChange = { title = it }, modifier = Modifier.fillMaxWidth(),
            label = { Text("عنوان یادآوری") }, singleLine = true)
        OutlinedTextField(value = dateTime, onValueChange = { dateTime = it }, modifier = Modifier.fillMaxWidth(),
            label = { Text("تاریخ و ساعت (مثلاً ۱۴۰۵/۰۹/۱۵ - ۱۰:۳۰)") }, singleLine = true)
        Button(onClick = {
            if (title.isNotBlank()) {
                reminders.add(Reminder(title.trim(), dateTime.trim()))
                saveReminders(context, reminders)
                title = ""; dateTime = ""
            }
        }, enabled = title.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("ثبت یادآوری") }

        if (reminders.isEmpty()) Text("هنوز یادآوری‌ای ثبت نکرده‌ای.")
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(reminders) { index, reminder ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(reminder.title, style = MaterialTheme.typography.titleMedium)
                            if (reminder.dateTime.isNotBlank()) Text(reminder.dateTime,
                                style = MaterialTheme.typography.bodySmall)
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

private fun loadReminders(context: Context): List<Reminder> {
    return try {
        val raw = context.getSharedPreferences("hamed_ai", Context.MODE_PRIVATE)
            .getString("reminders", "[]") ?: "[]"
        val array = JSONArray(raw)
        (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            Reminder(item.optString("title"), item.optString("dateTime"))
        }
    } catch (_: Exception) { emptyList() }
}

private fun saveReminders(context: Context, reminders: List<Reminder>) {
    val array = JSONArray()
    reminders.forEach { array.put(JSONObject().put("title", it.title).put("dateTime", it.dateTime)) }
    context.getSharedPreferences("hamed_ai", Context.MODE_PRIVATE)
        .edit().putString("reminders", array.toString()).apply()
}
