# دليل التثبيت والرفع الكامل — AetherTV

يحتوي هذا المشروع على ثلاثة أجزاء متكاملة:
1. **تطبيق Android & Google TV** (Kotlin + Jetpack Compose + Media3 ExoPlayer + Room Cache).
2. **سير عمل GitHub Actions لتوليد ملف APK تلقائياً** (`.github/workflows/build-apk.yml`).
3. **لوحة تحكم الموزعين والمشتركين وإدارة التحديثات على Render** (`render-admin-panel/`).

---

## 1) الرفع إلى GitHub وتوليد ملف APK تلقائياً

1. استخدم زر **GitHub** في شريط AI Studio أو نفّذ محلياً:
   ```bash
   git init
   git add .
   git commit -m "Initial AetherTV release"
   git remote add origin https://github.com/YOUR_USER/aethertv.git
   git push -u origin main
   ```
2. بمجرد الرفع إلى `main`، يعمل **GitHub Actions** تلقائياً:
   - افتح تبويب **Actions** -> **Build AetherTV APK**.
   - بعد اكتمال البناء، حمّل `AetherTV-debug-apk` من قسم **Artifacts**.
3. لبناء **Release APK موقّع** ونشره تلقائياً في GitHub Releases:
   - أضف في **Repository Settings → Secrets and variables → Actions**:
     - `KEYSTORE_BASE64`: محتوى ملف `.jks` مشفّراً بـ Base64.
     - `STORE_PASSWORD`: كلمة مرور الـ keystore.
     - `KEY_PASSWORD`: كلمة مرور المفتاح.
   - ثم أنشئ Tag جديد:
     ```bash
     git tag v1.0.1
     git push origin v1.0.1
     ```

---

## 2) نشر لوحة التحكم على Render

1. أنشئ حساباً على [Render](https://render.com) واضغط **New → Blueprint**.
2. اختر مستودع GitHub نفسه؛ سيتعرف Render تلقائياً على ملف `render-admin-panel/render.yaml`.
3. اضغط **Apply** ليتم تشغيل اللوحة وتوليد `ADMIN_API_KEY` آلياً (موجود داخل تبويب **Environment**).
4. بعد النشر ستحصل على رابط مثل:
   ```
   https://aethertv-admin-panel.onrender.com
   ```
5. افتح الرابط، أدخل `ADMIN_API_KEY`، وابدأ بإدارة:
   - **المشتركين والاشتراكات** (تفعيل/إيقاف/تجديد/عدد الاتصالات).
   - **الموزعين والأرصدة**.
   - **السيرفرات** (Xtream / M3U).
   - **إصدارات التطبيق والرجوع (Rollback)** عبر `/api/updates/manifest`.

---

## 3) ربط التطبيق بالسيرفر ولوحة التحديثات

- افتح تطبيق **AetherTV** على الهاتف أو **Google TV**.
- انتقل إلى تبويب **السيرفرات (Servers)**:
  - أضف حساب **Xtream Codes** (`http://host:port` + اسم المستخدم + كلمة المرور).
  - أو أضف رابط **M3U / M3U Plus**.
  - ضع رابط لوحة Render في حقل **Render Panel URL**.
- من **الإعدادات (Settings)**:
  - اختر اللغة **العربية (RTL)** أو **English (LTR)**.
  - اضبط نمط ثبات البث (**ثبات أقصى** لتقليل التقطيع في السيرفرات الضخمة).
  - فعّل **شاشة التوقف لأحدث الإضافات** أو اختر `AetherTV Ambient Showcase` من إعدادات شاشة التوقف في Google TV.
  - من **مركز التحديثات والرجوع** يمكنك الفحص التلقائي أو اليدوي والرجوع لأي إصدار سابق بنقرة واحدة عبر رابط التنزيل الآمن.

---

## 4) ملاحظة حول التثبيت الآلي في الخلفية وسياسة Google Play Creator Program

تم ضبط نظام التحديثات داخل التطبيق ليكون متوافقاً مع **Google Play Creator Program** افتراضياً:
- يتم فحص المانيفست وسجل الإصدارات والرجوع (`Rollback`) تلقائياً في الخلفية عبر `WorkManager`.
- عند اختيار تنزيل إصدار جديد أو الرجوع لإصدار سابق، يُفتح رابط الإصدار عبر متصفح/مثبت النظام بدون طلب الصلاحية المحظورة `REQUEST_INSTALL_PACKAGES`.
- عند توزيع التطبيق خارج Google Play (Sideloading)، يمكنك تفعيل التثبيت المباشر في فرع منفصل عند رغبتك.
