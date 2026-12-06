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
  }
};
