package com.hamedai.app

import android.text.Html
import android.util.Xml
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private data class FinderSource(val title:String,val url:String,val publisher:String="",val excerpt:String="",val fullText:String="")

@Composable
internal fun NewsFinderPage(onTransfer: (String, String, String) -> Unit = { _, _, _ -> }) {
    val context= LocalContext.current
    val scope= rememberCoroutineScope()
    var topic by remember { mutableStateOf("") }
    var links by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("موضوع خبر را وارد کن؛ می‌توانی لینک چند خبر را هم اضافه کنی.") }
    var sources by remember { mutableStateOf<List<FinderSource>>(emptyList()) }
    var headline by remember { mutableStateOf("") }
    var lead by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Text("🔎  خبر‌یاب", style=MaterialTheme.typography.headlineSmall, color=MaterialTheme.colorScheme.primary)
        Text("جست‌وجوی چندمنبعی و تولید خبر اختصاصی ابریشم پرس", style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(topic,{topic=it},Modifier.fillMaxWidth(),label={Text("موضوع خبر")},placeholder={Text("مثلاً: وضعیت پروژه‌های عمرانی لاهیجان")},minLines=2)
        OutlinedTextField(links,{links=it},Modifier.fillMaxWidth(),label={Text("لینک خبرها؛ هر لینک در یک خط")},minLines=3)
        Button(onClick={
            scope.launch {
                busy=true; sources=emptyList(); headline=""; lead=""; body=""; notes=""
                status="در حال جست‌وجو و بررسی منابع..."
                try {
                    val gathered=withContext(Dispatchers.IO){collectFinderSources(topic.trim(),links)}
                    if(gathered.isEmpty()) throw IllegalStateException("منبع قابل استفاده‌ای پیدا نشد.")
                    sources=gathered
                    // The chat gateway accepts at most 12,000 characters per message.
                    // Keep the source identity and a short evidence extract while staying well below that limit.
                    val facts=gathered.take(10).mapIndexed { i,s ->
                        "منبع ${i+1}: ${s.publisher}\nعنوان: ${s.title.take(220)}\nلینک: ${s.url}\nخلاصه: ${s.excerpt.take(350)}\nمتن: ${s.fullText.take(550)}"
                    }.joinToString("\n---\n").take(8200)
                    val prompt="""تو دبیر ارشد تحریریه ابریشم پرس هستی. با تجمیع اطلاعات منابع زیر یک خبر اختصاصی و مستقل بنویس؛ نه خلاصه جداگانه منابع و نه بازنویسی یکی از آن‌ها.
موضوع: ${topic.ifBlank { "بر پایه لینک‌های ارائه‌شده" }}
- اطلاعات تکراری را ادغام و یک روایت خبری منسجم بساز.
- فقط واقعیت‌های پشتیبانی‌شده در منابع را قطعی بنویس.
- تناقض‌ها، اعداد یا تاریخ‌های ناسازگار را در verification_notes اعلام کن.
- هیچ نام، سمت، تاریخ، عدد، نقل‌قول، علت یا پیامدی را جعل یا از حافظه عمومی اضافه نکن.
- اگر فقط تیتر یا خلاصه در دسترس است، از همان فراتر نرو.
- تیتر حرفه‌ای، لید و بدنه مستقل و روان تولید کن؛ متن را منبع‌به‌منبع نچین.
- خروجی فقط JSON معتبر باشد: {"headline":"...","lead":"...","body":"...","verification_notes":"..."}
منابع:
$facts"""
                    status="اطلاعات جمع شد؛ در حال تدوین خبر اختصاصی..."
                    val answer=withContext(Dispatchers.IO){requestCloudflarePrompt(context,prompt.take(10000))}
                    val jsonText=Regex("\\{[\\s\\S]*\\}").find(answer)?.value ?: throw IllegalStateException("پاسخ مدل قالب JSON نداشت.")
                    val result=JSONObject(jsonText)
                    headline=result.optString("headline").trim()
                    lead=result.optString("lead").trim()
                    body=result.optString("body").trim()
                    notes=result.optString("verification_notes").trim()
                    if(headline.isBlank()||lead.isBlank()||body.isBlank()) throw IllegalStateException("تیتر، لید یا بدنه خبر خالی است.")
                    status="خبر اختصاصی آماده شد؛ منابع و موارد نیازمند بررسی را مرور کن."
                } catch(e:Exception) { status="تولید خبر ناموفق بود: ${e.message ?: "خطای نامشخص"}" }
                finally { busy=false }
            }
        },enabled=!busy&&(topic.isNotBlank()||links.lines().any{it.trim().startsWith("http")}),modifier=Modifier.fillMaxWidth()) {
            Text(if(busy) "در حال جست‌وجو و تدوین..." else "جست‌وجو و تولید خبر اختصاصی")
        }
        Text(status,color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.bodySmall)
        if(sources.isNotEmpty()) {
            Text("منابع بررسی‌شده (${sources.size})",style=MaterialTheme.typography.titleMedium)
            sources.forEachIndexed { i,s ->
                Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) {
                    Text("${i+1}. ${s.title}",style=MaterialTheme.typography.titleSmall)
                    Text(s.publisher.ifBlank{s.url},style=MaterialTheme.typography.bodySmall)
                    TextButton(onClick={runCatching{context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse(s.url)))}}){Text("بازکردن منبع")}
                } }
            }
        }
        if(headline.isNotBlank()) {
            Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
                Text("خبر اختصاصی",style=MaterialTheme.typography.titleLarge,color=MaterialTheme.colorScheme.primary)
                OutlinedTextField(headline,{headline=it},Modifier.fillMaxWidth(),label={Text("تیتر")},minLines=2)
                OutlinedTextField(lead,{lead=it},Modifier.fillMaxWidth(),label={Text("لید")},minLines=3)
                OutlinedTextField(body,{body=it},Modifier.fillMaxWidth(),label={Text("متن خبر")},minLines=8)
                if(notes.isNotBlank()){Text("موارد نیازمند راستی‌آزمایی",color=MaterialTheme.colorScheme.error);Text(notes)}
                OutlinedButton(onClick={
                    val clip=context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    clip.setPrimaryClip(android.content.ClipData.newPlainText("خبر اختصاصی","$headline\n\n$lead\n\n$body"))
                    status="خبر کامل کپی شد."
                },modifier=Modifier.fillMaxWidth()){Text("کپی خبر کامل")}
                Button(onClick={onTransfer(headline,lead,body)},modifier=Modifier.fillMaxWidth()) { Text("انتقال به ابزار خبرنگاری") }
            } }
        }
        Text("پیش‌نویس هوش مصنوعی است؛ پیش از انتشار منابع و موارد نیازمند راستی‌آزمایی را بررسی کن.",style=MaterialTheme.typography.bodySmall)
    }
}

private fun collectFinderSources(topic:String,rawLinks:String):List<FinderSource>{
    val found=linkedMapOf<String,FinderSource>()
    if(topic.isNotBlank()){
        val q=URLEncoder.encode(topic,"UTF-8")
        listOf("https://news.google.com/rss/search?q=$q&hl=fa&gl=IR&ceid=IR:fa","https://news.google.com/rss/search?q=$q&hl=en-US&gl=US&ceid=US:en").forEach { feed ->
            runCatching{parseFinderRss(readFinderUrl(feed))}.getOrDefault(emptyList()).forEach{if(found.size<10)found.putIfAbsent(it.url,it)}
        }
    }
    rawLinks.lines().map{it.trim()}.filter{it.startsWith("https://")||it.startsWith("http://")}.take(8).forEach { link ->
        runCatching{readFinderPage(link)}.getOrNull()?.let{found.putIfAbsent(link,it.copy(url=link))}
    }
    return found.values.take(14).map { item ->
        if(item.fullText.isNotBlank()) item else runCatching {
            val page=readFinderPage(item.url)
            item.copy(title=page.title.ifBlank{item.title},excerpt=listOf(item.excerpt,page.excerpt).filter{it.isNotBlank()}.distinct().joinToString("\n"),fullText=page.fullText)
        }.getOrDefault(item)
    }
}
private fun parseFinderRss(xml:String):List<FinderSource>{
    val p=Xml.newPullParser();p.setInput(xml.reader());val out=mutableListOf<FinderSource>()
    var event=p.eventType;var inItem=false;var tag="";var title="";var link="";var source="";var desc=""
    while(event!=XmlPullParser.END_DOCUMENT&&out.size<10){
        when(event){
            XmlPullParser.START_TAG->{tag=p.name;if(tag=="item"){inItem=true;title="";link="";source="";desc=""}}
            XmlPullParser.TEXT,XmlPullParser.CDSECT->if(inItem){val v=p.text.orEmpty().trim();when(tag){"title"->title=v;"link"->link=v;"source"->source=v;"description"->desc=v}}
            XmlPullParser.END_TAG->if(p.name=="item"&&inItem){if(title.isNotBlank()&&link.startsWith("http"))out.add(FinderSource(cleanFinder(title),link,source,cleanFinder(desc)));inItem=false}
        };event=p.next()
    };return out
}
private fun readFinderUrl(address:String):String{
    val c=URL(address).openConnection() as HttpURLConnection
    try{c.connectTimeout=12000;c.readTimeout=18000;c.instanceFollowRedirects=true;c.setRequestProperty("User-Agent","Mozilla/5.0 Android HamedAI");val code=c.responseCode
        if(code !in 200..299)throw IllegalStateException("HTTP $code")
        return c.inputStream.bufferedReader(Charsets.UTF_8).use{it.readText()}
    }finally{c.disconnect()}
}
private fun readFinderPage(address:String):FinderSource{
    val c=URL(address).openConnection() as HttpURLConnection
    try{
        c.connectTimeout=12000;c.readTimeout=18000;c.instanceFollowRedirects=true;c.setRequestProperty("User-Agent","Mozilla/5.0 Android HamedAI");val code=c.responseCode
        if(code !in 200..299)throw IllegalStateException("HTTP $code")
        val html=c.inputStream.bufferedReader(Charsets.UTF_8).use{it.readText()}
        val title=Regex("(?is)<title[^>]*>(.*?)</title>").find(html)?.groupValues?.getOrNull(1).orEmpty()
        val desc=Regex("(?is)<meta[^>]+(?:name|property)=['\\\"](description|og:description)['\\\"][^>]+content=['\\\"](.*?)['\\\"]").find(html)?.groupValues?.getOrNull(2).orEmpty()
        val main=Regex("(?is)<(article|main)[^>]*>(.*?)</\\\\1>").find(html)?.groupValues?.getOrNull(2).orEmpty().ifBlank{html}
        val text=main.replace(Regex("(?is)<(script|style|nav|footer|header|aside)[^>]*>.*?</\\\\1>")," ").replace(Regex("(?s)<[^>]+>")," ")
        return FinderSource(cleanFinder(Html.fromHtml(title).toString()),c.url.toString(),"",cleanFinder(Html.fromHtml(desc,Html.FROM_HTML_MODE_COMPACT).toString()).take(1000),cleanFinder(Html.fromHtml(text,Html.FROM_HTML_MODE_COMPACT).toString()).take(6000))
    }finally{c.disconnect()}
}
private fun cleanFinder(s:String)=s.replace(Regex("\\s+")," ").trim()
