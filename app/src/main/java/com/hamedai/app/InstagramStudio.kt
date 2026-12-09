package com.hamedai.app

import android.content.ContentValues
import android.content.Context
import android.graphics.*
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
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
import kotlin.math.max
import kotlin.math.min

@Composable
fun InstagramStudioPage() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sourcePhoto by remember { mutableStateOf<Bitmap?>(null) }
    var rendered by remember { mutableStateOf<Bitmap?>(null) }
    var headline by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("لاهیجان") }
    var status by remember { mutableStateOf("عکس خبر را انتخاب کن و تیتر را وارد کن.") }
    var saving by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        sourcePhoto = uri?.let { runCatching { context.contentResolver.openInputStream(it)?.use { input -> BitmapFactory.decodeStream(input) } }.getOrNull() }
        rendered = null
        status = if (sourcePhoto != null) "عکس دریافت شد؛ تیتر را وارد و پیش‌نمایش را بساز." else "خواندن تصویر ناموفق بود."
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("استودیوی اینستاگرام ابریشم پرس", style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary)
        Text("قالب خبری عمودی با پس‌زمینه محو، عکس اصلی در مرکز و تیتر در کادر زرد.")
        Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) { Text("انتخاب عکس خبر") }
        OutlinedTextField(category, { category = it }, Modifier.fillMaxWidth(),
            label = { Text("دسته‌بندی خبر") }, singleLine = true)
        OutlinedTextField(headline, { headline = it }, Modifier.fillMaxWidth(),
            label = { Text("تیتر خبر") }, minLines = 2, maxLines = 4)
        Button(onClick = {
            val photo = sourcePhoto
            if (photo == null) status = "ابتدا عکس خبر را انتخاب کن."
            else if (headline.isBlank()) status = "تیتر خبر را وارد کن."
            else {
                rendered = renderAbrishamTemplate(photo, headline.trim(), category.trim())
                status = "پیش‌نمایش ساخته شد. در صورت تأیید، تصویر را ذخیره کن."
            }
        }, enabled = sourcePhoto != null && headline.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
            Text("ساخت پیش‌نمایش")
        }
        rendered?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxWidth().heightIn(max = 620.dp)) }
        Button(onClick = {
            val bitmap = rendered
            if (bitmap == null) status = "ابتدا پیش‌نمایش را بساز."
            else scope.launch {
                saving = true
                status = try {
                    withContext(Dispatchers.IO) { saveInstagramBitmap(context, bitmap) }
                    "تصویر نهایی در پوشه Pictures/AbrishamPress ذخیره شد."
                } catch (e: Exception) { "ذخیره تصویر ناموفق بود: ${e.message ?: "خطای نامشخص"}" }
                saving = false
            }
        }, enabled = rendered != null && !saving, modifier = Modifier.fillMaxWidth()) {
            Text(if (saving) "در حال ذخیره..." else "ذخیره تصویر در گوشی")
        }
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("خروجی این قالب ۱۰۸۰×۱۹۲۰ است. فونت ضخیم فارسی از فونت‌های داخلی اندروید استفاده می‌کند.",
            style = MaterialTheme.typography.bodySmall)
    }
}

private fun renderAbrishamTemplate(source: Bitmap, headline: String, category: String): Bitmap {
    val w = 1080
    val h = 1920
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val full = RectF(0f, 0f, w.toFloat(), h.toFloat())

    // Blurred, enlarged copy of the same photo fills the background.
    val coverScale = max(w.toFloat() / source.width, h.toFloat() / source.height)
    val bg = Bitmap.createScaledBitmap(source,
        max(1, (source.width * coverScale / 24f).toInt()),
        max(1, (source.height * coverScale / 24f).toInt()), true)
    val blurred = Bitmap.createScaledBitmap(bg, w, h, true)
    canvas.drawBitmap(blurred, null, full, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    canvas.drawRect(full, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66000000 })

    // Central sharp photo, preserving its complete frame (fit, never forced crop).
    val photoRect = RectF(0f, 620f, w.toFloat(), 1120f)
    val fit = min(photoRect.width() / source.width, photoRect.height() / source.height)
    val dw = source.width * fit
    val dh = source.height * fit
    val dst = RectF((w-dw)/2f, photoRect.centerY()-dh/2f, (w+dw)/2f, photoRect.centerY()+dh/2f)
    canvas.drawBitmap(source, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

    // White rounded frame and signature geometric details from the reference.
    val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.STROKE; strokeWidth = 13f }
    canvas.drawRoundRect(RectF(18f, 300f, 1062f, 1705f), 105f, 105f, white)
    canvas.drawLine(420f, 300f, 1025f, 300f, white)
    canvas.drawLine(350f, 1205f, 760f, 1205f, white)
    canvas.drawLine(95f, 1220f, 95f, 1435f, white)
    canvas.drawLine(95f, 1435f, 745f, 1435f, white)
    canvas.drawLine(745f, 1435f, 790f, 1390f, white)
    val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    for (row in 0..4) for (col in 0..6) canvas.drawCircle(790f + col*36f, 1190f + row*34f, 8f, dot)

    // Brand wordmark in the position reserved for the original logo.
    val brand = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; textSize = 58f; typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        textAlign = Paint.Align.LEFT; setShadowLayer(4f, 2f, 2f, Color.BLACK)
    }
    canvas.drawText("ابریشم پرس", 105f, 270f, brand)

    // The title sits centered on the yellow capsule, like the supplied Instagram example.
    val yellow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 195, 0) }
    val titleBox = RectF(155f, 1260f, 925f, 1510f)
    canvas.drawRoundRect(titleBox, 48f, 48f, yellow)
    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK; textSize = 66f; typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        textAlign = Paint.Align.CENTER; style = Paint.Style.FILL
    }
    val stroke = TextPaint(titlePaint).apply { color = Color.WHITE; style = Paint.Style.STROKE; strokeWidth = 5f }
    val layoutWidth = 700
    val textLayout = StaticLayout.Builder.obtain(headline, 0, headline.length, titlePaint, layoutWidth)
        .setAlignment(Layout.Alignment.ALIGN_CENTER).setTextDirection(android.text.TextDirectionHeuristics.RTL)
        .setIncludePad(false).setMaxLines(3).build()
    val strokeLayout = StaticLayout.Builder.obtain(headline, 0, headline.length, stroke, layoutWidth)
        .setAlignment(Layout.Alignment.ALIGN_CENTER).setTextDirection(android.text.TextDirectionHeuristics.RTL)
        .setIncludePad(false).setMaxLines(3).build()
    val scaleText = min(1f, 195f / max(1, textLayout.height).toFloat())
    canvas.save()
    canvas.translate(titleBox.centerX() - layoutWidth/2f, titleBox.centerY() - textLayout.height*scaleText/2f)
    canvas.scale(scaleText, scaleText)
    strokeLayout.draw(canvas)
    textLayout.draw(canvas)
    canvas.restore()

    if (category.isNotBlank()) {
        val cat = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 34f; typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(category.take(24), 1005f, 1640f, cat)
    }
    // Small lower-right brand mark, echoing the original frame.
    val mark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 115f; typeface = Typeface.create("sans-serif-black", Typeface.BOLD) }
    canvas.drawText("H", 900f, 1750f, mark)
    return out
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
        if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 95, stream)) throw IllegalStateException("فشرده‌سازی تصویر ناموفق بود.")
    } ?: throw IllegalStateException("فایل خروجی باز نشد.")
}
