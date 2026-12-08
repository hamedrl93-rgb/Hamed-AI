/**
 * Cloudflare Worker: Abrisham Press Telegram publisher
 * Required bindings:
 *   Secret: TELEGRAM_BOT_TOKEN
 *   KV namespace: PUBLISHED_NEWS
 *
 * POST /telegram/send
 * Text payload:  { channel, text, sourceUrl, idempotencyKey }
 * Photo payload: { channel, photoUrl, caption, sourceUrl, idempotencyKey }
 */
export default {
  async fetch(request, env) {
    const cors = {
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "POST, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type"
    };

    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: cors });
    }

    const json = (data, status = 200) =>
      new Response(JSON.stringify(data), {
        status,
        headers: { ...cors, "Content-Type": "application/json; charset=utf-8" }
      });

    const url = new URL(request.url);
    if (url.pathname !== "/telegram/send") return json({ ok: false, error: "مسیر نامعتبر است." }, 404);
    if (request.method !== "POST") return json({ ok: false, error: "فقط POST مجاز است." }, 405);
    if (!env.TELEGRAM_BOT_TOKEN) return json({ ok: false, error: "توکن ربات روی Worker تنظیم نشده است." }, 500);
    if (!env.PUBLISHED_NEWS) return json({ ok: false, error: "اتصال KV با نام PUBLISHED_NEWS تنظیم نشده است." }, 500);

    let data;
    try {
      data = await request.json();
    } catch {
      return json({ ok: false, error: "بدنه درخواست JSON معتبر نیست." }, 400);
    }

    const channel = data.channel || "@abrisshampress";
    if (channel !== "@abrisshampress") return json({ ok: false, error: "کانال مقصد مجاز نیست." }, 400);

    const key = String(data.idempotencyKey || "").trim();
    if (!key) return json({ ok: false, error: "شناسه یکتای انتشار ارسال نشده است." }, 400);

    const duplicate = await env.PUBLISHED_NEWS.get(key);
    if (duplicate) return json({ ok: true, duplicate: true });

    const isPhoto = Boolean(data.photoUrl);
    let telegramMethod;
    let telegramPayload;

    if (isPhoto) {
      const photoUrl = String(data.photoUrl).trim();
      const caption = String(data.caption || "");
      if (!photoUrl.startsWith("https://")) return json({ ok: false, error: "لینک تصویر باید HTTPS باشد." }, 400);
      if (!caption.trim()) return json({ ok: false, error: "کپشن خالی است." }, 400);
      if ([...caption].length > 1024) return json({ ok: false, error: "کپشن از محدودیت ۱۰۲۴ نویسه تلگرام بیشتر است." }, 400);
      telegramMethod = "sendPhoto";
      telegramPayload = { chat_id: channel, photo: photoUrl, caption };
    } else {
      const text = String(data.text || "");
      if (!text.trim()) return json({ ok: false, error: "متن خبر خالی است." }, 400);
      if ([...text].length > 4096) return json({ ok: false, error: "متن از محدودیت تلگرام بیشتر است." }, 400);
      telegramMethod = "sendMessage";
      telegramPayload = { chat_id: channel, text, disable_web_page_preview: false };
    }

    const telegramResponse = await fetch(
      `https://api.telegram.org/bot${env.TELEGRAM_BOT_TOKEN}/${telegramMethod}`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(telegramPayload)
      }
    );

    let telegramResult;
    try {
      telegramResult = await telegramResponse.json();
    } catch {
      return json({ ok: false, error: "پاسخ نامعتبر از تلگرام دریافت شد." }, 502);
    }

    if (!telegramResponse.ok || !telegramResult.ok) {
      return json({
        ok: false,
        error: telegramResult.description || "ارسال به تلگرام ناموفق بود."
      }, 502);
    }

    await env.PUBLISHED_NEWS.put(key, JSON.stringify({
      messageId: telegramResult.result?.message_id || null,
      publishedAt: new Date().toISOString(),
      type: telegramMethod,
      sourceUrl: data.sourceUrl || ""
    }), { expirationTtl: 60 * 60 * 24 * 180 });

    return json({ ok: true, messageId: telegramResult.result?.message_id || null });
  }
};
