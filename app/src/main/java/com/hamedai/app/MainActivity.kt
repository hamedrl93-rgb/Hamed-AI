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
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import org.json.JSONArray
import org.json.JSONObject

private data class TelegramMessage(val dialogId: Long, val messageId: Long, val senderId: Long?, val text: String, val date: String)

private data class Reminder(val id: Long, val title: String, val dateTime: String, val triggerAtMillis: Long, val completed: Boolean = false)
private data class WpCategory(val id: Int, val name: String)
private data class NewsArticle(val title: String, val link: String, val source: String, val published: String, val category: String, val summary: String = "", val imageUrl: String = "")
private data class NewsFetchResult(val articles: List<NewsArticle>, val feedStatus: List<String>)

private enum class AppPage(val title: String) {
    HOME("خانه"), AI("دستیار هوشمند"), REMINDERS("یادآوری‌ها"), MANAGEMENT("مدیریت"),
    AI_SETTINGS("تنظیمات هوش مصنوعی"), WEBSITE("مدیریت سایت"), JOURNALISM("ابزار خبرنگاری"), IT("ابزار فناوری اطلاعات"), NEWS("اتاق خبر ابریشم پرس"), INSTAGRAM("استودیوی اینستاگرام"), DRUGS("دارویاب هوشمند"), TELEGRAM("دستیار تلگرام")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme(
                    colorScheme = lightColorScheme(
                        primary = Color(0xFF073B70),
                        onPrimary = Color.White,
                        secondary = Color(0xFF08B9C9),
                        onSecondary = Color.White,
                        tertiary = Color(0xFF20C6D5),
                        background = Color(0xFFF0F7FF),
                        surface = Color(0xFFFCFDFF),
                        surfaceVariant = Color(0xFFE4F2FC),
                        secondaryContainer = Color(0xFFDDF7FA),
                        onSecondaryContainer = Color(0xFF073B70),
                        onSurface = Color(0xFF102B50),
                        onSurfaceVariant = Color(0xFF60758F)
                    ),
                    shapes = Shapes(
                        extraSmall = RoundedCornerShape(12.dp),
                        small = RoundedCornerShape(16.dp),
                        medium = RoundedCornerShape(22.dp),
                        large = RoundedCornerShape(28.dp),
                        extraLarge = RoundedCornerShape(32.dp)
                    )
                ) { HamedAiApp() }
            }
        }
    }
}

@Composable
private fun HamedAiApp() {
    var page by remember { mutableStateOf(AppPage.HOME) }
    val navItems = listOf(AppPage.MANAGEMENT, AppPage.REMINDERS, AppPage.AI, AppPage.HOME)
    val selected = when (page) {
        AppPage.AI_SETTINGS, AppPage.WEBSITE -> AppPage.MANAGEMENT
        else -> page
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                shape = RoundedCornerShape(28.dp),
                color = Color.White,
                shadowElevation = 12.dp
            ) {
                Row(Modifier.fillMaxWidth().padding(5.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    navItems.forEach { item ->
                        val active = selected == item
                        val label = when(item) {
                            AppPage.MANAGEMENT -> "مدیریت"
                            AppPage.REMINDERS -> "یادآوری‌ها"
                            AppPage.AI -> "دستیار هوشمند"
                            else -> "خانه"
                        }
                        val glyph = when(item) {
                            AppPage.MANAGEMENT -> "⚙"
                            AppPage.REMINDERS -> "◷"
                            AppPage.AI -> "✦"
                            else -> "⌂"
                        }
                        Surface(
                            modifier = Modifier.weight(1f).height(62.dp).clickable { page = item },
                            shape = RoundedCornerShape(22.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else Color.Transparent
                        ) {
                            Column(Modifier.fillMaxSize().padding(vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center) {
                                Text(glyph, fontSize = 23.sp,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.primary)
                                Text(label, fontSize = 11.sp,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1)
                            }
                        }
                    }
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
                AppPage.AI -> AiChatPage(onOpenSettings = { page = AppPage.AI_SETTINGS })
                AppPage.REMINDERS -> RemindersPage()
                AppPage.MANAGEMENT -> ManagementPage(
                    onOpenAi = { page = AppPage.AI_SETTINGS },
                    onOpenWebsite = { page = AppPage.WEBSITE }
                )
                AppPage.AI_SETTINGS -> AiSettingsPage(onBack = { page = AppPage.MANAGEMENT })
                AppPage.WEBSITE -> WordPressSettingsPage()
                AppPage.JOURNALISM -> JournalismPage()
                AppPage.IT -> ITToolsPage()
                AppPage.NEWS -> NewsRoomPage()
                AppPage.INSTAGRAM -> InstagramStudioPage()
                AppPage.DRUGS -> DrugFinderPage()
                AppPage.TELEGRAM -> TelegramPage()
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
    var clock by remember { mutableStateOf("") }
    var calendarDate by remember { mutableStateOf("در حال دریافت تقویم فارسی...") }
    var occasions by remember { mutableStateOf("در حال دریافت مناسبت‌های امروز...") }
    LaunchedEffect(Unit) {
        while (true) {
            val raw = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date())
            clock = raw.map { if (it in '0'..'9') ('۰'.code + it.code - '0'.code).toChar() else it }.joinToString("")
            kotlinx.coroutines.delay(1000)
        }
    }
    LaunchedEffect(Unit) {
        try {
            val summary = withContext(Dispatchers.IO) { fetchPersianCalendarSummary() }
            calendarDate = summary.first
            occasions = summary.second
        } catch (_: Exception) {
            calendarDate = "تقویم فارسی در دسترس نیست؛ اتصال اینترنت را بررسی کن."
            occasions = "برای دریافت مناسبت‌های روز، اتصال اینترنت لازم است."        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("حامد AI", fontSize = 31.sp, color = MaterialTheme.colorScheme.primary)
                Text("دستیار هوشمند شخصی", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            }
            Surface(shape = RoundedCornerShape(50), color = Color.White, shadowElevation = 5.dp) {
                Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                    Text("♧", fontSize = 26.sp, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(30.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF073B70)),
            elevation = CardDefaults.cardElevation(7.dp)) {
            Box(Modifier.fillMaxWidth()) {
                Text("✦", Modifier.align(Alignment.TopEnd).padding(18.dp), color = Color(0xFF39D4E1), fontSize = 35.sp)
                Column(Modifier.fillMaxWidth().padding(21.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("▦  ساعت محلی دستگاه", color = Color.White.copy(alpha = .82f), style = MaterialTheme.typography.titleMedium)
                    Text(clock.ifBlank { "--:--:--" }, color = Color.White, fontSize = 39.sp)
                    HorizontalDivider(color = Color.White.copy(alpha = .35f))
                    Text("▦  $calendarDate", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Text("☀  تاریخ شمسی و مناسبت‌ها بر اساس تقویم ایران",
                        color = Color.White.copy(alpha = .78f), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(5.dp)) {
            Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("▦", color = MaterialTheme.colorScheme.secondary, fontSize = 24.sp)
                    Spacer(Modifier.width(8.dp))
                    Text("مناسبت‌های امروز", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                }
                Text(occasions, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                Text("منبع: تقویم ایرانی · دریافت آنلاین", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("⚡", color = MaterialTheme.colorScheme.secondary, fontSize = 27.sp)
            Spacer(Modifier.width(7.dp))
            Text("دسترسی‌های سریع", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.weight(1f))
            Box(Modifier.width(75.dp).height(1.dp).padding(end = 4.dp)) { HorizontalDivider(color = Color(0xFFBBD5E8)) }
        }
        val shortcuts = listOf(
            Triple("مدیریت", "⚙", AppPage.MANAGEMENT),
            Triple("یادآوری‌ها", "◷", AppPage.REMINDERS),
            Triple("دستیار هوشمند", "✦", AppPage.AI),
            Triple("ابزارهای کاربردی", "⚒", AppPage.IT),
            Triple("اخبار و رسانه", "▤", AppPage.JOURNALISM),
            Triple("ابزار خبرنگاری", "✎", AppPage.JOURNALISM),
            Triple("اتاق خبر ابریشم پرس", "📰", AppPage.NEWS),
            Triple("استودیوی اینستاگرام", "◎", AppPage.INSTAGRAM),
            Triple("دارویاب هوشمند", "💊", AppPage.DRUGS),
            Triple("دستیار تلگرام", "✉", AppPage.TELEGRAM)
        )
        shortcuts.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { (title, icon, destination) ->
                    Card(Modifier.weight(1f).height(112.dp).clickable { onOpen(destination) },
                        shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(4.dp)) {
                        Column(Modifier.fillMaxSize().padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.secondaryContainer) {
                                Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                                    Text(icon, fontSize = 29.sp, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1)
                        }
                    }
                }
                repeat(3-row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Text("همه ابزارهای حامد AI در یک محیط یکپارچه", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun NewsRoomPage() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedSource by remember { mutableStateOf("گیلان") }
    val cacheKey = when (selectedSource) {
        "ایران" -> "articles_iran"
        "بین‌الملل" -> "articles_world"
        else -> "articles"
    }
    var articles by remember(selectedSource) { mutableStateOf(loadCachedNews(context, cacheKey)) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("برای دریافت خبرهای تازه، منبع خبری را انتخاب کن.") }
    var selectedCategory by remember { mutableStateOf("همه") }
    var rewriteArticle by remember { mutableStateOf<NewsArticle?>(null) }
    var rewrittenText by remember { mutableStateOf("") }
    var alternativeHeadlines by remember { mutableStateOf<List<String>>(emptyList()) }
    var rewriting by remember { mutableStateOf(false) }
    var rewriteMessage by remember { mutableStateOf("") }
    var sendingTelegram by remember { mutableStateOf(false) }
    var sendWithPhoto by remember { mutableStateOf(false) }
    val categories = listOf("همه", "مدیریتی", "استانی", "اجتماعی", "فرهنگی", "ورزشی", "حوادث", "اقتصادی", "سیاسی", "بین‌الملل")
    val visible = articles.filter { selectedCategory == "همه" || it.category == selectedCategory }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PageHeader("اتاق خبر ابریشم پرس", "سه مسیر مستقل برای رصد اخبار گیلان، ایران و رسانه‌های بین‌المللی", "📰")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("گیلان", "ایران", "بین‌الملل").forEach { source ->
                FilterChip(
                    selected = selectedSource == source,
                    onClick = { selectedSource = source; selectedCategory = "همه" },
                    label = { Text(source) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Text(
            when (selectedSource) {
                "ایران" -> "منابع: خبرگزاری مهر و اصلاحات نیوز"
                "بین‌الملل" -> "منابع: Bloomberg، The New York Times، CNN، BBC و Al Jazeera؛ فقط خبرهای مرتبط با ایران"
                else -> "منابع محلی و رسمی گیلان؛ با اولویت استانداری، فرمانداری‌ها و شهرداری‌ها"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Button(onClick = {
            scope.launch {
                loading = true
                message = when (selectedSource) {
                    "ایران" -> "در حال دریافت اخبار ایران از مهر و اصلاحات نیوز..."
                    "بین‌الملل" -> "در حال بررسی رسانه‌های بین‌المللی و استخراج خبرهای مرتبط با ایران..."
                    else -> "در حال دریافت خبرهای رسمی و محلی گیلان..."
                }
                try {
                    val result = withContext(Dispatchers.IO) {
                        when (selectedSource) {
                            "ایران" -> fetchIranNewsRss()
                            "بین‌الملل" -> fetchInternationalIranNewsRss()
                            else -> fetchGilanNewsRss()
                        }
                    }
                    articles = result.articles
                    saveCachedNews(context, result.articles, cacheKey)
                    message = if (result.articles.isEmpty())
                        "خبری دریافت نشد. وضعیت منابع: ${result.feedStatus.joinToString(" | ")}"
                    else
                        "${result.articles.size} خبر دریافت شد. وضعیت منابع: ${result.feedStatus.joinToString(" | ")}"
                } catch (e: Exception) {
                    message = "دریافت خبر ناموفق بود؛ اتصال اینترنت را بررسی کن. خبرهای قبلی حفظ شده‌اند. ${e.message ?: ""}"
                }
                loading = false
            }
        }, enabled = !loading, modifier = Modifier.fillMaxWidth()) {
            Text(if (loading) "در حال دریافت..." else "⟳ دریافت تازه‌ترین اخبار $selectedSource")
        }
        Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Text("خبرهای قابل نمایش: ${visible.size} از ${articles.size}", Modifier.padding(12.dp),
                style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        }
        // نتایج بلافاصله بعد از دکمه دریافت نمایش داده می‌شوند تا کاربر تصور نکند خبرها ناپدید شده‌اند.
        if (visible.isEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🗞", fontSize = 34.sp)
                    Text(if (articles.isEmpty()) "هنوز خبری برای نمایش وجود ندارد." else "در این دسته‌بندی خبری وجود ندارد.",
                        style = MaterialTheme.typography.titleMedium)
                    Text("خبرهای دریافت‌شده در همین بخش نمایش داده می‌شوند.", style = MaterialTheme.typography.bodySmall)
                }
            }
        } else visible.forEach { article ->
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(3.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(50)) {
                            Text(article.category, Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.weight(1f))
                        Text(article.source, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    if (article.imageUrl.isNotBlank()) {
                        AsyncImage(
                            model = article.imageUrl,
                            contentDescription = "تصویر خبر از ${article.source}",
                            modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Text(article.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    if (article.summary.isNotBlank()) Text(article.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(article.published, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(article.link))) } catch (_: Exception) { message = "باز کردن لینک خبر ممکن نشد." } }, modifier = Modifier.weight(1f)) { Text("مشاهده منبع ↗") }
                        Button(onClick = { rewriteArticle = article; rewrittenText = ""; alternativeHeadlines = emptyList(); rewriteMessage = ""; sendWithPhoto = article.imageUrl.isNotBlank() }, modifier = Modifier.weight(1f)) { Text(if (article.source.startsWith("بین‌الملل:")) "ترجمه و تنظیم برای ابریشم پرس" else "بازنویسی برای ابریشم پرس") }
                    }
                }
            }
        }
        Text("دسته‌بندی خبرها", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        categories.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { category ->
                    FilterChip(selected = selectedCategory == category, onClick = { selectedCategory = category },
                        label = { Text(category) }, modifier = Modifier.weight(1f))
                }
                repeat(3-row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Text(when (selectedSource) { "ایران" -> "خبرهای این بخش از RSS خبرگزاری مهر و اصلاحات نیوز دریافت می‌شوند. لینک خبر اصلی برای بررسی و بازنویسی حفظ می‌شود."; "بین‌الملل" -> "فقط مطالبی نمایش داده می‌شوند که تیتر یا خلاصه آن‌ها به‌طور مشخص به ایران، ایرانیان، تهران، خلیج فارس یا تنگه هرمز اشاره کند. هنگام بازنویسی، خبر به فارسی ترجمه و در قالب خبری ابریشم پرس تنظیم می‌شود."; else -> "خبرهای گیلان از جست‌وجوهای هدفمند و خبر فارسی گردآوری می‌شوند؛ با اولویت اطلاعیه‌ها و گزارش‌های استانداری، فرمانداری‌ها، شهرداری‌ها و شوراهای شهر. لینک ناشر اصلی حفظ می‌شود." },
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    val articleForRewrite = rewriteArticle
    if (articleForRewrite != null) {
        AlertDialog(
            onDismissRequest = { if (!rewriting) rewriteArticle = null },
            title = { Text("بازنویسی برای ابریشم پرس") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(articleForRewrite.title, style = MaterialTheme.typography.titleSmall)
                    if (articleForRewrite.imageUrl.isNotBlank()) {
                        AsyncImage(
                            model = articleForRewrite.imageUrl,
                            contentDescription = "تصویر خبر اصلی",
                            modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    if (rewrittenText.isBlank()) Text(rewriteMessage.ifBlank { "متن خبر با هوش مصنوعی بازنویسی می‌شود." }, style = MaterialTheme.typography.bodySmall)
                    else {
                        Text("نحوه انتشار در کانال تلگرام", style = MaterialTheme.typography.labelLarge)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = sendWithPhoto, onClick = { sendWithPhoto = true }, enabled = articleForRewrite.imageUrl.isNotBlank(), label = { Text("با عکس") })
                            FilterChip(selected = !sendWithPhoto, onClick = { sendWithPhoto = false }, label = { Text("بدون عکس") })
                        }
                        if (sendWithPhoto) {
                            Text("کپشن عکس: ${rewrittenText.codePointCount(0, rewrittenText.length)} از ۱۰۲۴ نویسه", style = MaterialTheme.typography.bodySmall, color = if (rewrittenText.codePointCount(0, rewrittenText.length) > 1024) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                            if (rewrittenText.codePointCount(0, rewrittenText.length) > 1024) {
                                Text("متن برای کپشن عکس طولانی است؛ گزینه «بدون عکس» را انتخاب کن تا متن کامل خبر ارسال شود.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                        OutlinedTextField(value = rewrittenText, onValueChange = { rewrittenText = it }, modifier = Modifier.fillMaxWidth(), minLines = 8, maxLines = 16, label = { Text("متن آماده انتشار؛ قابل ویرایش") })
                        if (alternativeHeadlines.isNotEmpty()) {
                            Text("تیترهای جایگزین؛ برای انتخاب لمس کن", style = MaterialTheme.typography.labelMedium)
                            alternativeHeadlines.forEach { option ->
                                TextButton(onClick = {
                                    val bodyPart = rewrittenText.substringAfter("\n\n", "")
                                    rewrittenText = option + if (bodyPart.isNotBlank()) "\n\n" + bodyPart else ""
                                }, modifier = Modifier.fillMaxWidth()) { Text("✦ $option") }
                            }
                        }
                    }
                    if (rewriting) LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                if (rewrittenText.isNotBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = {
                            val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clip.setPrimaryClip(ClipData.newPlainText("خبر ابریشم پرس", rewrittenText))
                            rewriteMessage = "متن خبر کپی شد."
                        }) { Text("کپی متن") }
                        Button(enabled = !sendingTelegram && (!sendWithPhoto || (articleForRewrite.imageUrl.isNotBlank() && rewrittenText.codePointCount(0, rewrittenText.length) <= 1024)), onClick = {
                            scope.launch {
                                sendingTelegram = true
                                rewriteMessage = if (sendWithPhoto) "در حال ارسال خبر همراه عکس به کانال ابریشم پرس..." else "در حال ارسال متن خبر به کانال ابریشم پرس..."
                                try {
                                    val result = withContext(Dispatchers.IO) {
                                        if (sendWithPhoto) sendPhotoCaptionToTelegram(articleForRewrite.imageUrl, rewrittenText, articleForRewrite.link) else sendNewsToTelegram(rewrittenText, articleForRewrite.link)
                                    }
                                    rewriteMessage = result
                                } catch (e: Exception) {
                                    rewriteMessage = "ارسال انجام نشد: ${e.message ?: "خطای ارتباط"}"
                                } finally { sendingTelegram = false }
                            }
                        }) { Text(if (sendingTelegram) "در حال ارسال..." else if (sendWithPhoto) "ارسال همراه عکس" else "ارسال بدون عکس") }
                    }
                } else TextButton(enabled = !rewriting, onClick = {
                    scope.launch {
                        rewriting = true
                        rewriteMessage = "در حال دریافت متن پیشنهادی از هوش مصنوعی..."
                        try {
                            val fullArticle = withContext(Dispatchers.IO) { fetchArticleText(articleForRewrite.link) }
                            val sourceFacts = listOf(
                                "عنوان اولیه: ${articleForRewrite.title}",
                                "رسانه منتشرکننده (فقط برای راستی‌آزمایی): ${articleForRewrite.source}",
                                "زمان انتشار: ${articleForRewrite.published}",
                                "خلاصه گردآورنده: ${articleForRewrite.summary.ifBlank { "در دسترس نیست." }}",
                                "متن کامل صفحه اصلی: ${fullArticle.ifBlank { "دریافت متن کامل ممکن نشد؛ فقط اطلاعات بالا در دسترس است." }}",
                                "نشانی صفحه برای بررسی: ${articleForRewrite.link}"
                            ).joinToString("\n")
                            val translationInstruction = if (articleForRewrite.source.startsWith("بین‌الملل:")) """
این مطلب از یک رسانه بین‌المللی و به زبان انگلیسی است. وظیفه تو ترجمه دقیق اطلاعات و تنظیم مستقل خبر برای انتشار در ابریشم پرس است:
- عنوان، خلاصه و اطلاعات مهم متن انگلیسی را به فارسی معیار و روان برگردان؛ سپس با ساختار و بیان مستقل خبری تنظیم کن. از ترجمه کامل و کلمه‌به‌کلمه متن دارای حق نشر خودداری کن.
- خبر نهایی را در ۲ تا ۴ پاراگراف و با حفظ مهم‌ترین واقعیت‌ها، زمینه ضروری و جزئیات خبری بنویس؛ متن کوتاه RSS را به‌عنوان متن کامل جا نزن.
- نام‌ها، سمت‌ها، تاریخ‌ها، اعداد، درصدها، واحدها، ارزها، مکان‌ها و نقل‌قول‌ها را دقیق حفظ کن. نام اشخاص و نهادها را درست به فارسی برگردان و در صورت ابهام، شکل اصلی را حفظ کن.
- ادعاها، تحلیل‌ها و مواضع منتسب به مقام‌ها یا طرف‌های درگیر را به گوینده نسبت بده؛ آن‌ها را به‌عنوان واقعیت مستقل یا موضع ابریشم پرس ننویس.
- هیچ واقعیت، علت، پیامد، سابقه یا تحلیل تازه‌ای اضافه نکن. اگر متن کامل در دسترس نیست، فقط بر اساس تیتر و خلاصه موجود بنویس و محدودیت اطلاعات را در پیام وضعیت اعلام کن.
- خروجی نهایی باید فارسی و دقیقاً در همان قالب JSON تعیین‌شده باشد.
""" else ""
                            val prompt = """$translationInstruction
تو دبیر ارشد تحریریه یک خبرگزاری حرفه‌ای و مسئول آماده‌سازی خبر برای ابریشم پرس هستی. ابتدا تمام اطلاعات منبع را بخوان و خبر را بر اساس ارزش خبری و هرم وارونه تنظیم کن.

قالب خروجی فقط یک JSON معتبر و بدون Markdown باشد:
{"headline":"تیتر اصلی","alternatives":["تیتر رسمی","تیتر رسانه‌ای","تیتر کوتاه"],"body":"متن کامل خبر در ۲ تا ۴ پاراگراف"}
- سه تیتر جایگزین باید واقعاً از نظر زاویه و ساختار متفاوت باشند، اما همگی دقیق و وفادار به منبع بمانند.
- بدنه خبر را در ۲ تا ۴ پاراگراف منسجم و روان تنظیم کن؛ اگر منبع کوتاه است کوتاه‌تر بنویس و اطلاعات مستند را کامل پوشش بده.
- متن باید یک بازنویسی خبری کامل و قابل انتشار باشد، نه صرفاً تکرار تیتر یا خلاصه‌ای یک‌جمله‌ای.
- نام رسانه، ناشر، منبع، نشانی اینترنتی یا عبارت انتسابی را در متن نهایی خبر نیاور؛ اطلاعات منبع فقط برای بررسی صحت خبر است.

اصول حرفه‌ای تحریریه:
- ابتدا اصل رویداد و مهم‌ترین خبر را روشن کن؛ سپس جزئیات مهم، اعداد، زمان و مکان و اظهارات مرتبط را با ترتیب منطقی بیاور.
- تیتر دقیق، مشخص و متناسب با اهمیت خبر باشد؛ از تیتر مبهم، کلیک‌خور، اغراق‌آمیز یا دارای ادعایی فراتر از متن پرهیز کن.
- تیتر را عیناً در پاراگراف اول تکرار نکن. پاراگراف نخست باید اصل رویداد را با اطلاعات اصلی توضیح دهد.
- جمله‌ها طبیعی، خوش‌خوان و متنوع باشند. از تکرار یک واقعیت در چند جمله، عبارت‌های کلیشه‌ای و شروع‌های تکراری مانند «در این راستا» و «گفتنی است» پرهیز کن.
- نام اشخاص، عنوان و سمت، نام شهر و مکان، تاریخ، ساعت، آمار، واحدها و نقل‌قول‌ها را دقیقاً مطابق منبع حفظ کن. اعداد را تغییر نده و جزئیات مهم را در خلاصه‌سازی حذف نکن.
- اگر منبع چند نکته مهم دارد، آن‌ها را در متن پوشش بده؛ خلاصه‌سازی نباید باعث حذف بخش اصلی خبر یا استثناها و شروط اعلام‌شده شود.
- هیچ علت، انگیزه، پیامد، تحلیل، سابقه، آمار، نقل‌قول یا اطلاعات زمینه‌ای را که در منبع نیامده اضافه نکن. از دانش عمومی برای کامل‌کردن خبر استفاده نکن.
- اگر داده‌ها ناقص یا مبهم‌اند، همان بخش را با احتیاط و بدون حدس بنویس؛ ابهام را به ادعای قطعی تبدیل نکن.
- اگر فقط تیتر یا خلاصه کوتاه در دسترس است، به همان میزان اطلاعات وفادار بمان؛ متن را با جمله‌های بی‌اطلاعات و ساختگی طولانی نکن.
- اطلاعات مربوط به منبع فقط برای راستی‌آزمایی و فهم متن استفاده می‌شود و نباید در خروجی منتشرشده ظاهر شود.
- در فیلد body فقط بدنه خبر باشد؛ تیتر را در بدنه تکرار نکن. هیچ خط منبع، نام رسانه، لینک، لید جداگانه، مقدمه یا توضیح فرایند ننویس.
- اگر متن کامل دریافت نشده، فقط از داده‌های موجود استفاده کن و خبر را با اطلاعات حدسی گسترش نده.
- هیچ امضا، شناسه، لینک یا تبلیغ ثابت کانال را به انتهای خبر اضافه نکن؛ متن باید بدون امضای کانال تمام شود.

اطلاعات منبع:
$sourceFacts"""
                            val answer = withContext(Dispatchers.IO) { requestCloudflarePrompt(context, prompt.take(11500)) }
                            val jsonText = Regex("\\{[\\s\\S]*\\}").find(answer)?.value
                                ?: throw IllegalStateException("پاسخ مدل قالب JSON نداشت.")
                            val json = JSONObject(jsonText)
                            val headline = json.optString("headline").trim()
                            val body = json.optString("body").trim()
                            if (headline.isBlank() || body.isBlank()) throw IllegalStateException("تیتر یا بدنه خبر خالی است.")
                            alternativeHeadlines = json.optJSONArray("alternatives")?.let { arr ->
                                (0 until arr.length()).map { arr.optString(it).trim() }.filter { it.isNotBlank() }.distinct().take(3)
                            } ?: emptyList()
                            rewrittenText = "$headline\n\n$body"
                            rewriteMessage = if (fullArticle.isNotBlank()) "متن صفحه اصلی بررسی و پیش‌نویس تحریریه آماده شد؛ پیش از انتشار راستی‌آزمایی کن."
                                else "متن کامل منبع در دسترس نبود؛ پیش‌نویس بر اساس اطلاعات موجود ساخته شد. قبل از انتشار بررسی کن."
                        } catch (e: Exception) {
                            rewriteMessage = "بازنویسی ناموفق بود: ${e.message ?: "خطای نامشخص"}"
                        } finally { rewriting = false }
                    }
                }) { Text(if (rewriting) "در حال بازنویسی..." else "تولید متن خبری") }
            },
            dismissButton = { TextButton(onClick = { if (!rewriting) rewriteArticle = null }) { Text("بستن") } }
        )
    }
}


/**
 * Telegram publishing is proxied through the Cloudflare Worker.
 * The bot token is never stored in the Android app.
 * Worker endpoint contract: POST /telegram/send
 * JSON: { channel, text, sourceUrl, idempotencyKey }
 */
private fun sendNewsToTelegram(text: String, sourceUrl: String): String {
    val endpoint = "https://abrisham-telegram-publisher.hamedrl93.workers.dev/telegram/send"
    require(text.isNotBlank()) { "متن خبر خالی است." }
    val digest = java.security.MessageDigest.getInstance("SHA-256")
        .digest(sourceUrl.ifBlank { text }.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
    val payload = JSONObject()
        .put("channel", "@abrishampress")
        .put("text", text)
        .put("sourceUrl", sourceUrl)
        .put("idempotencyKey", digest)
    val connection = URL(endpoint).openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "POST"
        connection.connectTimeout = 15000
        connection.readTimeout = 20000
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        connection.setRequestProperty("Accept", "application/json")
        connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        val response = try { JSONObject(body) } catch (_: Exception) { JSONObject().put("message", body) }
        if (code !in 200..299 || !response.optBoolean("ok", false)) {
            val detail = response.optString("error").ifBlank { response.optString("message") }
            throw IllegalStateException(detail.ifBlank { "پاسخ سرور HTTP $code" })
        }
        if (response.optBoolean("duplicate", false)) return "این خبر قبلاً در کانال منتشر شده است؛ ارسال تکراری انجام نشد."
        return "خبر با موفقیت در کانال @abrishampress منتشر شد."
    } finally { connection.disconnect() }
}

private fun sendPhotoCaptionToTelegram(photoUrl: String, caption: String, publishedUrl: String): String {
    require(photoUrl.startsWith("https://")) { "لینک مستقیم تصویر باید HTTPS باشد." }
    require(publishedUrl.startsWith("https://")) { "لینک مطلب منتشرشده در سایت ابریشم پرس را وارد کن." }
    require(caption.isNotBlank()) { "کپشن خالی است." }
    require(caption.codePointCount(0, caption.length) <= 1024) { "کپشن از محدودیت ۱۰۲۴ نویسه تلگرام بیشتر است." }
    val endpoint = "https://abrisham-telegram-publisher.hamedrl93.workers.dev/telegram/send"
    val digestInput = "$publishedUrl|$photoUrl|$caption"
    val digest = java.security.MessageDigest.getInstance("SHA-256")
        .digest(digestInput.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
    val payload = JSONObject()
        .put("channel", "@abrishampress")
        .put("photoUrl", photoUrl)
        .put("caption", caption)
        .put("sourceUrl", publishedUrl)
        .put("idempotencyKey", digest)
    val connection = URL(endpoint).openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "POST"
        connection.connectTimeout = 15000
        connection.readTimeout = 25000
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        connection.setRequestProperty("Accept", "application/json")
        connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        val response = try { JSONObject(responseText) } catch (_: Exception) {
            JSONObject().put("message", responseText)
        }
        if (code !in 200..299 || !response.optBoolean("ok", false)) {
            val detail = response.optString("error").ifBlank { response.optString("message") }
            throw IllegalStateException(detail.ifBlank { "پاسخ سرور HTTP $code" })
        }
        if (response.optBoolean("duplicate", false)) return "این مطلب قبلاً همراه عکس در کانال منتشر شده است."
        return "عکس و کپشن با موفقیت در کانال ابریشم پرس منتشر شد."
    } finally { connection.disconnect() }
}

private fun fetchKhabarfarsiGilan(): Pair<List<NewsArticle>, Int> {
    val connection = URL("https://khabarfarsi.com/city/1080").openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 12000
        connection.readTimeout = 15000
        connection.instanceFollowRedirects = true
        connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 HamedAI/1.10.3")
        connection.setRequestProperty("Accept", "text/html,application/xhtml+xml")
        val code = connection.responseCode
        if (code !in 200..299) throw IllegalStateException("HTTP $code")
        val html = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val pattern = Regex("""<a[^>]+href=["'](https?://khabarfarsi\\.com/u/[^"']+|/u/[^"']+)["'][^>]*>(.*?)</a>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val output = mutableListOf<NewsArticle>()
        pattern.findAll(html).forEach { match ->
            val href = match.groupValues[1]
            val title = cleanNewsHtml(match.groupValues[2])
            if (title.length < 12 || title.contains("ادامه خبر")) return@forEach
            val absolute = if (href.startsWith("http")) href else "https://khabarfarsi.com$href"
            if (output.any { it.link == absolute }) return@forEach
            val cardStart = (match.range.first - 900).coerceAtLeast(0)
            val end = (match.range.last + 1100).coerceAtMost(html.length)
            val cardHtml = html.substring(cardStart, end)
            val imageUrl = extractNewsImage(cardHtml)
            val contextText = cleanNewsHtml(html.substring(match.range.last, end))
            val excerpt = contextText.replace(title, "").replace("سایر منابع:", "").replace("بازتاب شبکه‌های اجتماعی", "").trim()
                .split(Regex("\\s{2,}|(?=سایر منابع)")).firstOrNull().orEmpty().take(360).trim()
            output.add(NewsArticle(title, absolute, "خبر فارسی / رسانه گردآورنده", "", "اجتماعی", excerpt, imageUrl))
        }
        return output.distinctBy { it.link }.take(60) to code
    } finally { connection.disconnect() }
}

private fun fetchArticleText(address: String): String {
    if (!address.startsWith("http://") && !address.startsWith("https://")) return ""
    val connection = URL(address).openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 12000
        connection.readTimeout = 16000
        connection.instanceFollowRedirects = true
        connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36")
        connection.setRequestProperty("Accept", "text/html,application/xhtml+xml")
        val code = connection.responseCode
        if (code !in 200..299) return ""
        val html = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText().take(1_500_000) }
        val focused = Regex("""(?is)<(article|main)[^>]*>(.*?)</\1>""").findAll(html)
            .map { it.groupValues[2] }.maxByOrNull { it.length } ?: html
        val withoutNoise = focused.replace(Regex("""(?is)<(script|style|nav|header|footer|aside|form)[^>]*>.*?</\1>"""), " ")
        return cleanNewsHtml(withoutNoise).take(14000)
    } catch (_: Exception) {
        return ""
    } finally { connection.disconnect() }
}

private fun extractNewsImage(html: String): String {
    val patterns = listOf(
        Regex("""(?is)<img[^>]+(?:src|data-src|data-lazy-src|data-original)=["']([^"']+)["']"""),
        Regex("""(?is)<meta[^>]+(?:property|name)=["'](?:og:image|twitter:image)["'][^>]+content=["']([^"']+)["']"""),
        Regex("""(?is)<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["'](?:og:image|twitter:image)["']"""),
        Regex("""(?is)<source[^>]+srcset=["']([^"']+)["']"""),
        Regex("""(?is)<media:thumbnail[^>]+url=["']([^"']+)["']"""),
        Regex("""(?is)<media:content[^>]+url=["']([^"']+)["']""")
    )
    for (pattern in patterns) {
        val candidate = pattern.find(html)?.groupValues?.getOrNull(1)?.trim()
            ?.substringBefore(',')?.substringBefore(' ')?.replace("&amp;", "&").orEmpty()
        if (candidate.startsWith("https://") || candidate.startsWith("http://")) return candidate
        if (candidate.startsWith("//")) return "https:$candidate"
    }
    return ""
}

private fun cleanNewsHtml(value: String): String {
    return value.replace(Regex("""(?is)<script.*?</script>|<style.*?</style>"""), " ")
        .replace(Regex("""(?i)<br\s*/?>|</p>|</div>|</li>"""), " ")
        .replace(Regex("""<[^>]+>"""), " ")
        .replace("&nbsp;", " ").replace("&amp;", "&").replace("&quot;", "\"")
        .replace("&#39;", "'").replace("&lt;", "<").replace("&gt;", ">")
        .replace(Regex("""\s+"""), " ").trim()
}

private fun fetchGilanNewsRss(): NewsFetchResult {
    // تمرکز نسخه ۱.۱۰.۶ بر خبرهای رسمی مدیریت استان و شهرستان‌هاست.
    // Google News فقط نقش گردآورنده دارد؛ لینک اصلی هر خبر حفظ می‌شود.
    val targetedQueries = listOf(
        Triple("استانداری گیلان", "site:gilan.ir استانداری گیلان OR فرمانداری گیلان", "مدیریتی"),
        Triple("فرمانداری‌های گیلان", "(فرمانداری OR فرماندار OR بخشداری) (گیلان OR رشت OR لاهیجان OR لنگرود OR آستانه OR سیاهکل OR رودسر OR رودبار OR انزلی OR آستارا)", "مدیریتی"),
        Triple("شهرداری‌های گیلان", "(شهرداری OR شهردار OR شورای شهر) (گیلان OR رشت OR لاهیجان OR لنگرود OR آستانه OR سیاهکل OR رودسر OR رودبار OR انزلی OR آستارا)", "مدیریتی"),
        Triple("شهرداری لاهیجان", "site:lahijan.ir OR (شهرداری لاهیجان OR شورای شهر لاهیجان)", "مدیریتی"),
        Triple("مدیریت شهری رشت", "(شهرداری رشت OR شورای شهر رشت OR شهردار رشت)", "مدیریتی"),
        Triple("مدیریت شهری لنگرود", "(شهرداری لنگرود OR شورای شهر لنگرود OR شهردار لنگرود)", "مدیریتی"),
        Triple("مدیریت شهری شهرستان‌ها", "(شهرداری آستانه اشرفیه OR شهرداری سیاهکل OR شهرداری رودسر OR شهرداری رودبار OR شهرداری بندرانزلی OR شهرداری آستارا)", "مدیریتی"),
        Triple("اخبار ادارات گیلان", "(اداره کل OR مدیرکل OR دستگاه اجرایی) گیلان (افتتاح OR پروژه OR جلسه OR مصوبه OR خدمات)", "استانی"),
        Triple("خبرهای محلی گیلان", "(لاهیجان OR لنگرود OR رشت OR آستانه اشرفیه OR سیاهکل OR رودسر OR رودبار OR انزلی OR آستارا) (گیلان)", "استانی")
    )
    val results = mutableListOf<NewsArticle>()
    val statuses = mutableListOf<String>()
    targetedQueries.forEach { query ->
        var count = 0
        var connection: HttpURLConnection? = null
        try {
            val address = "https://news.google.com/rss/search?q=" + Uri.encode(query.second + " when:14d") + "&hl=fa&gl=IR&ceid=IR:fa"
            connection = (URL(address).openConnection() as HttpURLConnection).apply {
                connectTimeout = 7000
                readTimeout = 9000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 HamedAI/1.10.6")
                setRequestProperty("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml, */*")
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                statuses.add("${query.first}: HTTP $code")
                return@forEach
            }
            connection.inputStream.use { stream ->
                val parser = android.util.Xml.newPullParser()
                parser.setFeature(org.xmlpull.v1.XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                parser.setInput(stream, "UTF-8")
                var event = parser.eventType
                var insideEntry = false
                var title = ""; var link = ""; var source = ""; var published = ""; var imageUrl = ""
                while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                    when (event) {
                        org.xmlpull.v1.XmlPullParser.START_TAG -> {
                            val tag = parser.name.substringAfter(':').lowercase()
                            when (tag) {
                                "item", "entry" -> { insideEntry = true; title = ""; link = ""; source = ""; published = ""; imageUrl = "" }
                                "title" -> if (insideEntry) title = parser.nextText().trim()
                                "link" -> if (insideEntry) {
                                    val href = parser.getAttributeValue(null, "href")
                                    link = (href ?: parser.nextText()).trim()
                                }
                                "source" -> if (insideEntry) source = parser.nextText().trim()
                                "enclosure", "thumbnail", "content" -> if (insideEntry && imageUrl.isBlank()) {
                                    val candidate = parser.getAttributeValue(null, "url") ?: parser.getAttributeValue(null, "href")
                                    val type = parser.getAttributeValue(null, "type") ?: ""
                                    val medium = parser.getAttributeValue(null, "medium") ?: ""
                                    if (!candidate.isNullOrBlank() &&
                                        (tag != "content" || medium.equals("image", true) || type.startsWith("image", true) || candidate.matches(Regex("""(?i).*\.(jpg|jpeg|png|webp|gif)(\?.*)?$""")))) {
                                        imageUrl = candidate.trim()
                                    }
                                }
                                "description", "summary", "encoded" -> if (insideEntry && imageUrl.isBlank()) imageUrl = extractNewsImage(parser.nextText())
                                "pubdate", "published", "updated", "date" -> if (insideEntry && published.isBlank()) published = parser.nextText().trim()
                            }
                        }
                        org.xmlpull.v1.XmlPullParser.END_TAG -> {
                            val tag = parser.name.substringAfter(':').lowercase()
                            if ((tag == "item" || tag == "entry") && insideEntry) {
                                if (title.isNotBlank() && link.startsWith("http")) {
                                    val category = when {
                                        title.contains(Regex("شهرداری|فرمانداری|استانداری|شورای شهر|شهردار|فرماندار|استاندار")) -> "مدیریتی"
                                        title.contains(Regex("ورزش|فوتبال|والیبال|بسکتبال")) -> "ورزشی"
                                        title.contains(Regex("حادثه|تصادف|آتش.?سوزی|غرق|نجات")) -> "حوادث"
                                        title.contains(Regex("فرهنگ|هنر|جشنواره|موسیقی|کتاب")) -> "فرهنگی"
                                        title.contains(Regex("اقتصاد|بازار|قیمت|سرمایه|صادرات")) -> "اقتصادی"
                                        else -> query.third
                                    }
                                    results.add(NewsArticle(title, link, source.ifBlank { query.first }, published, category, imageUrl = imageUrl))
                                    count++
                                }
                                insideEntry = false
                            }
                        }
                    }
                    event = parser.next()
                }
            }
            statuses.add("${query.first}: $count خبر")
        } catch (_: Exception) {
            statuses.add("${query.first}: خطای دریافت")
        } finally { connection?.disconnect() }
    }
    try {
        val kh = fetchKhabarfarsiGilan()
        results.addAll(kh.first)
        statuses.add("خبر فارسی گیلان: ${kh.first.size} خبر")
    } catch (_: Exception) { statuses.add("خبر فارسی گیلان: خطای دریافت") }
    fun priority(article: NewsArticle): Int {
        val text = (article.title + " " + article.source).lowercase()
        var score = 0
        if (text.contains("استانداری") || text.contains("gilan.ir")) score += 100
        if (text.contains("فرمانداری") || text.contains("فرماندار")) score += 90
        if (text.contains("شهرداری") || text.contains("شهردار") || text.contains("شورای شهر")) score += 85
        if (text.contains("لاهیجان") || text.contains("لنگرود") || text.contains("رشت") ||
            text.contains("آستانه") || text.contains("سیاهکل") || text.contains("رودسر") ||
            text.contains("رودبار") || text.contains("انزلی") || text.contains("آستارا")) score += 25
        if (article.category == "مدیریتی") score += 40
        return score
    }
    val unique = results.distinctBy { it.link }
        .filter { article ->
            val text = (article.title + " " + article.source).lowercase()
            text.contains(Regex("گیلان|لاهیجان|لنگرود|رشت|آستانه|سیاهکل|رودسر|رودبار|انزلی|آستارا|شهرداری|فرمانداری|استانداری"))
        }
        .sortedWith(compareByDescending<NewsArticle> { priority(it) }.thenByDescending { it.published })
        .take(20)
    return NewsFetchResult(unique, statuses)
}

private fun classifyNewsCategory(title: String): String {
    val value = title.lowercase()
    return when {
        value.contains(Regex("شهرداری|فرمانداری|استانداری|شورای شهر|شهردار|فرماندار|استاندار")) -> "مدیریتی"
        value.contains(Regex("ورزش|فوتبال|والیبال|بسکتبال|sport|football")) -> "ورزشی"
        value.contains(Regex("حادثه|تصادف|آتش.?سوزی|غرق|نجات|accident|fire")) -> "حوادث"
        value.contains(Regex("فرهنگ|هنر|جشنواره|موسیقی|کتاب|culture|art")) -> "فرهنگی"
        value.contains(Regex("اقتصاد|بازار|قیمت|سرمایه|صادرات|economy|market|oil|trade")) -> "اقتصادی"
        value.contains(Regex("سیاست|انتخابات|دولت|مجلس|تحریم|مذاکره|politic|election|sanction|diplomacy")) -> "سیاسی"
        else -> "بین‌الملل"
    }
}

private fun fetchRssSources(
    feeds: List<Pair<String, String>>,
    internationalIranOnly: Boolean
): NewsFetchResult {
    val results = mutableListOf<NewsArticle>()
    val statuses = mutableListOf<String>()
    val iranKeywords = Regex(
        """(?i)\biran\b|\biranian(s)?\b|\btehran\b|\bpersian gulf\b|\bstrait of hormuz\b|\bhormuz\b|\birgc\b|\biran[- ]nuclear\b|\bnuclear[- ]iran\b"""
    )
    feeds.forEach { (sourceName, address) ->
        var count = 0
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(address).openConnection() as HttpURLConnection).apply {
                connectTimeout = 9000
                readTimeout = 11000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 HamedAI/1.15.4")
                setRequestProperty("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml, */*")
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                statuses.add("$sourceName: HTTP $code")
                return@forEach
            }
            connection.inputStream.use { stream ->
                val parser = android.util.Xml.newPullParser()
                parser.setFeature(org.xmlpull.v1.XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                parser.setInput(stream, "UTF-8")
                var event = parser.eventType
                var insideEntry = false
                var title = ""
                var link = ""
                var published = ""
                var summary = ""
                var imageUrl = ""
                while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                    when (event) {
                        org.xmlpull.v1.XmlPullParser.START_TAG -> {
                            val tag = parser.name.substringAfter(':').lowercase()
                            when (tag) {
                                "item", "entry" -> {
                                    insideEntry = true
                                    title = ""; link = ""; published = ""; summary = ""; imageUrl = ""
                                }
                                "title" -> if (insideEntry) title = parser.nextText().trim()
                                "link" -> if (insideEntry) {
                                    val href = parser.getAttributeValue(null, "href")
                                    val rel = parser.getAttributeValue(null, "rel") ?: ""
                                    val type = parser.getAttributeValue(null, "type") ?: ""
                                    if (rel.equals("enclosure", true) && type.startsWith("image", true)) {
                                        if (imageUrl.isBlank()) imageUrl = href.orEmpty()
                                    } else if (href != null) {
                                        if (link.isBlank()) link = href.trim()
                                    } else {
                                        val textValue = parser.nextText().trim()
                                        if (link.isBlank()) link = textValue
                                    }
                                }
                                "enclosure", "thumbnail", "content" -> if (insideEntry && imageUrl.isBlank()) {
                                    val candidate = parser.getAttributeValue(null, "url")
                                        ?: parser.getAttributeValue(null, "href")
                                    val type = parser.getAttributeValue(null, "type") ?: ""
                                    val medium = parser.getAttributeValue(null, "medium") ?: ""
                                    if (!candidate.isNullOrBlank() &&
                                        (tag != "content" || medium.equals("image", true) || type.startsWith("image", true) || candidate.matches(Regex("""(?i).*\.(jpg|jpeg|png|webp|gif)(\?.*)?$""")))) {
                                        imageUrl = candidate.trim()
                                    }
                                }
                                "description", "summary", "encoded" -> if (insideEntry) {
                                    val rawSummary = parser.nextText()
                                    if (imageUrl.isBlank()) imageUrl = extractNewsImage(rawSummary)
                                    if (summary.isBlank()) summary = cleanNewsHtml(rawSummary).take(700)
                                }
                                "pubdate", "published", "updated", "date" -> if (insideEntry && published.isBlank()) {
                                    published = parser.nextText().trim()
                                }
                            }
                        }
                        org.xmlpull.v1.XmlPullParser.END_TAG -> {
                            val tag = parser.name.substringAfter(':').lowercase()
                            if ((tag == "item" || tag == "entry") && insideEntry) {
                                if (title.isNotBlank() && link.startsWith("http")) {
                                    val searchable = "$title $summary"
                                    if (!internationalIranOnly || iranKeywords.containsMatchIn(searchable)) {
                                        val sourceLabel = if (internationalIranOnly) "بین‌الملل: $sourceName" else "ایران: $sourceName"
                                        results.add(
                                            NewsArticle(
                                                title = title,
                                                link = link,
                                                source = sourceLabel,
                                                published = published,
                                                category = classifyNewsCategory(title),
                                                summary = summary,
                                                imageUrl = imageUrl
                                            )
                                        )
                                        count++
                                    }
                                }
                                insideEntry = false
                            }
                        }
                    }
                    event = parser.next()
                }
            }
            statuses.add("$sourceName: $count خبر مرتبط")
        } catch (e: Exception) {
            statuses.add("$sourceName: خطای دریافت (${e.message ?: "نامشخص"})")
        } finally {
            connection?.disconnect()
        }
    }
    val unique = results.distinctBy { it.link }.sortedByDescending { it.published }.take(40)
    return NewsFetchResult(unique, statuses)
}

private fun fetchIranNewsRss(): NewsFetchResult = fetchRssSources(
    listOf(
        "خبرگزاری مهر" to "https://www.mehrnews.com/rss",
        "اصلاحات نیوز" to "https://eslahatnews.com/fa/rss/allnews"
    ),
    internationalIranOnly = false
)

private fun fetchInternationalIranNewsRss(): NewsFetchResult = fetchRssSources(
    listOf(
        "Bloomberg" to "https://www.bloomberg.com/feeds/news.rss",
        "The New York Times - World" to "https://rss.nytimes.com/services/xml/rss/nyt/World.xml",
        "The New York Times - Middle East" to "https://rss.nytimes.com/services/xml/rss/nyt/MiddleEast.xml",
        "CNN - World" to "https://rss.cnn.com/rss/edition_world.rss",
        "BBC - World" to "https://feeds.bbci.co.uk/news/world/rss.xml",
        "Al Jazeera" to "https://www.aljazeera.com/xml/rss/all.xml"
    ),
    internationalIranOnly = true
)

private fun loadCachedNews(context: Context, cacheKey: String = "articles"): List<NewsArticle> = try {
    val raw = context.getSharedPreferences("hamed_ai_news", Context.MODE_PRIVATE).getString(cacheKey, "[]") ?: "[]"
    val array = JSONArray(raw)
    (0 until array.length()).mapNotNull { i ->
        val item = array.optJSONObject(i) ?: return@mapNotNull null
        NewsArticle(item.optString("title"), item.optString("link"), item.optString("source"),
            item.optString("published"), item.optString("category"), item.optString("summary"), item.optString("imageUrl"))
    }
} catch (_: Exception) { emptyList() }

private fun saveCachedNews(context: Context, articles: List<NewsArticle>, cacheKey: String = "articles") {
    val array = JSONArray()
    articles.take(40).forEach { a ->
        array.put(JSONObject().put("title", a.title).put("link", a.link).put("source", a.source)
            .put("published", a.published).put("category", a.category).put("summary", a.summary).put("imageUrl", a.imageUrl))
    }
    context.getSharedPreferences("hamed_ai_news", Context.MODE_PRIVATE).edit().putString(cacheKey, array.toString()).apply()
}

@Composable
private fun FeatureCard(title: String, subtitle: String, icon: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 17.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Surface(shape = RoundedCornerShape(15.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    Text(icon, fontSize = 25.sp, color = MaterialTheme.colorScheme.primary)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("‹", fontSize = 26.sp, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun PageHeader(title: String, subtitle: String, icon: String = "⚙") {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
    ) {
        Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Surface(shape = RoundedCornerShape(17.dp), color = Color.White.copy(alpha = 0.14f)) {
                Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                    Text(icon, fontSize = 28.sp, color = Color.White)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(title, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.82f))
            }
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
private fun JournalismPriorityTools(onNewsGenerated: (String, String, String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var rawNotes by remember { mutableStateOf("") }
    var topicFocus by remember { mutableStateOf("لاهیجان و شهرستان‌های گیلان") }
    var topicResult by remember { mutableStateOf("") }
    var topicLoading by remember { mutableStateOf(false) }
    var newsLoading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }

    val speechLauncher = rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull().orEmpty().trim()
            if (spoken.isNotBlank()) {
                rawNotes = if (rawNotes.isBlank()) spoken else rawNotes.trimEnd() + "\n" + spoken
                status = "متن گفتار به یادداشت‌های خام اضافه شد؛ پیش از تبدیل به خبر آن را بررسی کن."
            } else status = "گفتاری تشخیص داده نشد."
        } else {
            status = "تبدیل گفتار انجام نشد یا لغو شد."
        }
    }

    val audioFileLauncher = rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { audioUri ->
        if (audioUri != null) {
            try {
                val intent = Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
                    putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, "در حال تبدیل فایل صوتی به متن")
                    putExtra(android.speech.RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                    // Android 11+ recognizers may accept an existing audio URI.
                    putExtra("android.speech.extra.AUDIO_INJECT_SOURCE", audioUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                status = "فایل انتخاب شد؛ در حال ارسال برای تشخیص گفتار. پشتیبانی به برنامه تشخیص گفتار گوشی بستگی دارد."
                speechLauncher.launch(intent)
            } catch (_: Exception) {
                status = "امکان پردازش این فایل با سرویس تشخیص گفتار گوشی وجود ندارد."
            }
        }
    }

    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(3.dp)) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("🎙 خبرنگار میدانی", style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary)
            Text("یادداشت‌ها را تایپ کن یا با گفتار به متن تبدیل کن؛ سپس از آن پیش‌نویس خبر بساز.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(
                value = rawNotes, onValueChange = { rawNotes = it },
                modifier = Modifier.fillMaxWidth(), minLines = 4,
                label = { Text("یادداشت خام، نکات جلسه یا متن مصاحبه") },
                placeholder = { Text("چه کسی؟ چه اتفاقی؟ کجا؟ چه زمانی؟ اعداد و نقل‌قول‌های دقیق...") }
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    try {
                        val intent = Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
                            putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, "متن مصاحبه یا گزارش را بیان کن")
                            putExtra(android.speech.RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                        }
                        speechLauncher.launch(intent)
                    } catch (_: Exception) {
                        status = "سرویس تشخیص گفتار روی این گوشی در دسترس نیست."
                    }
                }, modifier = Modifier.weight(1f)) { Text("🎤 تبدیل گفتار به متن") }
                OutlinedButton(onClick = { rawNotes = ""; status = "" },
                    modifier = Modifier.weight(1f)) { Text("پاک‌کردن یادداشت") }
            }
            OutlinedButton(
                onClick = { audioFileLauncher.launch("audio/*") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("📁 بارگذاری فایل صوتی ذخیره‌شده")
            }
            Text(
                "فایل صوتی را از حافظه گوشی انتخاب کن. پشتیبانی از تبدیل فایل به متن به سرویس تشخیص گفتار نصب‌شده روی گوشی بستگی دارد.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = {
                scope.launch {
                    newsLoading = true
                    status = "در حال تنظیم پیش‌نویس خبر از اطلاعات واردشده..."
                    try {
                        val prompt = """تو دبیر ارشد یک رسانه خبری فارسی‌زبان هستی. یادداشت‌های خام خبرنگار را به پیش‌نویس خبر تبدیل کن.
فقط از اطلاعات موجود در یادداشت‌ها استفاده کن. هیچ نام، سمت، تاریخ، ساعت، مکان، عدد، نقل‌قول، علت، پیامد یا جزئیات دیگری را حدس نزن یا اضافه نکن.
اگر اطلاعاتی ناقص یا مبهم است، آن را قطعی جلوه نده و در انتهای فیلد body یک بخش کوتاه با عنوان «موارد نیازمند تکمیل» بنویس و فقط موارد واقعاً نامشخص را فهرست کن.
نقل‌قول‌ها را فقط در صورت وجود عین عبارت در یادداشت‌ها داخل گیومه بیاور. گفته‌های افراد را به خودشان نسبت بده.
متن را با هرم وارونه، فارسی معیار و در ۲ تا ۴ پاراگراف تنظیم کن. اگر یادداشت‌ها برای خبر کامل کافی نیستند، متن را کوتاه نگه دار.
خروجی فقط JSON معتبر و بدون Markdown باشد:
{"headline":"تیتر دقیق","alternatives":["تیتر رسمی","تیتر رسانه‌ای","تیتر کوتاه"],"lead":"لید یک پاراگرافی","body":"متن خبر"}
یادداشت‌های خبرنگار:
${rawNotes}"""
                        val answer = withContext(Dispatchers.IO) {
                            requestCloudflarePrompt(context, prompt.take(11000))
                        }
                        val jsonText = Regex("\\{[\\s\\S]*\\}").find(answer)?.value
                            ?: throw IllegalStateException("پاسخ مدل قالب JSON نداشت.")
                        val json = JSONObject(jsonText)
                        val h = json.optString("headline").trim()
                        val l = json.optString("lead").trim()
                        val b = json.optString("body").trim()
                        if (h.isBlank() || b.isBlank()) throw IllegalStateException("تیتر یا متن خبر خالی است.")
                        onNewsGenerated(h, l, b)
                        status = "پیش‌نویس ساخته شد و به فرم اصلی خبرنگاری منتقل شد؛ پیش از انتشار همه جزئیات را بررسی کن."
                    } catch (e: Exception) {
                        status = "ساخت خبر ناموفق بود: ${e.message ?: "خطای نامشخص"}"
                    } finally { newsLoading = false }
                }
            }, enabled = rawNotes.isNotBlank() && !newsLoading, modifier = Modifier.fillMaxWidth()) {
                Text(if (newsLoading) "در حال تنظیم خبر..." else "✦ تبدیل یادداشت خام به خبر")
            }
            if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary)
        }
    }

    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(3.dp)) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("💡 سوژه‌یاب خبری", style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary)
            Text("برای منطقه یا حوزه موردنظر، ایده‌های قابل پیگیری و سؤال‌های تحقیقی پیشنهاد می‌دهد؛ این پیشنهادها خبر تأییدشده یا گزارش زنده نیستند.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(value = topicFocus, onValueChange = { topicFocus = it },
                modifier = Modifier.fillMaxWidth(), label = { Text("منطقه یا حوزه موردنظر") },
                placeholder = { Text("مثلاً لاهیجان، محیط زیست، مدیریت شهری، ورزش") }, minLines = 1)
            Button(onClick = {
                scope.launch {
                    topicLoading = true
                    topicResult = "در حال طراحی سوژه‌ها..."
                    try {
                        val prompt = """برای یک خبرنگار محلی، ۷ ایده سوژه روزنامه‌نگارانه و قابل پیگیری درباره این حوزه پیشنهاد بده: «$topicFocus».
ایده‌ها را به شکل پیشنهاد پژوهش و پیگیری بنویس، نه خبر روز و نه ادعای وقوع یک رویداد. وانمود نکن که اطلاعات زنده یا منابع را بررسی کرده‌ای.
برای هر ایده این موارد را بیاور:
۱) عنوان کوتاه سوژه
۲) زاویه خبری و چرایی اهمیت آن برای مردم
۳) سه سؤال مشخص برای پیگیری
۴) اشخاص یا نهادهایی که خبرنگار می‌تواند برای دریافت پاسخ به آن‌ها مراجعه کند، بدون ساختن نام افراد
۵) اسناد یا داده‌هایی که باید مطالبه یا بررسی شوند.
سوژه‌ها متنوع، مشخص، قابل اجرا و متناسب با روزنامه‌نگاری محلی باشند. از ادعاهای اثبات‌نشده، اتهام‌زنی و اطلاعات ساختگی پرهیز کن. اگر موضوعی نیازمند داده به‌روز است، صریحاً بگو باید بررسی شود."""
                        topicResult = withContext(Dispatchers.IO) {
                            requestCloudflarePrompt(context, prompt.take(9000))
                        }.trim()
                    } catch (e: Exception) {
                        topicResult = "دریافت پیشنهاد سوژه ناموفق بود: ${e.message ?: "خطای نامشخص"}"
                    } finally { topicLoading = false }
                }
            }, enabled = topicFocus.isNotBlank() && !topicLoading, modifier = Modifier.fillMaxWidth()) {
                Text(if (topicLoading) "در حال پیشنهاد سوژه..." else "✦ پیشنهاد سوژه‌های خبری")
            }
            if (topicResult.isNotBlank()) {
                OutlinedTextField(value = topicResult, onValueChange = { topicResult = it },
                    modifier = Modifier.fillMaxWidth(), minLines = 7, maxLines = 20,
                    label = { Text("پیشنهادهای سوژه؛ قابل ویرایش") })
                OutlinedButton(onClick = {
                    val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clip.setPrimaryClip(ClipData.newPlainText("سوژه‌های خبری", topicResult))
                    status = "پیشنهادهای سوژه کپی شدند."
                }, modifier = Modifier.fillMaxWidth()) { Text("کپی پیشنهادها") }
            }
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
    var aiGenerating by remember { mutableStateOf(false) }
    var aiMessage by remember { mutableStateOf("") }
    var alternativeHeadlines by remember { mutableStateOf<List<String>>(emptyList()) }
    var imageUrl by remember { mutableStateOf("") }
    var publishedPostUrl by remember { mutableStateOf("") }
    var sendingPhotoTelegram by remember { mutableStateOf(false) }
    var categories by remember { mutableStateOf<List<WpCategory>>(emptyList()) }
    var selectedIds by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var categoryMessage by remember { mutableStateOf("برای دریافت دسته‌بندی‌ها، دکمه دریافت را بزن.") }
    var loadingCategories by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val body = bodyValue.text
    val telegramImageUrl = Regex("""!\[تصویر\]\((https?://[^)]+)\)""")
        .findAll(body).lastOrNull()?.groupValues?.getOrNull(1).orEmpty()
    val telegramCaption = buildString {
        append("📰 ").append(headline.trim())
        append("\n\n").append(lead.trim())
        append("\n\n🔗 ").append(publishedPostUrl.trim())
        append("\n\nــــــــــــــــــــ\n\n")
        append("بله\n🆔 https://ble.ir/abrishampress")
        append("\n\nتلگرام\n🆔 https://t.me/abrishampress")
    }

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

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("ابزار خبرنگاری", fontSize = 26.sp, color = MaterialTheme.colorScheme.primary)
        JournalismPriorityTools { generatedHeadline, generatedLead, generatedBody ->
            headline = generatedHeadline
            lead = generatedLead
            bodyValue = TextFieldValue(generatedBody)
            showPreview = false
            alternativeHeadlines = emptyList()
        }
        OutlinedTextField(headline, { headline = it }, Modifier.fillMaxWidth(),
            label = { Text("تیتر خبر") }, minLines = 2)
        OutlinedTextField(lead, { lead = it }, Modifier.fillMaxWidth(),
            label = { Text("لید خبر") }, minLines = 3)
        OutlinedTextField(bodyValue, { bodyValue = it }, Modifier.fillMaxWidth(),
            label = { Text("متن اصلی خبر") },
            placeholder = { Text("متن خبر را وارد کن؛ مکان‌نما را در محل درج تصویر قرار بده.") }, minLines = 7)
        Button(onClick = {
            scope.launch {
                aiGenerating = true; aiMessage = "هوش مصنوعی در حال بررسی متن خبر است..."
                try {
                    val prompt = """تو دبیر ارشد سرویس خبر یک رسانه حرفه‌ای فارسی‌زبان هستی. متن خبرنگار را با معیارهای روزنامه‌نگاری حرفه‌ای تحلیل کن.
خروجی فقط JSON معتبر و بدون Markdown با این ساختار باشد:
{"headlines":["تیتر رسمی","تیتر رسانه‌ای","تیتر کوتاه"],"lead":"لید نهایی"}
معیارهای تیتر:
- سه تیتر از نظر زاویه و ساختار متفاوت باشند: رسمی و مستقیم؛ رسانه‌ای و دارای ارزش خبری؛ کوتاه و مناسب شبکه اجتماعی.
- تیتر دقیق، روشن، مشخص و ترجیحاً ۸ تا ۱۴ واژه باشد؛ فعل و کنش اصلی خبر را تا حد امکان روشن کند.
- از کلی‌گویی، عبارت‌های اداری بی‌اثر، بازی با کلمات، ابهام، اغراق، کلیک‌بیت و تکرار عین عبارت متن دوری کن.
- مهم‌ترین ارزش خبری را برجسته کن؛ اگر خبر درباره تصمیم، تغییر، رویداد یا پیامد مشخصی است همان را در تیتر بیاور.
معیارهای لید:
- یک پاراگراف مستقل، حدود ۳۰ تا ۵۰ واژه و مکمل تیتر باشد، نه تکرار آن.
- اصل رویداد و مهم‌ترین اطلاعات پاسخ‌گوی چه کسی، چه چیزی، کجا و چه زمانی را در صورت وجود بیان کند.
- با مهم‌ترین خبر شروع شود؛ مقدمه‌چینی، تعارف، توصیف‌های تبلیغاتی و عبارت‌های کلیشه‌ای نداشته باشد.
اصول صحت:
- هیچ نام، سمت، تاریخ، عدد، مکان، نقل‌قول، علت یا پیامدی را که در متن نیست اضافه نکن.
- اگر اطلاعاتی موجود نیست، حذفش کن؛ حدس نزن و ابهام را قطعی جلوه نده.
- اعداد و نام‌ها را عیناً حفظ کن. لحن فارسی معیار، روان و خبری باشد.
- فقط JSON خواسته‌شده را برگردان؛ توضیح اضافه ننویس.
متن خبر:
$body"""
                    val answer = withContext(Dispatchers.IO) { requestCloudflarePrompt(context, prompt) }
                    val jsonText = Regex("\\{[\\s\\S]*\\}").find(answer)?.value
                        ?: throw IllegalStateException("پاسخ مدل قالب JSON نداشت.")
                    val json = JSONObject(jsonText)
                    val headlineArray = json.optJSONArray("headlines")
                    alternativeHeadlines = headlineArray?.let { arr ->
                        (0 until arr.length()).map { arr.optString(it).trim() }.filter { it.isNotBlank() }.distinct().take(3)
                    } ?: emptyList()
                    headline = alternativeHeadlines.firstOrNull().orEmpty()
                    lead = json.optString("lead", "").trim()
                    if (headline.isBlank() || lead.isBlank()) throw IllegalStateException("تیتر یا لید از پاسخ استخراج نشد.")
                    aiMessage = "تیتر و لید پیشنهادی آماده شد؛ قبل از انتشار بررسی و در صورت نیاز ویرایش کن."
                } catch (e: Exception) { aiMessage = "تولید تیتر و لید ناموفق بود: ${e.message ?: "خطای نامشخص"}" }
                finally { aiGenerating = false }
            }
        }, enabled = body.isNotBlank() && !aiGenerating, modifier = Modifier.fillMaxWidth()) {
            Text(if (aiGenerating) "در حال تولید تیتر و لید..." else "✦ تولید تیتر و لید با هوش مصنوعی")
        }
        if (alternativeHeadlines.isNotEmpty()) {
            Text("سه پیشنهاد تیتر؛ برای انتخاب لمس کن", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            alternativeHeadlines.forEachIndexed { index, option ->
                OutlinedButton(onClick = { headline = option }, modifier = Modifier.fillMaxWidth()) {
                    Text("${index + 1}. $option")
                }
            }
        }
        if (aiMessage.isNotBlank()) Text(aiMessage, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary)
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
            OutlinedTextField(
                value = publishedPostUrl,
                onValueChange = { publishedPostUrl = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("لینک مطلب منتشرشده در سایت ابریشم پرس") },                placeholder = { Text("پس از انتشار در سایت، لینک اینجا قرار می‌گیرد.") },
                singleLine = true
            )
            Text("پیش‌نمایش کپشن عکس تلگرام", style = MaterialTheme.typography.titleMedium)
            Card(Modifier.fillMaxWidth()) { Text(telegramCaption, Modifier.padding(14.dp)) }
            Text(
                if (telegramImageUrl.isBlank()) "برای ارسال عکس، ابتدا لینک مستقیم تصویر را در متن خبر درج کن."
                else "تصویر آماده ارسال است: ${telegramImageUrl.take(70)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = {
                    scope.launch {
                        sendingPhotoTelegram = true
                        try {
                            val count = telegramCaption.codePointCount(0, telegramCaption.length)
                            if (count > 1024) {
                                throw IllegalStateException("کپشن بیش از محدودیت ۱۰۲۴ نویسه تلگرام است؛ لید را کوتاه‌تر کن.")
                            }
                            val result = withContext(Dispatchers.IO) {
                                sendPhotoCaptionToTelegram(telegramImageUrl, telegramCaption, publishedPostUrl.trim())
                            }
                            aiMessage = result
                        } catch (e: Exception) {
                            aiMessage = "ارسال عکس انجام نشد: ${e.message ?: "خطای ارتباط"}"
                        } finally { sendingPhotoTelegram = false }
                    }
                },
                enabled = !sendingPhotoTelegram && telegramImageUrl.isNotBlank() &&
                    headline.isNotBlank() && lead.isNotBlank() &&
                    publishedPostUrl.startsWith("https://"),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (sendingPhotoTelegram) "در حال ارسال عکس و کپشن..." else "📷 ارسال عکس و کپشن به تلگرام")
            }
            if (aiMessage.isNotBlank()) Text(aiMessage, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary)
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
                    val publishedLink = Regex("""https?://\S+""").find(publishMessage)?.value?.trimEnd('.', ',', ')')
                    if (publishMessage.contains("خبر با موفقیت منتشر شد") && !publishedLink.isNullOrBlank()) {
                        publishedPostUrl = publishedLink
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
            headline = ""; lead = ""; bodyValue = TextFieldValue(""); showPreview = false; selectedIds = emptySet(); aiMessage = ""; alternativeHeadlines = emptyList(); publishedPostUrl = ""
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
            return "خبر با موفقیت منتشر شد.\n" + result.optString("link")
        }
        val detail = try { JSONObject(response).optString("message", response) } catch (_: Exception) { response }
        return "خطای وردپرس ($code): $detail"
    } finally { connection.disconnect() }
}

@Composable
private fun ManagementPage(onOpenAi: () -> Unit, onOpenWebsite: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader("مرکز مدیریت", "تنظیم و کنترل سرویس‌های متصل به حامد AI", "⚙")
        Text("سرویس‌های اصلی", style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface)
        FeatureCard("تنظیمات هوش مصنوعی", "مدیریت Cloudflare Gateway و آزمایش اتصال مدل", "✦", onOpenAi)
        FeatureCard("مدیریت سایت", "اتصال امن وردپرس و تنظیمات انتشار مطالب", "▣", onOpenWebsite)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("✓", fontSize = 22.sp, color = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("حفاظت از اطلاعات", style = MaterialTheme.typography.titleSmall)
                    Text("نشانی سرویس‌ها در حافظه خصوصی و رمز عبور وردپرس به‌صورت رمزگذاری‌شده روی گوشی نگهداری می‌شود.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun AiSettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("hamed_ai_cloudflare", Context.MODE_PRIVATE) }
    var workerUrl by remember { mutableStateOf(prefs.getString("worker_url", "") ?: "") }
    var message by remember { mutableStateOf("") }
    var testing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PageHeader("تنظیمات هوش مصنوعی", "اتصال امن به مدل GLM-4.7-Flash", "✦")
        Text("نشانی سرویس", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = workerUrl,
            onValueChange = { workerUrl = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("نشانی Cloudflare Worker") },
            placeholder = { Text("https://your-worker.workers.dev") },
            singleLine = true        )
        Button(
            onClick = {
                val value = workerUrl.trim().trimEnd('/')
                if (value.startsWith("https://") && runCatching { URL(value).host.isNotBlank() }.getOrDefault(false)) {
                    workerUrl = value
                    prefs.edit().putString("worker_url", value).apply()
                    message = "نشانی اتصال ذخیره شد."
                } else {
                    message = "نشانی معتبر باید با https:// شروع شود."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("ذخیره تنظیمات") }
        OutlinedButton(
            onClick = {
                val value = workerUrl.trim().trimEnd('/')
                if (!value.startsWith("https://")) {
                    message = "ابتدا نشانی معتبر را وارد و ذخیره کن."
                } else {
                    prefs.edit().putString("worker_url", value).apply()
                    scope.launch {
                        testing = true
                        message = try {
                            withContext(Dispatchers.IO) {
                                val c = URL(value).openConnection() as HttpURLConnection
                                try {
                                    c.connectTimeout = 10000
                                    c.readTimeout = 10000
                                    c.requestMethod = "GET"
                                    val code = c.responseCode
                                    val text = (if (code in 200..299) c.inputStream else c.errorStream)
                                        ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                                    if (code !in 200..299) "Gateway پاسخ ناموفق داد (HTTP $code)."
                                    else if (JSONObject(text).optString("status") == "ok") "اتصال به Hamed AI Gateway موفق است."
                                    else "سرور در دسترس است، اما پاسخ وضعیت مورد انتظار را نداد."
                                } finally { c.disconnect() }
                            }
                        } catch (e: Exception) {
                            "بررسی اتصال ناموفق بود: " + (e.message ?: "خطای ناشناخته")
                        }
                        testing = false
                    }
                }
            },
            enabled = !testing,
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (testing) "در حال بررسی..." else "بررسی اتصال") }
        if (message.isNotBlank()) {
            Text(message, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
        }
        Text("نشانی Worker فقط یک‌بار ذخیره می‌شود و با به‌روزرسانی عادی برنامه باقی می‌ماند.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = onBack, modifier = Modifier.align(Alignment.End)) { Text("بازگشت به مدیریت") }
    }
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
        PageHeader("اتصال به وردپرس", "مدیریت امن سایت و انتشار محتوا", "▣")
        Text("اطلاعات ورود", style = MaterialTheme.typography.titleMedium)
        Text("از Application Password استفاده کن، نه رمز اصلی حساب وردپرس. اطلاعات اتصال در حافظه رمزگذاری‌شده همین گوشی ذخیره می‌شوند.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
private fun ReminderDropdown(label: String, value: String, choices: List<String>, onChoose: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) { Text("$label: $value") }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            choices.forEach { choice -> DropdownMenuItem(text = { Text(choice) }, onClick = { onChoose(choice); expanded = false }) }
        }
    }
}

private fun reminderDigits(value: String): String = value.map {
    if (it in '۰'..'۹') ('0'.code + it.code - '۰'.code).toChar() else it
}.joinToString("")

private fun persianReminderDigits(value: String): String = value.map {
    if (it in '0'..'9') ('۰'.code + it.code - '0'.code).toChar() else it
}.joinToString("")

@Composable
private fun RemindersPage() {
    val context = LocalContext.current
    val reminders = remember { mutableStateListOf<Reminder>().apply { addAll(loadReminders(context)) } }
    var title by remember { mutableStateOf("") }
    var dateTime by remember { mutableStateOf("") }
    var selectedYear by remember { mutableStateOf("۱۴۰۵") }
    var selectedMonth by remember { mutableStateOf("۰۹") }
    var selectedDay by remember { mutableStateOf("۱۵") }
    var selectedHour by remember { mutableStateOf("۱۰") }
    var selectedMinute by remember { mutableStateOf("۳۰") }
    var editingId by remember { mutableStateOf<Long?>(null) }
    var message by remember { mutableStateOf("") }
    var showDone by remember { mutableStateOf(false) }
    val notificationPermission = rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        message = if (granted) "اجازه اعلان فعال شد." else "اجازه اعلان داده نشد؛ از تنظیمات برنامه آن را فعال کن."
    }

    LaunchedEffect(Unit) {
        reminders.forEach { reminder ->
            if (!reminder.completed && reminder.triggerAtMillis > System.currentTimeMillis()) {
                ReminderAlarm.schedule(context, reminder.id, reminder.title, reminder.triggerAtMillis)
            }
        }
    }

    fun saveAndSchedule() {
        saveReminders(context, reminders)
        reminders.forEach { reminder ->
            if (!reminder.completed && reminder.triggerAtMillis > System.currentTimeMillis()) {
                ReminderAlarm.schedule(context, reminder.id, reminder.title, reminder.triggerAtMillis)
            } else {
                ReminderAlarm.cancel(context, reminder.id)
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
        ) {
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                Surface(shape = RoundedCornerShape(18.dp), color = Color.White.copy(alpha = .16f)) {
                    Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                        Text("◷", fontSize = 32.sp, color = Color.White)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("یادآوری‌ها", fontSize = 25.sp, color = Color.White)
                    Text("برنامه‌ریزی کارهای مهم و دریافت اعلان به‌موقع",
                        style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = .82f))
                }
            }
        }
        Text("ساخت یا ویرایش یادآوری", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        OutlinedTextField(
            value = title, onValueChange = { title = it }, modifier = Modifier.fillMaxWidth(),
            label = { Text("عنوان یادآوری") }, singleLine = true,
            leadingIcon = { Text("✎", color = MaterialTheme.colorScheme.primary, fontSize = 20.sp) },
            shape = RoundedCornerShape(18.dp)
        )
        Text("▦  تاریخ شمسی", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.weight(1.2f)) { ReminderDropdown("سال", selectedYear, (1405..1415).map { persianReminderDigits(it.toString()) }) { selectedYear = it } }
            Box(Modifier.weight(1f)) { ReminderDropdown("ماه", selectedMonth, (1..12).map { persianReminderDigits("%02d".format(it)) }) { selectedMonth = it } }
            Box(Modifier.weight(1f)) { ReminderDropdown("روز", selectedDay, (1..31).map { persianReminderDigits("%02d".format(it)) }) { selectedDay = it } }
        }
        Text("◷  ساعت و دقیقه", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.weight(1f)) { ReminderDropdown("ساعت", selectedHour, (0..23).map { persianReminderDigits("%02d".format(it)) }) { selectedHour = it } }
            Box(Modifier.weight(1f)) { ReminderDropdown("دقیقه", selectedMinute, (0..59).map { persianReminderDigits("%02d".format(it)) }) { selectedMinute = it } }
        }
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp),
            color = MaterialTheme.colorScheme.secondaryContainer) {
            Text("◷  زمان انتخاب‌شده: ${selectedYear}/${selectedMonth}/${selectedDay} - ${selectedHour}:${selectedMinute}",
                Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    dateTime = "${reminderDigits(selectedYear)}/${reminderDigits(selectedMonth)}/${reminderDigits(selectedDay)} - ${reminderDigits(selectedHour)}:${reminderDigits(selectedMinute)}"
                    val parsed = parseJalaliDateTime(dateTime)
                    if (title.isBlank()) message = "عنوان یادآوری را وارد کن."
                    else if (parsed == null) message = "تاریخ یا ساعت معتبر نیست. نمونه: ۱۴۰۵/۰۹/۱۵ - ۱۰:۳۰"
                    else if (parsed <= System.currentTimeMillis()) message = "زمان یادآوری باید در آینده باشد."
                    else {
                        val old = editingId
                        if (old != null) {
                            val index = reminders.indexOfFirst { it.id == old }
                            if (index >= 0) {
                                ReminderAlarm.cancel(context, old)
                                reminders[index] = Reminder(old, title.trim(), dateTime.trim(), parsed, false)
                            }
                        } else {
                            reminders.add(Reminder(System.currentTimeMillis(), title.trim(), dateTime.trim(), parsed, false))
                        }
                        saveAndSchedule()
                        title = ""; dateTime = ""; editingId = null
                        message = "یادآوری ذخیره و زمان‌بندی شد."
                    }
                },
                modifier = Modifier.weight(1f)
            ) { Text(if (editingId == null) "＋  ثبت یادآوری" else "✓  ذخیره ویرایش") }
            if (editingId != null) {
                OutlinedButton(onClick = { editingId = null; title = ""; dateTime = "" }) { Text("انصراف") }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                if (android.os.Build.VERSION.SDK_INT >= 33) {
                    notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                } else message = "در این نسخه اندروید مجوز جداگانه اعلان لازم نیست."
            }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(15.dp)) { Text("🔔  اجازه اعلان") }
            OutlinedButton(onClick = {
                if (android.os.Build.VERSION.SDK_INT >= 31) {
                    val intent = Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:" + context.packageName))
                    try { context.startActivity(intent) }
                    catch (_: Exception) {
                        context.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:" + context.packageName)))
                    }
                } else message = "در این نسخه اندروید مجوز ویژه آلارم لازم نیست."
            }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(15.dp)) { Text("⏱  تنظیم آلارم دقیق") }
        }
        if (message.isNotBlank()) Text(message, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("فهرست یادآوری‌ها", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary)
            TextButton(onClick = { showDone = !showDone }) {
                Text(if (showDone) "نمایش همه" else "✓ انجام‌شده‌ها")
            }
        }
        val visible = (if (showDone) reminders.filter { it.completed } else reminders).sortedBy { it.triggerAtMillis }
        if (visible.isEmpty()) {
            Text(if (showDone) "یادآوری انجام‌شده‌ای وجود ندارد." else "هنوز یادآوری فعالی ثبت نکرده‌ای.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                itemsIndexed(visible, key = { _, item -> item.id }) { _, reminder ->
                    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)) {
                        Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = reminder.completed, onCheckedChange = { checked ->
                                    val index = reminders.indexOfFirst { it.id == reminder.id }
                                    if (index >= 0) {
                                        reminders[index] = reminder.copy(completed = checked)
                                        if (checked) ReminderAlarm.cancel(context, reminder.id)
                                        saveAndSchedule()
                                    }
                                })
                                Column(Modifier.weight(1f)) {
                                    Text(reminder.title, style = MaterialTheme.typography.titleMedium,
                                        color = if (reminder.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary)
                                    Text("◷  ${reminder.dateTime}", style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                TextButton(onClick = {
                                    editingId = reminder.id; title = reminder.title; dateTime = reminder.dateTime
                                    val parts = normalizeDigits(reminder.dateTime).split(Regex("[ /:-]+"))
                                    if (parts.size >= 5) {
                                        selectedYear = persianReminderDigits(parts[0])
                                        selectedMonth = persianReminderDigits(parts[1].padStart(2, '0'))
                                        selectedDay = persianReminderDigits(parts[2].padStart(2, '0'))
                                        selectedHour = persianReminderDigits(parts[3].padStart(2, '0'))
                                        selectedMinute = persianReminderDigits(parts[4].padStart(2, '0'))
                                    }
                                    showDone = false
                                }) { Text("✎  ویرایش") }
                                TextButton(onClick = {
                                    ReminderAlarm.cancel(context, reminder.id)
                                    reminders.removeAll { it.id == reminder.id }
                                    saveReminders(context, reminders)
                                    message = "یادآوری حذف شد."
                                }) { Text("⌫  حذف") }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun normalizeDigits(value: String): String {
    val persian = "۰۱۲۳۴۵۶۷۸۹"
    val arabic = "٠١٢٣٤٥٦٧٨٩"
    return value.map { ch ->
        when {
            ch in persian -> ('0'.code + persian.indexOf(ch)).toChar()
            ch in arabic -> ('0'.code + arabic.indexOf(ch)).toChar()
            else -> ch
        }
    }.joinToString("")
}

private fun parseJalaliDateTime(input: String): Long? {    return try {
        val normalized = normalizeDigits(input).trim()
        val parts = normalized.split(Regex("\\s*[-–—]\\s*"), limit = 2)
        if (parts.size != 2) return null
        val date = parts[0].trim().split('/')
        val time = parts[1].trim().split(':')
        if (date.size != 3 || time.size != 2) return null
        val jy = date[0].toInt(); val jm = date[1].toInt(); val jd = date[2].toInt()
        val hour = time[0].toInt(); val minute = time[1].toInt()
        if (jy !in 1300..1500 || jm !in 1..12 || jd !in 1..31 || hour !in 0..23 || minute !in 0..59) return null
        val g = jalaliToGregorian(jy, jm, jd) ?: return null
        val cal = java.util.Calendar.getInstance()
        cal.clear()
        cal.set(g[0], g[1] - 1, g[2], hour, minute, 0)
        cal.timeInMillis
    } catch (_: Exception) { null }
}

private fun jalaliToGregorian(jyInput: Int, jm: Int, jd: Int): IntArray? {
    if (jm !in 1..12 || jd < 1) return null
    val jy = jyInput + 1595
    var days = -355668 + 365 * jy + (jy / 33) * 8 + ((jy % 33 + 3) / 4) + jd
    days += if (jm < 7) (jm - 1) * 31 else (jm - 7) * 30 + 186
    var gy = 400 * (days / 146097)
    days %= 146097
    if (days > 36524) {
        gy += 100 * ((days - 1) / 36524)
        days = (days - 1) % 36524
        if (days >= 365) days++
    }
    gy += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
        gy += (days - 1) / 365
        days = (days - 1) % 365
    }
    var gd = days + 1
    val leap = (gy % 4 == 0 && gy % 100 != 0) || gy % 400 == 0
    val monthDays = intArrayOf(31, if (leap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
    var gm = 0
    while (gm < 12 && gd > monthDays[gm]) { gd -= monthDays[gm]; gm++ }
    if (gm !in 0..11) return null
    if (jm <= 6 && jd > 31 || jm in 7..11 && jd > 30) return null
    if (jm == 12 && jd > 30) return null
    if (jm == 12 && jd == 30) {
        val nextYear = jalaliToGregorian(jyInput + 1, 1, 1) ?: return null
        val candidate = java.util.Calendar.getInstance()
        candidate.clear()
        candidate.set(gy, gm, gd)
        candidate.add(java.util.Calendar.DAY_OF_MONTH, 1)
        if (candidate.get(java.util.Calendar.YEAR) != nextYear[0] ||
            candidate.get(java.util.Calendar.MONTH) + 1 != nextYear[1] ||
            candidate.get(java.util.Calendar.DAY_OF_MONTH) != nextYear[2]) return null
    }
    return intArrayOf(gy, gm + 1, gd)
}
 
private fun loadReminders(context: Context): List<Reminder> {
    return try {
        val prefs = context.getSharedPreferences("hamed_ai", Context.MODE_PRIVATE)
        val raw = prefs.getString("reminders", "[]") ?: "[]"
        val array = JSONArray(raw)
        val migrated = (0 until array.length()).mapNotNull { i ->
            val item = array.optJSONObject(i) ?: return@mapNotNull null
            val title = item.optString("title", "").trim()
            val dateTime = item.optString("dateTime", "").trim()
            if (title.isBlank()) return@mapNotNull null
            val id = item.optLong("id", 0L).takeIf { it != 0L } ?: (System.currentTimeMillis() + i)
            val trigger = item.optLong("triggerAtMillis", 0L).takeIf { it > 0L }
                ?: parseJalaliDateTime(dateTime) ?: 0L
            Reminder(id, title, dateTime, trigger, item.optBoolean("completed", false))
        }
        val needsMigration = (0 until array.length()).any { i ->
            val item = array.optJSONObject(i)
            item != null && (!item.has("id") || !item.has("triggerAtMillis") || !item.has("completed"))
        }
        if (needsMigration) saveReminders(context, migrated)
        migrated
    } catch (_: Exception) { emptyList() }
}

private fun saveReminders(context: Context, reminders: List<Reminder>) {
    val array = JSONArray()
    reminders.forEach {
        array.put(JSONObject().put("id", it.id).put("title", it.title)
            .put("dateTime", it.dateTime).put("triggerAtMillis", it.triggerAtMillis)
            .put("completed", it.completed))
    }
    context.getSharedPreferences("hamed_ai", Context.MODE_PRIVATE)
        .edit().putString("reminders", array.toString()).apply()
}



@Composable
private fun ITToolsPage() {
    var host by remember { mutableStateOf("") }
    var selectedTool by remember { mutableStateOf("ping") }
    var running by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("") }
    var ipAddress by remember { mutableStateOf("192.168.1.10") }
    var prefix by remember { mutableStateOf("24") }
    var subnetResult by remember { mutableStateOf("") }
    var ticketTitle by remember { mutableStateOf("") }
    var ticketDescription by remember { mutableStateOf("") }
    val context = LocalContext.current
    var tickets by remember { mutableStateOf(loadItTickets(context)) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PageHeader("جعبه‌ابزار فناوری اطلاعات", "ابزارهای شبکه، عیب‌یابی و پشتیبانی IT", "⌘")
        Text("ابزارهای شبکه", style = MaterialTheme.typography.titleLarge)
        val tools = listOf("ping" to "Ping", "trace" to "Traceroute", "dns" to "DNS", "network" to "وضعیت شبکه", "http" to "بررسی وب", "tickets" to "درخواست پشتیبانی")
        tools.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { (key, label) ->
                    FilterChip(selected = selectedTool == key, onClick = { selectedTool = key; result = "" },
                        label = { Text(label) }, modifier = Modifier.weight(1f))
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        when (selectedTool) {
            "ping", "trace", "dns", "http" -> {
                Text(when (selectedTool) {
                    "ping" -> "آزمون ارتباط با یک IP یا نام دامنه"
                    "trace" -> "نمایش مسیر رسیدن بسته‌ها به یک مقصد (حداکثر ۲۰ گام)"
                    "dns" -> "تبدیل نام دامنه به IP و نمایش رکوردهای قابل resolve"
                    else -> "بررسی پاسخ HTTP/HTTPS یک وب‌سایت"
                }, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(host, { host = it }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text("فقط یک IP یا نام دامنه") },
                    placeholder = { Text("مثلاً 192.168.1.1 یا example.com") })
                Button(onClick = {
                    val target = host.trim()
                    if (target.isBlank()) result = "یک IP یا نام دامنه وارد کن."
                    else {
                        running = true; result = "در حال اجرا..."
                        scope.launch {
                            result = withContext(Dispatchers.IO) {
                                when (selectedTool) {
                                    "ping" -> runPing(target)
                                    "trace" -> runTraceRoute(target)
                                    "dns" -> runDnsLookup(target)
                                    else -> runHttpCheck(target)
                                }
                            }
                            running = false
                        }
                    }
                }, enabled = !running, modifier = Modifier.fillMaxWidth()) {
                    Text(if (running) "در حال اجرا..." else when (selectedTool) {
                        "ping" -> "شروع Ping"; "trace" -> "شروع Traceroute"
                        "dns" -> "جست‌وجوی DNS"; else -> "بررسی وب‌سایت"
                    })
                }
                OutlinedButton(onClick = {
                    val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clip.setPrimaryClip(ClipData.newPlainText("گزارش شبکه", result))
                }, enabled = result.isNotBlank() && result != "در حال اجرا...", modifier = Modifier.fillMaxWidth()) { Text("کپی گزارش") }
            }
            "network" -> {
                Text("اطلاعات اتصال فعلی گوشی شامل IP، درگاه پیش‌فرض و DNS", style = MaterialTheme.typography.bodySmall)
                Button(onClick = {
                    result = try { getDeviceNetworkDetails(context) }
                    catch (e: Exception) { "دریافت اطلاعات شبکه ناموفق بود: ${e.message ?: "نامشخص"}" }
                }, modifier = Modifier.fillMaxWidth()) { Text("نمایش وضعیت شبکه") }
                OutlinedButton(onClick = {
                    result = try { getDnsAndInternetStatus() } catch (e: Exception) { "خطا: ${e.message}" }
                }, modifier = Modifier.fillMaxWidth()) { Text("آزمون دسترسی اینترنت و DNS") }
            }
            "tickets" -> {
                Text("ثبت آفلاین درخواست‌های پشتیبانی؛ اطلاعات روی همین گوشی نگهداری می‌شود.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(ticketTitle, { ticketTitle = it }, Modifier.fillMaxWidth(), label = { Text("عنوان درخواست") }, singleLine = true)
                OutlinedTextField(ticketDescription, { ticketDescription = it }, Modifier.fillMaxWidth(), label = { Text("شرح مشکل و اقدامات انجام‌شده") }, minLines = 3)
                Button(onClick = {
                    if (ticketTitle.isBlank() || ticketDescription.isBlank()) result = "عنوان و شرح درخواست را کامل کن."
                    else {
                        tickets = saveItTicket(context, ticketTitle.trim(), ticketDescription.trim())
                        ticketTitle = ""; ticketDescription = ""; result = "درخواست پشتیبانی در گوشی ذخیره شد."
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("ثبت درخواست") }
                Text("درخواست‌های ثبت‌شده: ${tickets.size}", style = MaterialTheme.typography.titleMedium)
                tickets.take(20).forEach { ticket ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(ticket.optString("title"), style = MaterialTheme.typography.titleSmall)
                            Text(ticket.optString("description"), style = MaterialTheme.typography.bodySmall)
                            Text(ticket.optString("date"), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
        if (result.isNotBlank()) Card(Modifier.fillMaxWidth()) {
            Text(result, Modifier.fillMaxWidth().padding(14.dp), style = MaterialTheme.typography.bodyMedium)
        }
        HorizontalDivider()
        Text("محاسبه‌گر Subnet", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(ipAddress, { ipAddress = it }, Modifier.fillMaxWidth(), label = { Text("IPv4") }, singleLine = true)
        OutlinedTextField(prefix, { prefix = it }, Modifier.fillMaxWidth(), label = { Text("Prefix / CIDR (مثلاً 24)") }, singleLine = true)
        OutlinedButton(onClick = { subnetResult = calculateSubnet(ipAddress.trim(), prefix.trim()) },
            modifier = Modifier.fillMaxWidth()) { Text("محاسبه Subnet") }
        if (subnetResult.isNotBlank()) Text(subnetResult, style = MaterialTheme.typography.bodyMedium)
        Text("آدرس‌ها را فقط در شبکه‌ها و سامانه‌هایی آزمایش کن که مجوز بررسی آن‌ها را داری. نتیجه به محدودیت فایروال و اپراتور شبکه وابسته است.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun runDnsLookup(host: String): String = try {
    val addresses = java.net.InetAddress.getAllByName(host).map { it.hostAddress ?: "" }.distinct()
    if (addresses.isEmpty()) "رکوردی پیدا نشد." else "نام میزبان: $host\nIPهای شناسایی‌شده:\n" + addresses.joinToString("\n")
} catch (e: Exception) { "خطای DNS: ${e.message ?: "نام دامنه resolve نشد."}" }

private fun runHttpCheck(input: String): String = try {
    val address = if (input.startsWith("http://") || input.startsWith("https://")) input else "https://$input"
    val connection = URL(address).openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "GET"; connection.connectTimeout = 8000; connection.readTimeout = 8000
        val started = System.currentTimeMillis()
        val code = connection.responseCode
        val elapsed = System.currentTimeMillis() - started
        "نشانی: $address\nکد پاسخ HTTP: $code\nزمان پاسخ: ${elapsed} ms\nنوع محتوا: ${connection.contentType ?: "نامشخص"}"
    } finally { connection.disconnect() }
} catch (e: Exception) { "بررسی وب‌سایت ناموفق بود: ${e.message ?: "خطای اتصال"}" }

private fun getDeviceNetworkDetails(context: Context): String {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
    val network = manager.activeNetwork ?: return "اتصال شبکه فعالی شناسایی نشد."
    val links = manager.getLinkProperties(network) ?: return "اطلاعات جزئیات شبکه در دسترس نیست."
    val addresses = links.linkAddresses.map { it.address.hostAddress ?: "" }.filter { it.isNotBlank() }
    val gateway = links.routes.firstOrNull { it.isDefaultRoute }?.gateway?.hostAddress ?: "نامشخص"
    val dns = links.dnsServers.mapNotNull { it.hostAddress }.joinToString("\n").ifBlank { "نامشخص" }
    return "Interface: ${links.interfaceName ?: "نامشخص"}\nIP / Prefix:\n${addresses.joinToString("\n").ifBlank { "نامشخص" }}\nGateway: $gateway\nDNS:\n$dns"
}

private fun getDnsAndInternetStatus(): String {
    val started = System.currentTimeMillis()
    val address = java.net.InetAddress.getByName("cloudflare.com").hostAddress
    val dnsMs = System.currentTimeMillis() - started
    val check = URL("https://www.google.com/generate_204").openConnection() as HttpURLConnection
    try {
        check.connectTimeout = 8000; check.readTimeout = 8000
        val code = check.responseCode
        return "DNS: cloudflare.com → $address\nزمان Resolve: ${dnsMs} ms\nHTTP connectivity: $code"
    } finally { check.disconnect() }
}

private fun loadItTickets(context: Context): List<JSONObject> = try {
    val raw = context.getSharedPreferences("hamed_ai_it", Context.MODE_PRIVATE).getString("tickets", "[]") ?: "[]"
    val arr = JSONArray(raw); (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
} catch (_: Exception) { emptyList() }

private fun saveItTicket(context: Context, title: String, description: String): List<JSONObject> {
    val tickets = loadItTickets(context).toMutableList()
    tickets.add(0, JSONObject().put("title", title).put("description", description)
        .put("date", java.text.SimpleDateFormat("yyyy/MM/dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())))
    val array = JSONArray(); tickets.take(100).forEach { array.put(it) }
    context.getSharedPreferences("hamed_ai_it", Context.MODE_PRIVATE).edit().putString("tickets", array.toString()).apply()
    return tickets.take(100)
}

private fun fetchPersianCalendarSummary(): Pair<String, String> {
    fun getJson(address: String): JSONObject {
        val c = URL(address).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 10000; c.readTimeout = 10000
            c.setRequestProperty("Accept", "application/json")
            c.setRequestProperty("User-Agent", "HamedAI/1.7 (Android)")
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw IllegalStateException("تقویم پاسخ HTTP $code داد.")
            return JSONObject(body)
        } finally { c.disconnect() }
    }
    val today = getJson("https://www.persian-calendar.com/api/today?tz=Asia%2FTehran")
    val sh = today.getJSONObject("sh")
    val year = sh.getInt("year"); val month = sh.getInt("month"); val day = sh.getInt("day")
    val date = "${sh.optString("weekday_fa")}، ${day} ${sh.optString("month_name_fa")} ${year}"
    val events = getJson("https://www.persian-calendar.com/api/events?year=$year&month_sh=$month&day_sh=$day")
        .optJSONArray("data") ?: JSONArray()
    val names = (0 until events.length()).mapNotNull { i ->
        val item = events.optJSONObject(i) ?: return@mapNotNull null
        item.optString("title_fa").takeIf { it.isNotBlank() }?.let {
            if (item.optBoolean("is_holiday", false)) "تعطیل رسمی: $it" else it
        }
    }
    return date to names.distinct().joinToString("\n").ifBlank { "برای امروز مناسبتی در فهرست تقویم ثبت نشده است." }
}

private fun runPing(host: String): String {
    return try {
        val process = ProcessBuilder("ping", "-c", "4", "-W", "2", host).redirectErrorStream(true).start()
        if (!process.waitFor(12, java.util.concurrent.TimeUnit.SECONDS)) {
            process.destroyForcibly(); return "مهلت اجرای آزمون تمام شد."
        }
        process.inputStream.bufferedReader().use { it.readText() }.trim()
            .ifBlank { "خروجی دریافت نشد؛ ممکن است فرمان ping در این نسخه اندروید در دسترس نباشد." }
    } catch (e: Exception) { "اجرای Ping ناموفق بود: ${e.message ?: "فرمان در دسترس نیست"}" }
}

private fun runTraceRoute(host: String): String {
    return try {
        val lines = mutableListOf<String>()
        var reached = false
        for (ttl in 1..20) {
            val process = try {
                ProcessBuilder("ping", "-c", "1", "-W", "1", "-t", ttl.toString(), host)
                    .redirectErrorStream(true).start()
            } catch (e: Exception) {
                return "Traceroute در این نسخه اندروید قابل اجرا نیست: ${e.message ?: "فرمان ping در دسترس نیست"}"
            }
            val finished = process.waitFor(2500, java.util.concurrent.TimeUnit.MILLISECONDS)
            if (!finished) process.destroyForcibly()
            val output = if (finished) process.inputStream.bufferedReader().use { it.readText() } else ""
            val hop = Regex("(?:From\\s+|from\\s+)([0-9]{1,3}(?:\\.[0-9]{1,3}){3})").find(output)?.groupValues?.getOrNull(1)
            val time = Regex("time[=<]([0-9.]+)\\s*ms", RegexOption.IGNORE_CASE).find(output)?.groupValues?.getOrNull(1)
            when {
                hop != null -> lines.add(String.format(java.util.Locale.US, "%2d  %s  %s", ttl, hop, time?.let { "$it ms" } ?: ""))
                output.contains("bytes from", true) || output.contains("64 bytes", true) -> {
                    val address = Regex("from\\s+([^\\s:]+)").find(output)?.groupValues?.getOrNull(1) ?: host
                    lines.add(String.format(java.util.Locale.US, "%2d  %s  %s", ttl, address, time?.let { "$it ms" } ?: ""))
                    reached = true
                }
                else -> lines.add(String.format(java.util.Locale.US, "%2d  *", ttl))
            }
            if (reached) break
        }
        if (lines.isEmpty()) "مسیر قابل شناسایی نبود." else lines.joinToString("\n") +
            if (reached) "\nمقصد پاسخ داد." else "\nمقصد در ۲۰ گام پاسخ نداد؛ ممکن است مسیر یا پاسخ ICMP مسدود باشد."
    } catch (e: Exception) { "خطا در اجرای Traceroute: ${e.message ?: "نامشخص"}" }
}

private fun calculateSubnet(ip: String, prefixText: String): String {
    return try {
        val parts = ip.split(".")
        val prefix = prefixText.toInt()
        if (parts.size != 4 || prefix !in 0..32) return "IP یا Prefix معتبر نیست."
        val octets = parts.map { it.toInt().also { n -> if (n !in 0..255) throw IllegalArgumentException() } }
        val value = octets.fold(0L) { acc, n -> (acc shl 8) or n.toLong() }
        val mask = if (prefix == 0) 0L else (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
        val network = value and mask
        val broadcast = network or (mask xor 0xFFFFFFFFL)
        fun fmt(v: Long) = listOf(24, 16, 8, 0).joinToString(".") { ((v shr it) and 255).toString() }
        val hosts = when (prefix) { 32 -> "۱ آدرس"; 31 -> "۲ آدرس نقطه‌به‌نقطه"; else -> "${(1L shl (32 - prefix)) - 2} آدرس قابل استفاده" }
        "Network: ${fmt(network)}\nSubnet Mask: ${fmt(mask)}\nBroadcast: ${fmt(broadcast)}\nPrefix: /$prefix\n$hosts"
    } catch (_: Exception) { "IP یا Prefix معتبر نیست." }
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
                }            )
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
        Text("دستیار تلگرام", style = MaterialTheme.typography.headlineMedium, color = Color(0xFF07366F))
        Text("مدیریت و هوشمندسازی گفتگوهای تلگرام", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF65809C))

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
                            item.date,                            style = MaterialTheme.typography.labelSmall,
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
