package com.hamedai.app

import android.content.ContentValues
import android.content.Context
import android.graphics.*
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun InstagramStudioPage() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    var headline by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("اجتماعی") }
    var status by remember { mutableStateOf("یک عکس انتخاب کن و تیتر و دسته‌بندی را وارد کن.") }
    var saving by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        photoUri = uri
        preview = uri?.let { runCatching { context.contentResolver.openInputStream(it)?.use(BitmapFactory::decodeStream) }.getOrNull() }
        status = if (preview != null) "عکس دریافت شد. متن را تکمیل و پیش‌نمایش را بساز." else "خواندن تصویر ناموفق بود."
    }
    val categories = listOf("لاهیجان", "لنگرود", "رشت", "انزلی", "آستانه", "سیاهکل", "اجتماعی", "سیاسی", "فرهنگی", "ورزشی", "حوادث", "اقتصادی", "گردشگری")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("استودیوی اینستاگرام ابریشم پرس", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text("ساخت پست عمودی ۱۰۸۰×۱۳۵۰ برای ذخیره در گوشی و بارگذاری دستی در اینستاگرام.")
        Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Text("انتخاب عکس از گوشی") }
        preview?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxWidth().heightIn(max = 240.dp)) }
        OutlinedTextField(category, { category = it }, Modifier.fillMaxWidth(), label = { Text("دسته‌بندی روی تصویر") }, singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            categories.chunked(3).forEach { group ->
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    group.forEach { item -> FilterChip(selected = category == item, onClick = { category = item }, label = { Text(item) }) }
                }
            }
        }
        OutlinedTextField(headline, { headline = it }, Modifier.fillMaxWidth(), label = { Text("تیتر خبر") }, minLines = 2)
        OutlinedTextField(subtitle, { subtitle = it }, Modifier.fillMaxWidth(), label = { Text("زیرتیتر (اختیاری)") }, minLines = 2)
        Button(onClick = {
            val source = preview
            if (source == null) status = "ابتدا یک عکس انتخاب کن."
            else if (headline.isBlank()) status = "تیتر را وارد کن."
            else {
                preview = renderAbrishamPost(source, category, headline, subtitle)
                status = "پیش‌نمایش قالب آماده شد. برای ذخیره خروجی را بررسی کن."
            }
        }, enabled = preview != null, modifier = Modifier.fillMaxWidth()) { Text("ساخت پیش‌نمایش قالب") }
        preview?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxWidth()) }
        Button(onClick = {
            val bitmap = preview
            if (bitmap == null) status = "ابتدا پیش‌نمایش را بساز."
            else scope.launch {
                saving = true
                status = try { withContext(Dispatchers.IO) { saveInstagramBitmap(context, bitmap) }; "تصویر در گالری ذخیره شد." }
                    catch (e: Exception) { "ذخیره تصویر ناموفق بود: ${e.message ?: "خطای نامشخص"}" }
                saving = false
            }
        }, enabled = preview != null && !saving, modifier = Modifier.fillMaxWidth()) { Text(if (saving) "در حال ذخیره..." else "ذخیره عکس در گوشی") }
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("در این نسخه، تولید تیتر با هوش مصنوعی و دریافت خودکار دسته‌بندی‌های وردپرس در مرحله بعد به این صفحه متصل می‌شود. فعلاً متن قابل ویرایش است.", style = MaterialTheme.typography.bodySmall)
    }
}

private fun renderAbrishamPost(source: Bitmap, category: String, headline: String, subtitle: String): Bitmap {
    val width = 1080
    val height = 1350
    val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)
    canvas.drawColor(Color.WHITE)
    val photoHeight = 900
    val scale = maxOf(width.toFloat() / source.width, photoHeight.toFloat() / source.height)
    val sw = source.width * scale
    val sh = source.height * scale
    val srcRect = RectF((width-sw)/2f, (photoHeight-sh)/2f, (width+sw)/2f, (photoHeight+sh)/2f)
    canvas.drawBitmap(source, null, srcRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    val blue = Color.rgb(5, 48, 91)
    val yellow = Color.rgb(245, 190, 45)
    val top = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = blue }
    canvas.drawRect(0f, 0f, width.toFloat(), 112f, top)
    val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 48f; typeface = Typeface.create("sans-serif", Typeface.BOLD); textAlign = Paint.Align.RIGHT }
    canvas.drawText("ابریشم پرس", 1030f, 72f, white)
    val catPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = yellow }
    canvas.drawRoundRect(40f, 25f, 330f, 88f, 18f, 18f, catPaint)
    val catText = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = blue; textSize = 38f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
    canvas.drawText(category.take(14), 185f, 69f, catText)
    canvas.drawRect(0f, photoHeight.toFloat(), width.toFloat(), height.toFloat(), top)
    canvas.drawRect(0f, photoHeight.toFloat(), 18f, height.toFloat(), catPaint)
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 58f; typeface = Typeface.create("sans-serif", Typeface.BOLD); textAlign = Paint.Align.RIGHT }
    drawWrapped(canvas, headline, titlePaint, 1020f, 1010f, 950f, 68f, 3)
    if (subtitle.isNotBlank()) {
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(220, 234, 247); textSize = 38f; typeface = Typeface.create("sans-serif", Typeface.NORMAL); textAlign = Paint.Align.RIGHT }
        drawWrapped(canvas, subtitle, subPaint, 1020f, 1195f, 950f, 48f, 2)
    }
    return output
}

private fun drawWrapped(canvas: Canvas, text: String, paint: Paint, right: Float, startY: Float, maxWidth: Float, lineHeight: Float, maxLines: Int) {
    val words = text.split(Regex("\\s+"))
    val lines = mutableListOf<String>()
    var line = ""
    for (word in words) {
        val candidate = if (line.isEmpty()) word else "$line $word"
        if (paint.measureText(candidate) > maxWidth && line.isNotEmpty()) { lines.add(line); line = word } else line = candidate
    }
    if (line.isNotEmpty()) lines.add(line)
    lines.take(maxLines).forEachIndexed { index, value -> canvas.drawText(value, right, startY + index * lineHeight, paint) }
}

private fun saveInstagramBitmap(context: Context, bitmap: Bitmap) {
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "AbrishamPress_${System.currentTimeMillis()}.jpg")
        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        if (Build.VERSION.SDK_INT >= 29) put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/AbrishamPress")
    }
    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        ?: throw IllegalStateException("ساخت فایل در گالری ممکن نشد.")
    context.contentResolver.openOutputStream(uri)?.use { stream ->
        if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 94, stream)) throw IllegalStateException("فشرده‌سازی تصویر ناموفق بود.")
    } ?: throw IllegalStateException("فایل خروجی باز نشد.")
}
