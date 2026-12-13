package com.hamedai.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private data class DrugSearchResult(
    val name: String,
    val rxcui: String,
    val genericName: String = "",
    val brandNames: String = "",
    val purpose: String = "",
    val warnings: String = "",
    val adverseReactions: String = "",
    val contraindications: String = "",
    val source: String = "RxNorm / openFDA"
)

@Composable
internal fun DrugFinderPage() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<DrugSearchResult>>(emptyList()) }
    var photoResult by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("نام دارو را جست‌وجو کن یا از بسته‌بندی آن عکس بگیر.") }
    var busy by remember { mutableStateOf(false) }
    var selectedImageName by remember { mutableStateOf("") }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                busy = true
                photoResult = ""
                status = "در حال بررسی تصویر دارو..."
                try {
                    val bytes = withContext(Dispatchers.IO) { readDrugImage(context, uri) }
                    val worker = context.getSharedPreferences("hamed_ai_cloudflare", Context.MODE_PRIVATE)
                        .getString("worker_url", "")?.trim()?.trimEnd('/').orEmpty()
                    if (!worker.startsWith("https://")) {
                        throw IllegalStateException("ابتدا نشانی Cloudflare را در تنظیمات هوش مصنوعی ذخیره کن.")
                    }
                    val answer = withContext(Dispatchers.IO) { identifyDrugImage(worker, bytes) }
                    photoResult = answer
                    selectedImageName = "تصویر انتخاب‌شده"
                    status = "بررسی تصویر انجام شد؛ نام و مشخصات باید با نوشته روی بسته تطبیق داده شود."
                } catch (e: Exception) {
                    status = e.message ?: "بررسی تصویر انجام نشد."
                }
                busy = false
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("💊", fontSize = 30.sp)
            Spacer(Modifier.width(10.dp))
            Column {
                Text("دارویاب هوشمند", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                Text("جست‌وجوی اطلاعات دارو و بررسی تصویر بسته‌بندی", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("جست‌وجوی نام دارو", style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("نام فارسی یا انگلیسی دارو") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
                Button(
                    onClick = {
                        scope.launch {
                            busy = true
                            results = emptyList()
                            photoResult = ""
                            status = "در حال جست‌وجو در منابع دارویی..."
                            try {
                                val worker = context.getSharedPreferences("hamed_ai_cloudflare", Context.MODE_PRIVATE)
                                .getString("worker_url", "")?.trim()?.trimEnd('/').orEmpty()
                                if (!worker.startsWith("https://")) throw IllegalStateException("برای نمایش فارسی، نشانی Cloudflare را در تنظیمات هوش مصنوعی ذخیره کن.")
                                results = withContext(Dispatchers.IO) { searchDrugSources(query.trim(), worker) }
                                status = if (results.isEmpty()) "نتیجه‌ای در منابع متصل پیدا نشد. املای نام یا نام انگلیسی را امتحان کن."
                                    else "${results.size} نتیجه از RxNorm و اطلاعات تکمیلی openFDA دریافت شد."
                            } catch (e: Exception) {
                                status = e.message ?: "جست‌وجوی دارو ناموفق بود."
                            }
                            busy = false
                        }
                    },
                    enabled = !busy && query.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("🔎 جست‌وجوی دارو") }
            }
        }

        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("شناسایی دارو از روی عکس", style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary)
                Text("از جعبه، بلیستر، شیشه یا برچسب دارو عکس انتخاب کن. تصویر با مدل بینایی هوش مصنوعی بررسی می‌شود.",
                    style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(
                    onClick = { imagePicker.launch("image/*") },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("📷 انتخاب عکس دارو") }
                if (selectedImageName.isNotBlank()) Text(selectedImageName, style = MaterialTheme.typography.labelSmall)
                if (photoResult.isNotBlank()) {
                    HorizontalDivider()
                    Text("نتیجه بررسی تصویر", style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary)
                    Text(photoResult, style = MaterialTheme.typography.bodyMedium)
                    Text("این خروجی فقط برای خواندن نوشته‌های قابل مشاهده است؛ شناسایی قطعی قرص از روی شکل و رنگ امکان‌پذیر نیست.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        }

        if (busy) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text("در حال پردازش...")
            }
        }
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)

        results.forEach { item ->
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(item.name, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    if (item.genericName.isNotBlank()) DrugInfoRow("نام ژنریک", item.genericName)
                    if (item.brandNames.isNotBlank()) DrugInfoRow("نام تجاری", item.brandNames)
                    if (item.purpose.isNotBlank()) DrugInfoRow("موارد مصرف درج‌شده", item.purpose)
                    if (item.adverseReactions.isNotBlank()) DrugInfoRow("عوارض گزارش‌شده", item.adverseReactions)
                    if (item.contraindications.isNotBlank()) DrugInfoRow("موارد منع مصرف", item.contraindications)
                    if (item.warnings.isNotBlank()) DrugInfoRow("هشدارها", item.warnings)
                    Text("شناسه RxCUI: ${item.rxcui} · منبع: ${item.source}",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("توجه پزشکی", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text("اطلاعات این بخش آموزشی است و جایگزین نظر پزشک یا داروساز نیست. دوز مصرف را خودسرانه تغییر نده. اطلاعات موجودی و عرضه داروخانه‌ها در این نسخه ارائه نمی‌شود.",
                    style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(4.dp))
                Text("این محصول از داده‌های عمومی کتابخانه ملی پزشکی ایالات متحده (NLM)، مؤسسه ملی سلامت (NIH) استفاده می‌کند. NLM مسئول این محصول نیست و آن را تأیید یا توصیه نمی‌کند.", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun DrugInfoRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun readDrugImage(context: Context, uri: Uri): ByteArray {
    val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        ?: throw IllegalStateException("خواندن تصویر انتخاب‌شده ممکن نشد؛ یک عکس JPG یا PNG انتخاب کن.")
    val maxSide = 1600
    val scale = minOf(1f, maxSide.toFloat() / maxOf(bitmap.width, bitmap.height))
    val resized = if (scale < 1f) Bitmap.createScaledBitmap(
        bitmap, (bitmap.width * scale).toInt().coerceAtLeast(1),
        (bitmap.height * scale).toInt().coerceAtLeast(1), true
    ) else bitmap
    val output = java.io.ByteArrayOutputStream()
    resized.compress(Bitmap.CompressFormat.JPEG, 84, output)
    if (resized !== bitmap) resized.recycle()
    bitmap.recycle()
    val bytes = output.toByteArray()
    if (bytes.size > 5 * 1024 * 1024) throw IllegalStateException("حجم تصویر پس از فشرده‌سازی هنوز زیاد است.")
    return bytes
}

private fun identifyDrugImage(worker: String, imageBytes: ByteArray): String {
    val image = "data:image/jpeg;base64," + Base64.encodeToString(imageBytes, Base64.NO_WRAP)
    val payload = JSONObject()
        .put("image", image)
        .put("question", "این تصویر بسته‌بندی یا برچسب دارو است. فقط نوشته‌های واقعاً خوانا را استخراج کن: نام دارو، نام ژنریک، قدرت/دوز درج‌شده، شکل دارویی، شرکت سازنده و تاریخ انقضا اگر واضح است. اگر مطمئن نیستی صریحاً بنویس نامشخص. از روی رنگ یا شکل قرص نام دارو را حدس نزن. پاسخ را فارسی و ساختاریافته بده.")
    val connection = URL("$worker/drug/identify").openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "POST"
        connection.connectTimeout = 20000
        connection.readTimeout = 120000
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        val json = JSONObject(text)
        if (code !in 200..299) throw IllegalStateException(json.optString("error", "خطای سرویس تصویر (HTTP $code)"))
        return json.optString("response", "").ifBlank { throw IllegalStateException("مدل تصویر پاسخ قابل‌خواندن برنگرداند.") }
    } finally { connection.disconnect() }
}

private fun searchDrugSources(query: String, worker: String): List<DrugSearchResult> {
    val encoded = URLEncoder.encode(query, "UTF-8")
    val rxJson = getDrugJson("https://rxnav.nlm.nih.gov/REST/drugs.json?name=$encoded")
    val groups = rxJson.optJSONObject("drugGroup")?.optJSONArray("conceptGroup") ?: return emptyList()
    val seen = linkedSetOf<String>()
    val matches = mutableListOf<Pair<String, String>>()
    for (i in 0 until groups.length()) {
        val props = groups.optJSONObject(i)?.optJSONArray("conceptProperties") ?: continue
        for (j in 0 until props.length()) {
            val p = props.optJSONObject(j) ?: continue
            val name = p.optString("name").trim()
            val id = p.optString("rxcui").trim()
            if (name.isNotBlank() && id.isNotBlank() && seen.add(id)) matches.add(name to id)
            if (matches.size >= 6) break
        }
        if (matches.size >= 6) break
    }
    val rawResults = matches.map { (name, id) ->
        val fda = runCatching { getOpenFdaLabel(name) }.getOrNull()
        DrugSearchResult(
            name = name,
            rxcui = id,
            genericName = fda?.optJSONArray("generic_name")?.optString(0).orEmpty(),
            brandNames = fda?.optJSONArray("brand_name")?.let { arr -> (0 until minOf(arr.length(), 4)).joinToString("، ") { arr.optString(it) } }.orEmpty(),
            purpose = fda?.optJSONArray("indications_and_usage")?.optString(0).orEmpty(),
            warnings = fda?.optJSONArray("warnings")?.optString(0).orEmpty(),
            adverseReactions = fda?.optJSONArray("adverse_reactions")?.optString(0).orEmpty(),
            contraindications = fda?.optJSONArray("contraindications")?.optString(0).orEmpty()
        )
    }
    if (rawResults.isEmpty()) return rawResults
    if (!worker.startsWith("https://")) throw IllegalStateException("برای ترجمه فارسی اطلاعات دارو، اتصال Cloudflare لازم است.")
    return translateDrugResults(worker, rawResults)
}

private fun translateDrugResults(worker: String, items: List<DrugSearchResult>): List<DrugSearchResult> {
    val fields = mutableListOf<String>()
    items.forEach { item ->
        fields.addAll(listOf(item.name, item.genericName, item.brandNames, item.purpose, item.warnings, item.adverseReactions, item.contraindications))
    }
    val translated = translateDrugTexts(worker, fields)
    var index = 0
    return items.map { item ->
        val values = (0 until 7).map { translated.getOrElse(index++) { "" } }
        item.copy(
            name = values[0].ifBlank { item.name },
            genericName = values[1],
            brandNames = values[2],
            purpose = values[3],
            warnings = values[4],
            adverseReactions = values[5],
            contraindications = values[6],
            source = "RxNorm / FDA (ترجمه فارسی)"
        )
    }
}

private fun translateDrugTexts(worker: String, texts: List<String>): List<String> {
    val payload = JSONObject().put("texts", org.json.JSONArray(texts))
    val connection = URL("$worker/drug/translate").openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "POST"
        connection.connectTimeout = 20000
        connection.readTimeout = 120000
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        if (code !in 200..299) throw IllegalStateException(JSONObject(body).optString("error", "ترجمه اطلاعات دارو انجام نشد."))
        val array = JSONObject(body).optJSONArray("translations") ?: return texts
        return texts.indices.map { i -> array.optString(i, texts[i]) }
    } finally { connection.disconnect() }
}

private fun getOpenFdaLabel(name: String): JSONObject? {
    val safe = name.replace("\\", " ").replace("\"", " ").take(90)
    val encoded = URLEncoder.encode("openfda.generic_name:\"$safe\" OR openfda.brand_name:\"$safe\"", "UTF-8")
    val json = getDrugJson("https://api.fda.gov/drug/label.json?search=$encoded&limit=1")
    return json.optJSONArray("results")?.optJSONObject(0)
}

private fun getDrugJson(address: String): JSONObject {
    val connection = URL(address).openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "GET"
        connection.connectTimeout = 12000
        connection.readTimeout = 20000
        connection.setRequestProperty("Accept", "application/json")
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        if (code !in 200..299) throw IllegalStateException("منبع دارویی پاسخ نداد (HTTP $code).")
        return JSONObject(body)
    } finally { connection.disconnect() }
}
