package com.hamedai.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private data class AiChatMessage(val role: String, val content: String)

@Composable
internal fun AiChatPage(onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("hamed_ai_cloudflare", android.content.Context.MODE_PRIVATE) }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember {
        mutableStateOf(
            if ((prefs.getString("worker_url", "") ?: "").isBlank())
                "برای شروع، ابتدا اتصال را از بخش مدیریت تنظیم کن."
            else "آماده گفت‌وگو با مدل GLM-4.7-Flash"
        )
    }
    val messages = remember { mutableStateListOf<AiChatMessage>() }
    val scope = rememberCoroutineScope()
    val workerUrl = prefs.getString("worker_url", "") ?: ""

    Column(
        Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("دستیار هوشمند حامد", fontSize = 25.sp, color = MaterialTheme.colorScheme.primary)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("✦", color = MaterialTheme.colorScheme.primary, fontSize = 22.sp)
                Column(Modifier.weight(1f)) {
                    Text("GLM-4.7-Flash", style = MaterialTheme.typography.titleSmall)
                    Text(if (workerUrl.isBlank()) "اتصال تنظیم نشده" else "اتصال Cloudflare پیکربندی شده",
                        style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = onOpenSettings) { Text("مدیریت اتصال") }
            }
        }
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        HorizontalDivider()
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Text(
                        "سلام! می‌توانی سؤال بپرسی، متن خبر بدهی تا ویرایش یا بازنویسی کنم، تیتر و لید بسازم یا برای ابریشم پرس کپشن آماده کنم.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            items(messages) { message ->
                val isUser = message.role == "user"
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.Start else Arrangement.End
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(0.92f),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isUser) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(if (isUser) "شما" else "حامد AI", style = MaterialTheme.typography.labelMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(message.content, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            if (busy) item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("در حال دریافت پاسخ...")
                }
            }
        }
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("پیام خود را بنویس...") },
            minLines = 2,
            maxLines = 5
        )
        Button(
            onClick = {
                val prompt = input.trim()
                val endpoint = prefs.getString("worker_url", "")?.trim()?.trimEnd('/').orEmpty()
                if (endpoint.isBlank() || !endpoint.startsWith("https://")) {
                    status = "ابتدا نشانی Cloudflare Worker را در بخش مدیریت ذخیره کن."
                } else if (prompt.isNotBlank() && !busy) {
                    messages.add(AiChatMessage("user", prompt))
                    val history = messages.toList()
                    input = ""
                    busy = true
                    status = "در حال ارتباط با مدل..."
                    scope.launch {
                        try {
                            val answer = withContext(Dispatchers.IO) {
                                requestCloudflareAi(endpoint, history)
                            }
                            messages.add(AiChatMessage("assistant", answer))
                            status = "پاسخ دریافت شد."
                        } catch (e: Exception) {
                            status = "خطا در ارتباط: " + (e.message ?: "خطای نامشخص")
                        } finally {
                            busy = false
                        }
                    }
                }
            },
            enabled = !busy && input.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (busy) "در حال ارسال..." else "ارسال پیام") }
        TextButton(
            onClick = { messages.clear(); status = "گفت‌وگوی تازه آغاز شد." },
            modifier = Modifier.align(Alignment.End)
        ) { Text("گفت‌وگوی جدید") }
    }
}

internal fun requestCloudflarePrompt(context: android.content.Context, prompt: String): String {
    val endpoint = context.getSharedPreferences("hamed_ai_cloudflare", android.content.Context.MODE_PRIVATE)
        .getString("worker_url", "")?.trim()?.trimEnd('/').orEmpty()
    if (!endpoint.startsWith("https://")) throw IllegalStateException("ابتدا اتصال Cloudflare را در تنظیمات هوش مصنوعی ذخیره کن.")
    return requestCloudflareAi(endpoint, listOf(AiChatMessage("user", prompt)))
}

private fun requestCloudflareAi(baseUrl: String, history: List<AiChatMessage>): String {
    val connection = URL("$baseUrl/chat").openConnection() as HttpURLConnection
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
        if (code !in 200..299) {
            throw IllegalStateException(json.optString("error", "خطای سرور (HTTP $code)"))
        }
        val answer = json.optString("response", "").trim()
        if (answer.isBlank()) throw IllegalStateException("مدل پاسخ خالی برگرداند.")
        return answer
    } finally {
        connection.disconnect()
    }
}
