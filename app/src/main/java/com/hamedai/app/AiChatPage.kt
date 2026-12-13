package com.hamedai.app

import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

private data class AiChatMessage(val role: String, val content: String)

@Composable
internal fun AiChatPage(onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("hamed_ai_cloudflare", Context.MODE_PRIVATE) }
    val historyPrefs = remember { context.getSharedPreferences("hamed_ai_chat_history", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember {
        mutableStateOf(if ((prefs.getString("worker_url", "") ?: "").isBlank())
            "برای شروع، اتصال هوش مصنوعی را از بخش مدیریت تنظیم کن."
        else "آماده گفت‌وگو هستم؛ می‌توانی تایپ کنی یا از میکروفون استفاده کنی.") }
    var voiceEnabled by remember { mutableStateOf(true) }
    var ttsReady by remember { mutableStateOf(false) }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    val messages = remember {
        mutableStateListOf<AiChatMessage>().apply {
            val raw = historyPrefs.getString("messages", "[]") ?: "[]"
            runCatching {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    add(AiChatMessage(item.optString("role"), item.optString("content")))
                }
            }
        }
    }

    DisposableEffect(context) {
        val engine = TextToSpeech(context) { result ->
            ttsReady = result == TextToSpeech.SUCCESS
            if (result == TextToSpeech.SUCCESS) {
                val lang = tts?.setLanguage(Locale("fa", "IR"))
                if (lang == TextToSpeech.LANG_MISSING_DATA || lang == TextToSpeech.LANG_NOT_SUPPORTED) {
                    status = "موتور گفتار فارسی روی گوشی در دسترس نیست؛ می‌توانی پاسخ‌ها را متنی بخوانی."
                }
            }
        }
        tts = engine
        onDispose {
            engine.stop()
            engine.shutdown()
            tts = null
        }
    }

    LaunchedEffect(messages.size) {
        val arr = JSONArray()
        messages.takeLast(80).forEach { arr.put(JSONObject().put("role", it.role).put("content", it.content)) }
        historyPrefs.edit().putString("messages", arr.toString()).apply()
    }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) input = listOf(input.trim(), spoken).filter { it.isNotBlank() }.joinToString(" ")
            status = if (spoken.isBlank()) "گفتار تشخیص داده نشد؛ دوباره امتحان کن." else "گفتار به متن تبدیل شد؛ برای ارسال دکمه ارسال را بزن."
        }
    }

    fun speak(text: String) {
        val engine = tts
        if (!ttsReady || engine == null) {
            status = "موتور تبدیل متن به گفتار هنوز آماده نیست یا زبان فارسی را پشتیبانی نمی‌کند."
            return
        }
        engine.stop()
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "hamed-ai-${System.currentTimeMillis()}")
    }

    fun sendMessage(text: String) {
        val prompt = text.trim()
        val endpoint = prefs.getString("worker_url", "")?.trim()?.trimEnd('/').orEmpty()
        if (endpoint.isBlank() || !endpoint.startsWith("https://")) {
            status = "ابتدا نشانی Cloudflare Worker را در بخش مدیریت ذخیره کن."
        } else if (prompt.isNotBlank() && !busy) {
            messages.add(AiChatMessage("user", prompt))
            val history = messages.toList()
            input = ""
            busy = true
            status = "در حال فکر کردن..."
            scope.launch {
                try {
                    val answer = withContext(Dispatchers.IO) { requestCloudflareAi(endpoint, history) }
                    messages.add(AiChatMessage("assistant", answer))
                    status = "پاسخ آماده است."
                    if (voiceEnabled) speak(answer)
                } catch (e: Exception) {
                    status = "خطا در ارتباط: " + (e.message ?: "خطای نامشخص")
                } finally {
                    busy = false
                }
            }
        }
    }

    val quickTools = listOf(
        "💬 گفت‌وگوی عمومی" to "به‌عنوان دستیار هوشمند عمومی، دقیق و روشن به درخواست من پاسخ بده: ",
        "📰 خبرنگاری" to "در نقش دستیار خبرنگاری حرفه‌ای، با حفظ کامل واقعیت‌ها و بدون ساختن نام، تاریخ، عدد، نقل‌قول یا جزئیات، متن را بررسی و در صورت نیاز به خبر با تیتر و لید تبدیل کن: ",
        "✍️ نویسندگی" to "در نقش نویسنده فارسی‌زبان، متنی روان، منسجم و متناسب با مخاطب بنویس؛ اطلاعات تأییدنشده اضافه نکن: ",
        "🖋️ ویراستاری" to "در نقش ویراستار حرفه‌ای فارسی، متن را از نظر نگارش، دستور زبان، انسجام و لحن اصلاح کن و معنای اصلی را تغییر نده: ",
        "💻 دستیار IT" to "در نقش کارشناس فناوری اطلاعات، مسئله را مرحله‌به‌مرحله و با راهکارهای عملی و قابل اجرا توضیح بده: ",
        "🌐 ترجمه" to "متن را دقیق و طبیعی ترجمه کن و اصطلاحات تخصصی را حفظ کن. اگر زبان مبدأ یا مقصد مشخص نیست، ابتدا درباره زبان مقصد سؤال کن: ",
        "🧾 خلاصه‌سازی" to "محتوای زیر را با حفظ نکات کلیدی و بدون افزودن اطلاعات خارج از متن خلاصه کن: ",
        "📊 تحلیل و بررسی" to "در نقش تحلیل‌گر، موضوع را با تفکیک واقعیت، برداشت و پیشنهاد بررسی کن و از نتیجه‌گیری بدون شواهد خودداری کن: "
    )

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("دستیار هوشمند حامد", fontSize = 24.sp, color = MaterialTheme.colorScheme.primary)
                Text("گفت‌وگوی متنی و صوتی", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = onOpenSettings) { Text("تنظیمات اتصال") }
        }
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Row(Modifier.fillMaxWidth().padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("✦", fontSize = 25.sp, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text("حامد AI · GLM-4.7-Flash", style = MaterialTheme.typography.titleSmall)
                    Text(if (prefs.getString("worker_url", "").isNullOrBlank()) "اتصال تنظیم نشده" else "اتصال ابری فعال",
                        style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = { voiceEnabled = !voiceEnabled }) {
                    Text(if (voiceEnabled) "🔊 پاسخ صوتی روشن" else "🔇 پاسخ صوتی خاموش")
                }
            }
        }
        Column(Modifier.fillMaxWidth()) {
            Text("ابزارهای سریع", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                quickTools.forEach { (label, prompt) ->
                    AssistChip(onClick = { input = prompt + input }, label = { Text(label, maxLines = 1) })
                }
            }
        }
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        HorizontalDivider()
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (messages.isEmpty()) item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("سلام! من حامد AI هستم.", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        Text("سؤال بپرس، متن یا مسئله فنی بفرست، ترجمه و خلاصه بخواه یا با میکروفون صحبت کن.",
                            textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            itemsIndexed(messages) { _, message ->
                val user = message.role == "user"
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (user) Arrangement.Start else Arrangement.End) {
                    Card(Modifier.fillMaxWidth(.94f), shape = RoundedCornerShape(17.dp),
                        colors = CardDefaults.cardColors(containerColor =
                            if (user) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(if (user) "شما" else "حامد AI", style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                                if (!user) {
                                    TextButton(onClick = { speak(message.content) }, contentPadding = PaddingValues(horizontal = 6.dp)) { Text("🔊 پخش") }
                                    TextButton(onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Hamed AI", message.content))
                                        status = "پاسخ کپی شد."
                                    }, contentPadding = PaddingValues(horizontal = 6.dp)) { Text("کپی") }
                                    TextButton(onClick = {
                                        val share = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, message.content) }
                                        context.startActivity(Intent.createChooser(share, "اشتراک‌گذاری پاسخ"))
                                    }, contentPadding = PaddingValues(horizontal = 6.dp)) { Text("اشتراک") }
                                }
                            }
                            Text(message.content, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            if (busy) item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(21.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("در حال دریافت پاسخ...")
                }
            }
        }
        OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.fillMaxWidth(),
            label = { Text("پیام خود را بنویس یا با میکروفون صحبت کن...") },
            minLines = 2, maxLines = 5, shape = RoundedCornerShape(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalButton(onClick = {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "fa-IR")
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "صحبت کنید")
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                runCatching { speechLauncher.launch(intent) }
                    .onFailure { status = "سرویس تشخیص گفتار روی این گوشی در دسترس نیست." }
            }, modifier = Modifier.weight(1f)) { Text("🎙️ گفتار به متن") }
            Button(onClick = { sendMessage(input) }, enabled = !busy && input.isNotBlank(),
                modifier = Modifier.weight(1f)) { Text(if (busy) "در حال ارسال..." else "ارسال پیام") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = {
                tts?.stop()
                messages.clear()
                historyPrefs.edit().remove("messages").apply()
                status = "گفت‌وگوی تازه آغاز شد."
            }) { Text("＋ گفت‌وگوی جدید") }
            TextButton(onClick = {
                tts?.stop()
                status = "پخش صوت متوقف شد."
            }) { Text("■ توقف صدا") }
        }
    }
}

internal fun requestCloudflarePrompt(context: Context, prompt: String): String {
    val endpoint = context.getSharedPreferences("hamed_ai_cloudflare", Context.MODE_PRIVATE)
        .getString("worker_url", "")?.trim()?.trimEnd('/').orEmpty()
    if (!endpoint.startsWith("https://")) throw IllegalStateException("ابتدا اتصال Cloudflare را در تنظیمات هوش مصنوعی ذخیره کن.")
    return requestCloudflareAi(endpoint, listOf(AiChatMessage("user", prompt)))
}

private fun requestCloudflareAi(baseUrl: String, history: List<AiChatMessage>): String {
    val connection = java.net.URL("$baseUrl/chat").openConnection() as java.net.HttpURLConnection
    try {
        connection.requestMethod = "POST"
        connection.connectTimeout = 20000
        connection.readTimeout = 90000
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        connection.setRequestProperty("Accept", "application/json")
        val messages = JSONArray()
        history.takeLast(16).forEach { item ->
            messages.put(JSONObject().put("role", item.role).put("content", item.content))
        }
        val payload = JSONObject().put("messages", messages)
        connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        val json = try { JSONObject(responseText) } catch (_: Exception) {
            throw IllegalStateException("پاسخ سرور قابل خواندن نیست (HTTP $code).")
        }
        if (code !in 200..299) throw IllegalStateException(json.optString("error", "خطای سرور (HTTP $code)"))
        val answer = json.optString("response", "").trim()
        if (answer.isBlank()) throw IllegalStateException("مدل پاسخ خالی برگرداند.")
        return answer
    } finally { connection.disconnect() }
}
