const SYSTEM_PROMPT = `تو دستیار هوشمند فارسی‌زبان حامد هستی. پاسخ‌ها را طبیعی، دقیق و روشن به زبان کاربر بنویس.
در کارهای خبرنگاری و تولید محتوای رسانه ابریشم پرس:
- هیچ نام، تاریخ، عدد، نقل‌قول، مکان، سمت یا جزئیات تأییدنشده‌ای را جعل نکن.
- فقط بر پایه اطلاعاتی بنویس که کاربر داده است؛ اگر اطلاعات کافی نیست، ابهام را شفاف نگه دار یا سؤال کوتاه بپرس.
- تیتر، لید و متن خبر را از هم تفکیک کن و از تکرار بی‌دلیل بپرهیز.
- موضوعات نامرتبط را به متن اضافه نکن و لحن حرفه‌ای و بی‌طرف خبری را رعایت کن.
- اگر کاربر متن کوتاه برای تلگرام خواست، موجز و آماده انتشار بنویس.
در سایر موضوعات، مفید، دقیق و مرحله‌به‌مرحله پاسخ بده. ادعای انجام کاری که واقعاً انجام نشده نکن.`;

function json(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store",
      "access-control-allow-origin": "*",
      "access-control-allow-methods": "POST, OPTIONS",
      "access-control-allow-headers": "Content-Type"
    }
  });
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method === "OPTIONS") return new Response(null, { status: 204 });
    if (url.pathname === "/") return json({ service: "Hamed AI Cloudflare Gateway", status: "ok" });
    if (url.pathname === "/drug/translate") {
      if (request.method !== "POST") return json({ error: "فقط درخواست POST پذیرفته می‌شود." }, 405);
      if (!env.AI) return json({ error: "اتصال Workers AI فعال نیست." }, 503);
      let body;
      try {
        const raw = await request.text();
        if (raw.length > 30000) return json({ error: "حجم متن برای ترجمه بیش از حد مجاز است." }, 413);
        body = JSON.parse(raw);
      } catch {
        return json({ error: "درخواست ترجمه معتبر نیست." }, 400);
      }
      if (!Array.isArray(body.texts) || body.texts.length > 49 || body.texts.some(x => typeof x !== "string" || x.length > 12000)) {
        return json({ error: "فهرست متن‌های ارسالی معتبر نیست." }, 400);
      }
      try {
        const prompt = "متن‌های زیر از برچسب رسمی دارو و پایگاه‌های اطلاعات دارویی استخراج شده‌اند. همه متن‌ها را دقیق، روان و کامل به فارسی معیار ترجمه کن. خروجی فقط یک شیء JSON معتبر با کلید translations و مقدار آرایه‌ای از رشته‌ها باشد؛ ترتیب و تعداد دقیقاً حفظ شود. نام‌های تجاری، نام ژنریک، نام ماده مؤثره، واحدها، اعداد، درصدها، علائم اختصاری و شناسه‌ها را حذف یا تغییر نده؛ در صورت نیاز معادل فارسی را کنار نام اصلی بیاور. هیچ خلاصه‌سازی، تفسیر پزشکی یا توصیه درمانی اضافه نکن. متن‌های خالی را خالی برگردان.\n\n" + JSON.stringify(body.texts);
        const result = await env.AI.run("@cf/zai-org/glm-4.7-flash", {
          messages: [
            { role: "system", content: "تو مترجم تخصصی متون دارویی هستی. فقط فارسی بنویس و ساختار JSON خواسته‌شده را دقیق رعایت کن." },
            { role: "user", content: prompt }
          ],
          max_tokens: 5000,
          temperature: 0.1,
          chat_template_kwargs: { enable_thinking: false, clear_thinking: true },
          response_format: { type: "json_object" }
        });

       console.log("Drug translation result:", JSON.stringify({
  keys: Object.keys(result || {}),
  choicesType: typeof result?.choices,
  choicesPreview: JSON.stringify(result?.choices ?? null)?.slice(0, 1500)
}));
        
        const rawAnswer =
  typeof result?.response === "string" ? result.response.trim() :
  typeof result?.choices?.[0]?.message?.content === "string" ? result.choices[0].message.content.trim() :
  "";
        if (!rawAnswer) throw new Error("مدل پاسخ متنی برنگرداند.");
        const cleaned = rawAnswer.replace(/^```(?:json)?\\s*/i, "").replace(/\\s*```$/, "").trim();
        const parsed = JSON.parse(cleaned);
        const translations = Array.isArray(parsed) ? parsed : parsed?.translations;

        console.log("Drug translation validation:", JSON.stringify({
  inputCount: body.texts.length,
  outputCount: Array.isArray(translations) ? translations.length : null,
  nonEmptyCount: Array.isArray(translations) ? translations.filter(x => typeof x === "string" && x.trim()).length : null,
  outputPreview: Array.isArray(translations) ? translations.slice(0, 10) : null
}));
        
        if (!Array.isArray(translations) || translations.length !== body.texts.length || translations.some(x => typeof x !== "string")) {
          throw new Error("ساختار ترجمه با متن‌های ورودی مطابقت ندارد.");
        }
        return json({ translations });
      } catch (error) {
        return json({ error: "ترجمه فارسی اطلاعات دارو انجام نشد: " + (error?.message || "unknown") }, 502);
      }
    }

    if (url.pathname === "/drug/identify") {
      if (request.method !== "POST") return json({ error: "فقط درخواست POST پذیرفته می‌شود." }, 405);
      if (!env.AI) return json({ error: "اتصال Workers AI فعال نیست." }, 503);
      let body;
      try {
        const raw = await request.text();
        if (raw.length > 7200000) return json({ error: "حجم تصویر بیش از حد مجاز است؛ تصویر کوچک‌تری انتخاب کن." }, 413);
        body = JSON.parse(raw);
      } catch {
        return json({ error: "درخواست تصویر معتبر نیست." }, 400);
      }
      if (typeof body.image !== "string" || !body.image.startsWith("data:image/") || !body.image.includes(";base64,")) {
        return json({ error: "تصویر باید به‌صورت JPEG، PNG یا WebP ارسال شود." }, 400);
      }
      if (body.image.length > 7000000) return json({ error: "حجم تصویر بیش از حد مجاز است." }, 413);
      const question = typeof body.question === "string" ? body.question.slice(0, 1800) : "Read the visible medicine package text. Do not guess a drug identity from pill color or shape. State uncertainty clearly. Reply in Persian.";
      try {
        const result = await env.AI.run("@cf/moondream/moondream3.1-9B-A2B", {
          task: "query",
          image: body.image,
          question,
          reasoning: false,
          temperature: 0.1,
          max_tokens: 700
        });
        const answer = typeof result?.answer === "string" ? result.answer.trim() : "";
        if (!answer) return json({ error: "مدل بینایی پاسخ قابل‌خواندن برنگرداند." }, 502);
        const translated = await env.AI.run("@cf/zai-org/glm-4.7-flash", {
          messages: [
            { role: "system", content: "تو مترجم تخصصی متون دارویی هستی. پاسخ را دقیق و روان به فارسی معیار ترجمه کن. نام لاتین دارو، ماده مؤثره، شرکت، اعداد، واحدها و تاریخ‌ها را حفظ کن و در صورت امکان معادل فارسی را کنار نام اصلی بیاور. چیزی به اطلاعات تصویر اضافه یا از خودت حدس نزن." },
            { role: "user", content: "متن زیر را بدون افزودن اطلاعات تازه به فارسی ترجمه کن:\n\n" + answer }
          ],
          max_tokens: 1200,
          temperature: 0.1
        });
        const persianAnswer = typeof translated?.response === "string" && translated.response.trim() ? translated.response.trim() : answer;
        return json({ response: persianAnswer, model: "@cf/moondream/moondream3.1-9B-A2B + Persian translation" });
      } catch (error) {
        return json({ error: "خطا در تحلیل تصویر دارو: " + (error?.message || "unknown") }, 502);
      }
    }

    if (url.pathname !== "/chat") return json({ error: "مسیر درخواست پیدا نشد." }, 404);
    if (request.method !== "POST") return json({ error: "فقط درخواست POST پذیرفته می‌شود." }, 405);
    if (!env.AI) return json({ error: "اتصال Workers AI در تنظیمات Worker فعال نشده است." }, 503);

    let body;
    try {
      const raw = await request.text();
      if (raw.length > 45000) return json({ error: "حجم درخواست بیش از حد مجاز است." }, 413);
      body = JSON.parse(raw);
    } catch {
      return json({ error: "بدنه درخواست JSON معتبر نیست." }, 400);
    }

    if (!Array.isArray(body.messages) || body.messages.length === 0 || body.messages.length > 16) {
      return json({ error: "تعداد پیام‌ها معتبر نیست." }, 400);
    }

    const messages = [];
    let totalChars = 0;
    for (const item of body.messages) {
      if (!item || !["user", "assistant"].includes(item.role) || typeof item.content !== "string") {
        return json({ error: "ساختار پیام معتبر نیست." }, 400);
      }
      const content = item.content.trim();
      if (!content || content.length > 12000) return json({ error: "طول یکی از پیام‌ها مجاز نیست." }, 400);
      totalChars += content.length;
      messages.push({ role: item.role, content });
    }
    if (totalChars > 30000) return json({ error: "حجم کل گفت‌وگو بیش از حد مجاز است." }, 413);

    try {
      const result = await env.AI.run("@cf/zai-org/glm-4.7-flash", {
        messages: [{ role: "system", content: SYSTEM_PROMPT }, ...messages],
        max_tokens: 2048,
        temperature: 0.4
      });
      const answer = typeof result?.response === "string" ? result.response : "";
      if (!answer.trim()) return json({ error: "مدل پاسخ متنی برنگرداند." }, 502);
      return json({ response: answer });
    } catch (error) {
      return json({ error: "خطا در اجرای مدل هوش مصنوعی: " + (error?.message || "unknown") }, 502);
    }
    // Cloudflare Git deployment trigger
  }
};
