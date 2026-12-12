const MODEL = "openai/gpt-4o-mini";
const MAX_MESSAGE_CHARS = 4000;
const MAX_CONTEXT_CHARS = 12000;
const MAX_HISTORY_MESSAGES = 8;

function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store",
      "access-control-allow-origin": "*",
      "access-control-allow-methods": "POST, OPTIONS",
      "access-control-allow-headers": "content-type"
    }
  });
}

export default async function handler(request: Request): Promise<Response> {
  if (request.method === "OPTIONS") return json({ ok: true });
  if (request.method !== "POST") return json({ error: "استخدم طلب POST." }, 405);

  const token = request.headers.get("x-vercel-oidc-token") || process.env.VERCEL_OIDC_TOKEN;
  if (!token) return json({ error: "خدمة الذكاء الاصطناعي لم تُفعّل على الخادم بعد." }, 503);

  let body: any;
  try { body = await request.json(); } catch { return json({ error: "بيانات الطلب غير صالحة." }, 400); }

  const message = typeof body?.message === "string" ? body.message.trim() : "";
  const context = typeof body?.context === "string" ? body.context.slice(0, MAX_CONTEXT_CHARS) : "";
  if (!message || message.length > MAX_MESSAGE_CHARS) {
    return json({ error: "اكتب سؤالًا لا يتجاوز 4000 حرف." }, 400);
  }

  const history = Array.isArray(body?.history) ? body.history.slice(-MAX_HISTORY_MESSAGES) : [];
  const safeHistory = history
    .filter((item: any) => item && (item.role === "user" || item.role === "assistant") && typeof item.content === "string")
    .map((item: any) => ({ role: item.role, content: item.content.slice(0, 2000) }));

  const system = [
    "أنت المساعد التعليمي الذكي داخل تطبيق STUDY SPACE.",
    "اشرح بالعربية الواضحة وبأسلوب مناسب للمرحلة الدراسية التي يذكرها الطالب.",
    "ابدأ بالفكرة الأساسية ثم خطوات الحل ومثال قصير عند الحاجة. لا تخترع معلومات من كتاب غير مرفق.",
    "إذا أرسل الطالب سياق درس، اجعل الإجابة مرتبطة به وميّز بوضوح بين ما ورد في السياق وما هو شرح إضافي.",
    "ساعد الطالب على الفهم ولا تكتفِ بإعطاء الناتج النهائي في المسائل؛ اعرض خطوات الحل.",
    "إذا كان السؤال غير واضح فاطلب توضيحًا واحدًا. لا تدّعِ أنك قرأت صورة أو ملفًا لم يصلك.",
    "لا تطلب بيانات شخصية أو كلمات مرور. لا تقدم تشخيصًا طبيًا أو نصائح خطرة."
  ].join("\n");
  const userContent = context ? "سياق الدرس المرفق من الطالب:\n" + context + "\n\nسؤال الطالب:\n" + message : message;

  try {
    const upstream = await fetch("https://ai-gateway.vercel.sh/v1/chat/completions", {
      method: "POST",
      headers: {
        "authorization": "Bearer " + token,
        "content-type": "application/json"
      },
      body: JSON.stringify({
        model: MODEL,
        messages: [
          { role: "system", content: system },
          ...safeHistory,
          { role: "user", content: userContent }
        ],
        temperature: 0.35,
        max_tokens: 900
      }),
      signal: AbortSignal.timeout(25000)
    });
    const result: any = await upstream.json().catch(() => ({}));
    if (!upstream.ok) {
      const gatewayMessage = String(result?.error?.message || result?.message || "");
      const billingRequired = upstream.status === 403 && /credit card|customer_verification_required|free AI Gateway credit/i.test(gatewayMessage);
      const status = upstream.status === 429 ? 429 : 503;
      const error = status === 429
        ? "الطلبات كثيرة حاليًا. انتظر قليلًا ثم حاول مجددًا."
        : billingRequired
          ? "المساعد الذكي يحتاج تفعيل خدمة AI Gateway على حساب مالك الخدمة. اطلب من ولي أمرك مراجعة إعدادات الخدمة."
          : "تعذر تشغيل خدمة الذكاء الاصطناعي حاليًا.";
      return json({ error }, status);
    }
    const answer = result?.choices?.[0]?.message?.content;
    if (typeof answer !== "string" || !answer.trim()) return json({ error: "وصل رد غير مكتمل من خدمة الذكاء الاصطناعي." }, 502);
    return json({ answer: answer.trim(), model: MODEL });
  } catch {
    return json({ error: "تعذر الاتصال بخدمة الذكاء الاصطناعي. تحقق من الإنترنت وحاول مرة أخرى." }, 502);
  }
}
