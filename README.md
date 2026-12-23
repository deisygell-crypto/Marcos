# أفق AI (Ofuq AI) — نماذج مفتوحة المصدر + Gemini

تطبيق ذكاء اصطناعي متكامل لنظام Android مبني بـ **Kotlin** و **Jetpack Compose** مع دعم حقيقي ومتعدد للمحركات (بث مباشر SSE بدون محاكاة أو بيانات وهمية).

## المحركات والنماذج الحقيقية المدعومة
- **Open Free (`Pollinations`)** — **يعمل فوراً بدون مفتاح API وبدون Firebase!** للنصوص والكود وتوليد الصور (`image.pollinations.ai`).
- **OpenRouter** — دعم كامل لنماذج مفتوحة المصدر (`openrouter/free`, `gemma-4-31b-it:free`, `nemotron-3-ultra-550b-a55b:free` أو أي معرّف مخصص).
- **Groq LPU** — سرعة استجابة فائقة لنماذج (`llama-3.3-70b-versatile`, `llama-3.1-8b-instant`, `qwen/qwen3-32b`, `openai/gpt-oss-120b`).
- **Ollama / Custom** — اتصل بخادمك المحلي أو أي خادم OpenAI-compatible (Ollama, LM Studio, vLLM).
- **Firebase Gemini** — يعمل تلقائياً عند توفر `app/google-services.json` (`gemini-4-hydrogen`, `gemini-3.5-flash-lite`, `gemini-nano-banana-2.1`).

## الأقسام
- **المحادثة**: بث فوري + إرفاق وتحليل الصور + سجل محلي قابل للبحث + تنسيق Markdown وأكواد monospace مع نسخ ومشاركة.
- **استوديو البرمجة**: توليد/إصلاح/تطوير/شرح الأكواد مع **معاينة حية آمنة** لتطبيقات HTML/CSS/JS ومكتبة محفوظة.
- **استوديو الصور**: توليد صور حقيقي مجاناً عبر **Pollinations**، أو توليد وتعديل الصور عبر **Gemini Nano Banana 2.1**.
- **التخصيص**: تبديل المزوّد والنموذج والمفتاح (يُحفظ محلياً فقط)، الشخصية، الإبداع، والمظهر (داكن/فاتح/تلقائي).

## بناء وتحميل APK من مستودع GitHub جديد
1. ادفع المشروع عبر زر **GitHub** إلى مستودعك (جديد أو حالي).
2. يعمل سير العمل **Build Android APK** تلقائياً:
   - يستعيد `debug.keystore` من `debug.keystore.base64` (أو ينشئه تلقائياً).
   - يبني التطبيق بسلاسة حتى لو لم يوجد `app/google-services.json` (يبدأ تلقائياً بالمحركات المفتوحة!).
   - ينشر **`OfuqAI-debug.apk`** مباشرةً في قسم **Releases** وأيضاً داخل **Actions ← Artifacts**.
3. لتحميل التطبيق: افتح **Releases** في المستودع واضغط **`OfuqAI-debug.apk`**.
