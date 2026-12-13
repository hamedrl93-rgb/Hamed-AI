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
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Locale
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import org.json.JSONArray
import org.json.JSONObject

private data class Reminder(val title: String, val dateTime: String)
private data class WpCategory(val id: Int, val name: String)

private data class TelegramMessage(
    val dialogId: Long,
    val messageId: Long,
    val senderId: Long?,
    val text: String,
    val date: String
)

private enum class AppPage(val title: String) {
    HOME("خانه"), AI("دستیار هوشمند"), REMINDERS("یادآوری‌ها"),
    TELEGRAM("دستیار تلگرام"),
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
                AppPage.TELEGRAM -> TelegramPage()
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
    Column(Modifier.fillMaxSize().background(Color(0xFFF2F8FF)).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFE7F5FF))) {
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("حامد AI", fontSize = 30.sp, color = Color(0xFF07366F))
                    Text("دستیار هوشمند شخصی", color = Color(0xFF24517D))
                    Text("همراه هوشمند کار و زندگی شما", style = MaterialTheme.typography.bodySmall, color = Color(0xFF47749B))
                }
                Text("🤖", fontSize = 58.sp)
            }
        }
        Card(shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF07366F))) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("داشبورد حامد", color = Color.White, style = MaterialTheme.typography.titleLarge)
                Text("امروز چه کاری در برنامه داری؟", color = Color(0xFFD8EEFF))
                Text(SimpleDateFormat("EEEE، dd MMMM yyyy", Locale("fa")).format(Calendar.getInstance().time),
                    color = Color.White, fontSize = 19.sp)
                Text(SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Calendar.getInstance().time),
                    color = Color(0xFF65E6F2), fontSize = 30.sp)
            }
        }
        Text("دسترسی‌های سریع", fontSize = 22.sp, color = Color(0xFF07366F))
        FeatureCard("دستیار هوشمند", "گفت‌وگو با ChatGPT", "🤖") { onOpen(AppPage.AI) }
        FeatureCard("یادآوری‌ها", "ثبت و پیگیری کارها و قرارها", "⏰") { onOpen(AppPage.REMINDERS) }
        FeatureCard("دستیار تلگرام", "مدیریت و هوشمندسازی گفتگوهای تلگرام", "✈") { onOpen(AppPage.TELEGRAM) }
        FeatureCard("مدیریت سایت", "مدیریت و انتشار محتوای وردپرس", "⚙") { onOpen(AppPage.WEBSITE) }
        FeatureCard("اخبار و رسانه", "ابزار خبرنگاری و تولید محتوا", "▤") { onOpen(AppPage.JOURNALISM) }
        FeatureCard("ابزارهای کاربردی", "شبکه، عیب‌یابی و پشتیبانی IT", "🛠") { onOpen(AppPage.IT) }
        Text("حامد AI  •  نسخه شخصی", color = Color(0xFF6685A4), style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun FeatureCard(title: String, subtitle: String, icon: String, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Surface(shape = RoundedCornerShape(50), color = Color(0xFFE1F4FF)) {
                Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                    Text(icon, fontSize = 27.sp, color = Color(0xFF087CA8))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Color(0xFF092F5C))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color(0xFF65809C))
            }
            Text("‹", fontSize = 27.sp, color = Color(0xFF078EBA))
        }
    }
}

@Composable
private fun FeaturePage(title: String, features: List<String>) {
    Column(Modifier.fillMaxSize().background(Color(0xFFF2F8FF)).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PageBanner(title, "ابزارهای هوشمند حامد AI")
        Text("امکانات این بخش", style = MaterialTheme.typography.titleLarge, color = Color(0xFF07366F))
        features.forEach { feature ->
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(3.dp)) {
                Text("•  $feature", Modifier.padding(18.dp), style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFF173B61))
            }
        }
    }
}

@Composable
private fun PageBanner(title: String, subtitle: String) {
    Card(shape = RoundedCornerShape(25.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF0B477E))) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("حامد AI", color = Color(0xFF8DEBFA), style = MaterialTheme.typography.labelLarge)
            Text(title, color = Color.White, fontSize = 25.sp)
            Text(subtitle, color = Color(0xFFD9EDFF), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun JournalismPage() {
    val context = LocalContext.current
    var headline by remember { mutableStateOf("") }
    var lead by remember { mutableStateOf("") }
    var bodyValue by remember { mutableStateOf(TextFieldValue("")) }
    var showPreview by remember { mutableStateOf(false) }
    var showImageDialog by remember { mutableStateOf(false) }
    var imageUrl by remember { mutableStateOf("") }
    var categories by remember { mutableStateOf<List<WpCategory>>(emptyList()) }
    var selectedIds by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var categoryMessage by remember { mutableStateOf("برای دریافت دسته‌بندی‌ها، دکمه دریافت را بزن.") }
    var loadingCategories by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val body = bodyValue.text

    fun copyText(value: String, label: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
    }
    fun loadCategories() {
        scope.launch {
            loadingCategories = true
            try {
                categories = withContext(Dispatchers.IO) { fetchWordPressCategories(context) }
                categoryMessage = if (categories.isEmpty()) "دسته‌بندی‌ای پیدا نشد." else "دسته‌بندی‌ها دریافت شدند."
            } catch (e: Exception) { categoryMessage = "خطا در دریافت دسته‌بندی‌ها: " + (e.message ?: "") }
            loadingCategories = false
        }
    }
    val formattedNews = buildString {
        if (headline.isNotBlank()) append("📰 ").append(headline.trim()).append("\n\n")
        if (lead.isNotBlank()) append(lead.trim()).append("\n\n")
        if (body.isNotBlank()) append(body.trim()).append("\n\n")
        append("📲 ابریشم پرس")
    }
    val wordCount = (headline + " " + lead + " " + body).trim().split(Regex("\\s+")).count { it.isNotBlank() }

    Column(Modifier.fillMaxSize().background(Color(0xFFF2F8FF)).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PageBanner("ابزار خبرنگاری", "تولید، آماده‌سازی و انتشار خبر")
        OutlinedTextField(headline, { headline = it }, Modifier.fillMaxWidth(),
            label = { Text("تیتر خبر") }, minLines = 2)
        OutlinedTextField(lead, { lead = it }, Modifier.fillMaxWidth(),
            label = { Text("لید خبر") }, minLines = 3)
        OutlinedTextField(bodyValue, { bodyValue = it }, Modifier.fillMaxWidth(),
            label = { Text("متن اصلی خبر") },
            placeholder = { Text("متن خبر را وارد کن؛ مکان‌نما را در محل درج تصویر قرار بده.") }, minLines = 7)
        OutlinedButton(onClick = { showImageDialog = true }, modifier = Modifier.fillMaxWidth()) {
            Text("＋ افزودن تصویر در محل مکان‌نما")
        }
        Text("لینک مستقیم تصویر در همان نقطه درج می‌شود و هنگام انتشار به تصویر قابل نمایش در وردپرس تبدیل خواهد شد.",
            style = MaterialTheme.typography.bodySmall)
        HorizontalDivider()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("دسته‌بندی‌های خبر", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            OutlinedButton(onClick = { loadCategories() }, enabled = !loadingCategories) {
                Text(if (loadingCategories) "دریافت..." else "دریافت دسته‌بندی‌ها")
            }
        }
        if (categoryMessage.isNotBlank()) Text(categoryMessage, style = MaterialTheme.typography.bodySmall)
        categories.forEach { cat ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = selectedIds.contains(cat.id), onCheckedChange = { checked ->
                    selectedIds = if (checked) selectedIds + cat.id else selectedIds - cat.id
                })
                Text(cat.name)
            }
        }
        Text("تعداد کلمات: $wordCount | تعداد نویسه‌ها: \${headline.length + lead.length + body.length}",
            style = MaterialTheme.typography.bodySmall)
        Button(onClick = { showPreview = true },
            enabled = headline.isNotBlank() || lead.isNotBlank() || body.isNotBlank(),
            modifier = Modifier.fillMaxWidth()) { Text("آماده‌سازی متن انتشار") }
        if (showPreview) {
            HorizontalDivider()
            Text("پیش‌نمایش خبر", style = MaterialTheme.typography.titleLarge)
            Card(Modifier.fillMaxWidth()) { Text(formattedNews, Modifier.padding(16.dp)) }
            Button(onClick = { copyText(formattedNews, "خبر آماده انتشار") }, modifier = Modifier.fillMaxWidth()) {
                Text("کپی متن کامل برای تلگرام")
            }
            OutlinedButton(onClick = {
                copyText(listOf(headline, lead).filter { it.isNotBlank() }.joinToString("\n\n"), "کپشن شبکه اجتماعی")
            }, modifier = Modifier.fillMaxWidth()) { Text("کپی تیتر و لید برای کپشن") }
            var publishMessage by remember { mutableStateOf("") }
            var publishing by remember { mutableStateOf(false) }
            Button(onClick = {
                scope.launch {
                    publishing = true
                    publishMessage = try {
                        withContext(Dispatchers.IO) { publishWordPress(context, headline, lead, body, selectedIds) }
                    } catch (e: Exception) { "خطا در ارسال: " + (e.message ?: "ارتباط برقرار نشد") }
                    publishing = false
                }
            }, enabled = !publishing && headline.isNotBlank() && body.isNotBlank(),
                modifier = Modifier.fillMaxWidth()) {
                Text(if (publishing) "در حال ارسال..." else "انتشار مستقیم در سایت")
            }
            if (publishMessage.isNotBlank()) Text(publishMessage, color = MaterialTheme.colorScheme.primary)
        }
        TextButton(onClick = {
            headline = ""; lead = ""; bodyValue = TextFieldValue(""); showPreview = false; selectedIds = emptySet()
        }, modifier = Modifier.align(Alignment.End)) { Text("پاک‌کردن فرم") }
    }
    if (showImageDialog) {
        AlertDialog(onDismissRequest = { showImageDialog = false }, title = { Text("افزودن تصویر") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("مکان‌نما را در محل دلخواه متن قرار بده و لینک مستقیم تصویر را وارد کن.")
                    OutlinedTextField(imageUrl, { imageUrl = it }, label = { Text("لینک مستقیم تصویر") },
                        placeholder = { Text("https://example.com/image.jpg") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val url = imageUrl.trim()
                    if (url.startsWith("https://") || url.startsWith("http://")) {
                        val old = bodyValue.text
                        val cursor = bodyValue.selection.start.coerceIn(0, old.length)
                        val marker = "![تصویر]($url)"
                        val before = if (cursor > 0 && old.getOrNull(cursor - 1) != '\n') "\n\n" else ""
                        val after = if (cursor < old.length && old.getOrNull(cursor) != '\n') "\n\n" else ""
                        val next = old.substring(0,cursor) + before + marker + after + old.substring(cursor)
                        bodyValue = TextFieldValue(next, TextRange(cursor + before.length + marker.length + after.length))
                        imageUrl = ""; showImageDialog = false
                    }
                }, enabled = imageUrl.trim().startsWith("https://") || imageUrl.trim().startsWith("http://")) {
                    Text("درج در محل مکان‌نما")
                }
            },
            dismissButton = { TextButton(onClick = { showImageDialog = false }) { Text("انصراف") } })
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

private fun publishWordPress(context: Context, headline: String, lead: String, body: String, categoryIds: Set<Int> = emptySet()): String {
    val prefs = secureWordPressPrefs(context)
    val baseUrl = prefs.getString("url", "")!!.trim().trimEnd('/')
    val username = prefs.getString("username", "")!!.trim()
    val password = prefs.getString("password", "")!!.replace(" ", "")
    val leadMetaKey = prefs.getString("lead_meta_key", "")!!.trim()
    if (baseUrl.isBlank() || username.isBlank() || password.isBlank()) {
        return "ابتدا تنظیمات اتصال را در بخش مدیریت سایت ذخیره کن."
    }
    val payload = JSONObject().put("title", headline.trim())
        .put("content", convertImageMarkdownToHtml(body.trim())).put("excerpt", lead.trim()).put("status", "publish")
    if (categoryIds.isNotEmpty()) {
        val ids = JSONArray()
        categoryIds.forEach { ids.put(it) }
        payload.put("categories", ids)
    }
    if (leadMetaKey.isNotBlank()) payload.put("meta", JSONObject().put(leadMetaKey, lead.trim()))
    val connection = URL("$baseUrl/wp-json/wp/v2/posts").openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "POST"
        connection.connectTimeout = 8000
        connection.readTimeout = 10000
        connection.doOutput = true
        connection.setRequestProperty("Authorization", "Basic ${wordpressAuth(username, password)}")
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
    Column(Modifier.fillMaxSize().background(Color(0xFFF2F8FF)).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PageBanner("مدیریت سایت", "اتصال امن و مدیریت انتشار وردپرس")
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


private fun convertImageMarkdownToHtml(text: String): String {
    val pattern = Regex("!\\[([^\\]]*)\\]\\((https?://[^\\s)]+)\\)")
    return pattern.replace(text) { m ->
        val alt = m.groupValues[1].replace("&", "&amp;").replace("\"", "&quot;")
        val url = m.groupValues[2].replace("&", "&amp;").replace("\"", "&quot;")
        "<figure class=\"wp-block-image\"><img src=\"$url\" alt=\"$alt\" /></figure>"
    }.replace("\n", "<br />\n")
}

private fun fetchWordPressCategories(context: Context): List<WpCategory> {
    val prefs = secureWordPressPrefs(context)
    val base = prefs.getString("url", "")!!.trim().trimEnd('/')
    val user = prefs.getString("username", "")!!.trim()
    val pass = prefs.getString("password", "")!!.replace(" ", "")
    if (base.isBlank() || user.isBlank() || pass.isBlank()) throw IllegalStateException("ابتدا تنظیمات وردپرس را ذخیره کن.")
    val c = URL("$base/wp-json/wp/v2/categories?per_page=100&hide_empty=false&context=edit").openConnection() as HttpURLConnection
    try {
        c.requestMethod = "GET"; c.connectTimeout = 8000; c.readTimeout = 10000
        c.setRequestProperty("Authorization", "Basic ${wordpressAuth(user, pass)}")
        c.setRequestProperty("Accept", "application/json")
        val code = c.responseCode
        val stream = if (code in 200..299) c.inputStream else c.errorStream
        val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        if (code !in 200..299) {
            val detail = try { JSONObject(response).optString("message", response) } catch (_: Exception) { response }
            throw IllegalStateException("وردپرس ($code): $detail")
        }
        val arr = JSONArray(response)
        return (0 until arr.length()).mapNotNull { i ->
            val item = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = item.optInt("id", 0); val name = item.optString("name", "").trim()
            if (id > 0 && name.isNotBlank()) WpCategory(id, name) else null
        }
    } finally { c.disconnect() }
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
        connection.setRequestProperty("Authorization", "Basic ${wordpressAuth(username, password)}")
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
    var selectedDate by remember { mutableStateOf("") }
    var selectedTime by remember { mutableStateOf("") }
    val calendar = Calendar.getInstance()

    Column(Modifier.fillMaxSize().background(Color(0xFFF2F8FF)).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)) {
        PageBanner("یادآوری‌ها", "قرارها و کارهای مهمت را فراموش نکن")
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(4.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("یادآوری جدید", style = MaterialTheme.typography.titleLarge, color = Color(0xFF07366F))
                OutlinedTextField(value = title, onValueChange = { title = it }, modifier = Modifier.fillMaxWidth(),
                    label = { Text("عنوان یادآوری") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                OutlinedButton(onClick = {
                    val now = Calendar.getInstance()
                    DatePickerDialog(context, { _, year, month, day ->
                        selectedDate = "%04d/%02d/%02d".format(Locale.US, year, month + 1, day)
                    }, now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH)).show()
                }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Text(if (selectedDate.isBlank()) "▦  انتخاب تاریخ از تقویم" else "▦  تاریخ: $selectedDate")
                }
                OutlinedButton(onClick = {
                    val now = Calendar.getInstance()
                    TimePickerDialog(context, { _, hour, minute ->
                        selectedTime = "%02d:%02d".format(Locale.US, hour, minute)
                    }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), true).show()
                }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Text(if (selectedTime.isBlank()) "◷  انتخاب ساعت" else "◷  ساعت: $selectedTime")
                }
                Button(onClick = {
                    if (title.isNotBlank() && selectedDate.isNotBlank() && selectedTime.isNotBlank()) {
                        reminders.add(Reminder(title.trim(), "$selectedDate - $selectedTime"))
                        saveReminders(context, reminders)
                        title = ""; selectedDate = ""; selectedTime = ""
                    }
                }, enabled = title.isNotBlank() && selectedDate.isNotBlank() && selectedTime.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Text("ثبت یادآوری")
                }
            }
        }
        Text("یادآوری‌های ثبت‌شده", style = MaterialTheme.typography.titleLarge, color = Color(0xFF07366F))
        if (reminders.isEmpty()) {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Text("هنوز یادآوری‌ای ثبت نکرده‌ای.", Modifier.padding(18.dp), color = Color(0xFF65809C))
            }
        } else {
            reminders.forEachIndexed { index, reminder ->
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(2.dp)) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(reminder.title, style = MaterialTheme.typography.titleMedium, color = Color(0xFF092F5C))
                            Text(reminder.dateTime, style = MaterialTheme.typography.bodySmall, color = Color(0xFF087CA8))
                        }
                        TextButton(onClick = { reminders.removeAt(index); saveReminders(context, reminders) }) {
                            Text("حذف", color = Color(0xFFB3261E))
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
    } catch (_: Exception) { emptyList() }
}

private fun saveReminders(context: Context, reminders: List<Reminder>) {
    val array = JSONArray()
    reminders.forEach { array.put(JSONObject().put("title", it.title).put("dateTime", it.dateTime)) }
    context.getSharedPreferences("hamed_ai", Context.MODE_PRIVATE)
        .edit().putString("reminders", array.toString()).apply()
}


private fun secureTelegramPrefs(context: Context): android.content.SharedPreferences {
    val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()
    return EncryptedSharedPreferences.create(
        context,
        "telegram_secure",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )
}

private fun telegramGet(context: Context, path: String): String {
    val prefs = secureTelegramPrefs(context)
    val baseUrl = (prefs.getString("server_url", "http://100.93.28.21:8765") ?: "")
        .trim().trimEnd('/')
    val token = (prefs.getString("api_token", "") ?: "").trim()

    if (baseUrl.isBlank()) throw IllegalStateException("نشانی سرور را وارد کن.")
    if (!baseUrl.startsWith("http://") && !baseUrl.startsWith("https://")) {
        throw IllegalStateException("نشانی سرور باید با http:// یا https:// شروع شود.")
    }
    if (token.isBlank()) throw IllegalStateException("رمز API را وارد و ذخیره کن.")

    val connection = URL("$baseUrl$path").openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "GET"
        connection.connectTimeout = 10000
        connection.readTimeout = 15000
        connection.setRequestProperty("Authorization", "Bearer $token")
        connection.setRequestProperty("Accept", "application/json")

        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

        if (code !in 200..299) {
            val detail = try {
                JSONObject(response).optString("detail", response)
            } catch (_: Exception) {
                response
            }
            throw IllegalStateException(
                when (code) {
                    401 -> "رمز API معتبر نیست. مقدار ذخیره‌شده را بررسی کن."
                    403 -> "دسترسی به این گفتگو مجاز نیست."
                    else -> "خطای سرور ($code): $detail"
                }
            )
        }
        return response
    } finally {
        connection.disconnect()
    }
}

private fun fetchTelegramMessages(context: Context): List<TelegramMessage> {
    telegramGet(context, "/auth-check")
    val response = JSONObject(telegramGet(context, "/messages?limit=100"))
    val array = response.optJSONArray("messages") ?: JSONArray()

    return (0 until array.length()).mapNotNull { index ->
        val item = array.optJSONObject(index) ?: return@mapNotNull null
        val text = item.optString("message_text", "").trim()
        if (text.isBlank()) return@mapNotNull null

        TelegramMessage(
            dialogId = item.optLong("dialog_id"),
            messageId = item.optLong("message_id"),
            senderId = if (item.isNull("sender_id")) null else item.optLong("sender_id"),
            text = text,
            date = item.optString("message_date", "")
        )
    }
}

@Composable
private fun TelegramPage() {
    val context = LocalContext.current
    val prefs = remember { secureTelegramPrefs(context) }
    var serverUrl by remember {
        mutableStateOf(prefs.getString("server_url", "http://100.93.28.21:8765")
            ?: "http://100.93.28.21:8765")
    }
    var apiToken by remember { mutableStateOf(prefs.getString("api_token", "") ?: "") }
    var messages by remember { mutableStateOf<List<TelegramMessage>>(emptyList()) }
    var status by remember { mutableStateOf("برای شروع، نشانی سرور و رمز API را بررسی کن.") }
    var loading by remember { mutableStateOf(false) }
    var connected by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun saveTelegramSettings() {
        prefs.edit()
            .putString("server_url", serverUrl.trim().trimEnd('/'))
            .putString("api_token", apiToken.trim())
            .apply()
    }

    fun loadMessages() {
        saveTelegramSettings()
        scope.launch {
            loading = true
            status = "در حال اتصال به سرور و دریافت پیام‌ها..."
            try {
                val result = withContext(Dispatchers.IO) {
                    fetchTelegramMessages(context)
                }
                messages = result
                connected = true
                status = "اتصال موفق است؛ " + result.size + " پیام دریافت شد."
            } catch (e: Exception) {
                connected = false
                status = "ارتباط برقرار نشد: " + (e.message ?: "خطای ناشناخته")
            } finally {
                loading = false
            }
        }
    }

    Column(
        Modifier.fillMaxSize()
            .background(Color(0xFFF2F8FF))
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PageBanner("دستیار تلگرام", "مدیریت و هوشمندسازی گفتگوهای تلگرام")

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "اتصال به کامپیوتر",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF07366F)
                )
                Text(
                    "کامپیوتر باید روشن باشد، Tailscale متصل باشد و سرویس Hamed Telegram API در ویندوز اجرا شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF65809C)
                )
                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = { serverUrl = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("نشانی سرور") },
                    placeholder = { Text("http://100.93.28.21:8765") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = apiToken,
                    onValueChange = { apiToken = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("رمز API") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    shape = RoundedCornerShape(14.dp)
                )
                Button(
                    onClick = {
                        saveTelegramSettings()
                        status = "تنظیمات به‌صورت رمزگذاری‌شده ذخیره شد."
                    },
                    enabled = serverUrl.isNotBlank() && apiToken.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("ذخیره امن تنظیمات")
                }
                Button(
                    onClick = { loadMessages() },
                    enabled = !loading && serverUrl.isNotBlank() && apiToken.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (loading) "در حال دریافت..." else "بررسی اتصال و دریافت پیام‌ها")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (connected) Color(0xFFE2F5E9) else Color(0xFFFFF3DF)
                    ) {
                        Text(
                            if (connected) "متصل" else "وضعیت اتصال",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            color = if (connected) Color(0xFF187443) else Color(0xFF8A5A12),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(status, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "پیام‌های گفتگوهای مجاز",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                color = Color(0xFF07366F)
            )
            TextButton(onClick = { loadMessages() }, enabled = !loading && apiToken.isNotBlank()) {
                Text("تازه‌سازی")
            }
        }

        if (messages.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Text(
                    "هنوز پیامی برای نمایش دریافت نشده است. ابتدا اتصال را بررسی کن.",
                    modifier = Modifier.padding(16.dp),
                    color = Color(0xFF65809C)
                )
            }
        } else {
            messages.forEach { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "گفتگو: " + item.dialogId + "  •  فرستنده: " +
                                (item.senderId?.toString() ?: "نامشخص"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF087CA8)
                        )
                        Text(item.text, color = Color(0xFF173B61))
                        Text(
                            item.date,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF8297AA)
                        )
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFE7F5FF))
        ) {
            Text(
                "حالت فعلی فقط دریافت و نمایش پیام‌هاست. این صفحه هیچ پیامی ارسال نمی‌کند و پاسخ‌گویی خودکار فعال نیست.",
                modifier = Modifier.padding(14.dp),
                color = Color(0xFF24517D),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

