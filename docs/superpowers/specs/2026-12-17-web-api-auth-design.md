# LifeLogAI — web uchun REST API va auth: dizayn

- **Sana:** 2026-12-17
- **Holat:** amalga oshirilgan (2026-12-17); API hujjati — `docs/api-documentation/controller/`
- **Belgilar:** **[Siz]** — egasining qarori, **[Claude]** — taklif (o'zgartirish mumkin), **[Builder]** — quruvchi hal qiladi
- **Bog'liq:** `2026-12-15-public-access-plans-design.md` (tariflar va token limiti — shu loyiha ustiga quriladi; `feat/public-access-plans` branchida).

## 1. Nima va nima uchun

Botda bor hamma narsa (ovqat qo'shish, AI savollariga javob, tahrirlash, tarix, bugun/hafta, vazn, profil, admin) brauzer orqali ham ishlashi kerak [Siz]. Bu loyiha faqat **backend**: REST API, auth va xavfsizlik. **Frontend alohida loyiha**, boshqa domenda bo'ladi, shuning uchun API'ni faqat HTTP orqali chaqiradi [Siz]. Telegram bot o'zgarishsiz ishlashda davom etadi [Siz]; bot va web bitta ma'lumotlar bazasi va bir xil biznes servislar ustida ishlaydi (monolit), shuning uchun tarif, token limiti va ovqat tarixi ikkalasida bir xil.

## 2. Maqsadlar

- Bot funksiyalarining hammasi `/api/v1` ostida REST API sifatida [Siz].
- Kirish uch yo'l bilan: **Telegram Login Widget**, **email + parol**, va ikkalasini bitta akkauntga bog'lash [Siz].
- Token asosidagi auth (frontend boshqa domenda): qisqa JWT + aylanuvchi refresh token [Claude].
- Web foydalanuvchisi ham bot kabi tarif va token limitiga bo'ysunadi (AI chaqiruvi hisobi yagona) [Siz].
- Admin funksiyalari (odamlar, rol, limit, tarif, statistika, FREE umumiy chegara, AI provayder/model) web'da ham bor [Siz].
- Frontend dasturchisi uchun to'liq API shartnomasi hujjati (`docs/api.md` yoki OpenAPI) [Claude].

## 3. Maqsad emas

- Frontend (alohida loyiha).
- Email tasdiqlash, parolni emailda tiklash: hozir loyihada SMTP yo'q [Siz]. Keyin qo'shiladi; ma'lumotlar modeli unga tayyor (`emailVerified`).
- Ikkita akkauntni birlashtirish (merge) [Siz]. To'qnashuvda 409 qaytariladi.
- To'lov va obuna sotish (alohida kelajak ishi; tarif modeli tayyor).
- Web push/eslatmalar (eslatma va kechki xulosa Telegramda qoladi).
- Telegram'dagi **xatti-harakatni** o'zgartirish. [Siz: "tg kodiga tegma" = funksiyalar o'zgarib ketmasin; umumiy metodlar bilan ishlash mumkin, bir xil kodni ikki joyga yozish mumkin emas.]

## 4. Anti-maqsadlar

- Telegram bot ishlamay qolishi yoki xulq-atvori o'zgarishi.
- Email bilan ommaviy ro'yxatdan o'tib FREE AI'ni ko'paytirish (har akkaunt 10 000 token). Himoya: IP bo'yicha ro'yxatdan o'tish cheklovi + FREE umumiy chegara.
- Taqiqlangan (`BLOCKED`) odamning eski tokeni bilan ishlashda davom etishi.
- Token o'g'irlansa uzoq vaqt amal qilishi; refresh token qayta ishlatilsa sessiya ochiq qolishi.
- Parol, token, JWT kaliti, bot tokeni logda yoki xato javobida ko'rinishi.
- Birovning ovqati/vazni/rasmiga kirib ketish (har so'rovda egalik tekshiruvi).

## 5. Cheklovlar

- Stek: Spring Boot 4.2, Java 17, Postgres + Liquibase, Redis, Spring MVC, Spring Security. Jackson 3 (`tools.jackson.*`). Kod uslubi `docs/superpowers/code-style.md` (qatlamli paketlar, `contract/` + `Impl`, har fayl sarlavhasida `Created by: Abdulbosit`).
- Egasi test yozmaydi (xotira `no-new-tests`): tekshiruv — kompilyatsiya, mavjud testlar va qo'lda `curl` ssenariysi. Signaturasi o'zgargani sabab sinadigan mavjud testlar moslanadi.
- Mavjud `SecurityConfig` webhook'dan boshqasini `denyAll` qiladi — webhook zanjiriga tegilmaydi.
- Tarif va limit: `PlanService`, `DailyLimitService`, `AppSettingService` (feat/public-access-plans) ishlatiladi; web uchun alohida limit mantiqi yozilmaydi.
- Ilova nginx/ngrok orqasida ishlaydi: mijoz IP'si `X-Forwarded-For` dan olinadi (`server.forward-headers-strategy=framework`).

## 6. Yondashuvlar

### 6.1 Token turi

| Yo'l | Mazmuni | Natija |
|---|---|---|
| A | Faqat uzoq muddatli JWT | Oddiy, lekin chiqarib bo'lmaydi: o'g'irlansa kun/hafta ochiq |
| **B** | **Qisqa JWT (15 daq) + aylanuvchi opaque refresh token (bazada hash)** | **Tanlandi** [Claude, tasdiqlangan]. Qo'shimcha kutubxonasiz; chiqarib tashlash va qayta-ishlatishni aniqlash mumkin |
| C | Spring Authorization Server / OAuth2 | Ortiqcha: bitta frontend, bitta ilova |

### 6.2 Web ovqat oqimi

| Yo'l | Mazmuni | Natija |
|---|---|---|
| A | Web uchun alohida servis yozish (Telegram servislari o'zgarishsiz) | Bir xil mantiq (tahlil → qoralama, javob → qayta tahlil, nom/qo'shish, gramm qoidalari) ikki joyda bo'lib qoladi — [Siz] taqiqladi |
| **B** | **Telegram servislaridagi umumiy, Telegramga aloqasiz mantiqni bitta `MealAiService` ga ko'chirish; Telegram servislari ham, web ham uni chaqiradi** | **Tanlandi** [Siz]. Telegram xatti-harakati o'zgarmaydi (faqat ichki chaqiruv yo'li), takrorlanish yo'q |

**Umumiy yadroga ko'chadigan mantiq (hozir Telegram servislari ichida, ba'zilari Telegram ichida ham ikki marta):**
- "AI tahlili → ovqat qoralamalari" (`MealIntakeServiceImpl.analyzeAndRender` ning Telegramsiz qismi: not-food tekshiruvi, ovqat turini aniqlash, matnni ovqat vaqtlari bo'yicha bo'lish, rasmlarni bog'lash, AI hisobini bog'lash, `ImageShrinker`).
- "Joriy savol" (`MealCardRenderer.currentQuestion`) va savolning dolzarbligini tekshirish (`MealAnswerServiceImpl.active`).
- "Javobni qo'llash": gramm javobi yoki aniqlashtirish (`clarify`: maksimal raund tekshiruvi + AI + qoralamani almashtirish yoki keyingi savol).
- "Nomni o'zgartirish" va "taom qo'shish" (`MealEditServiceImpl.analyzeThen` ning AI qismi).
- Gramm tekshiruvi (`MIN_GRAMS/MAX_GRAMS` va parse — hozir `MealAnswerServiceImpl` va `MealEditServiceImpl` da ikki nusxada) → bitta joyga (`NumberInput`).
- Profil qiymat chegaralari (`ProfileStateHandler` dagi `MIN_AGE…MAX_TARGET`, vaqt zonasi tekshiruvi) → bitta `ProfileLimits` ga; botdagi handler ham, web DTO tekshiruvi ham shuni ishlatadi.

**Xavf va uni yopish:** bu Telegram ovqat servislarining ichki qayta tuzilishi, ularni qoplaydigan avtomatik test yo'q. Shuning uchun refaktordan oldin vaqtincha (commit qilinmaydigan) xarakteristika-test bilan hozirgi xatti-harakat qayd etiladi, refaktordan keyin shu test yana o'tishi shart, so'ng o'chiriladi. Egasining "yangi test yozma" qoidasi saqlanadi (repoga test qo'shilmaydi).

### 6.3 Akkaunt bog'lash (tasdiqlangan [Siz])

Bog'lash faqat to'qnashuvsiz holatda: Telegram bilan kirgan odam o'ziga email+parol qo'sha oladi; email bilan kirgan odam Telegramni faqat o'sha Telegram ID bazada **yo'q** bo'lsa ulaydi; aks holda 409 va hech narsa o'zgarmaydi. Birlashtirish (merge) — keyingi bosqich.

## 7. Dizayn

### 7.1 Ma'lumotlar modeli

- `app_user.telegram_id` — **ixtiyoriy** (NOT NULL olib tashlanadi, noyoblik qoladi). Yangi: `email` (noyob, kichik harfda; ixtiyoriy), `password_hash` (ixtiyoriy), `email_verified` boolean default false.
- Yangi `refresh_token` jadvali: `id`, `user_id` FK, `family_id` (uuid), `token_hash` (noyob, SHA-256), `expires_at`, `used_at` (aylantirilganda), `revoked_at`, `created_at`/`updated_at` (+ ixtiyoriy `user_agent`, `ip`).
- Qolgan hammasi (rol, tarif, limit, profil, ovqat, vazn) `AppUser` ga bog'langani uchun o'zgarmaydi.

### 7.2 Telegram'ga bog'liq joylarning null-xavfsizligi (ixtiyoriy `telegramId` oqibati)

Veb-faqat akkauntda `telegramId == null` bo'ladi. Mavjud kodda quyidagilarni tekshirish va to'g'rilash shart [Builder: to'liq `grep telegramId` audit]:
- `UserServiceImpl.isEnvAdmin` — `List.of().contains(null)` NPE tashlaydi; null-xavfsiz qilinadi.
- Eslatma va kechki xulosa job'lari (`EveningSummaryJob`, `findReminderCandidates`) Telegram ID'siz odamlarni **o'tkazib yuborishi** kerak (so'rov shartiga `telegramId IS NOT NULL`).
- `ModelCatalogServiceImpl` Redis kaliti `admin.getTelegramId()` bo'yicha — `getId()` ga o'tkaziladi (xulq-atvor o'zgarmaydi).
- Admin ro'yxat/kartalar (`PersonCardRenderer`, `PeopleImageRenderer`) `telegramId` null bo'lsa ham chiqishi kerak.
- `AdminNotifier` va boshqa `telegramId` ishlatadigan joylar.

### 7.3 Auth oqimlari (`/api/v1/auth`)

- `POST /auth/register` `{email, password, displayName}` → 201 + tokenlar. Email kichik harfga keltiriladi, noyob (band bo'lsa 409). Parol 8–72 belgi (BCrypt chegarasi). Yangi odam `USER` + `FREE` (`PlanService.free()`), `telegramId = null`, `emailVerified = false`.
- `POST /auth/login` `{email, password}` → tokenlar. Xato javobi bir xil (`INVALID_CREDENTIALS`), email mavjudligi oshkor qilinmaydi. `BLOCKED` odam kirolmaydi (403).
- `POST /auth/telegram` — Telegram Login Widget ma'lumoti (`id, first_name, last_name, username, photo_url, auth_date, hash`). Tekshiruv: `data_check_string` (hash'siz maydonlar alifbo tartibida `key=value`, `\n` bilan) → `HMAC_SHA256(key = SHA256(bot_token))` hex bilan `hash` ni **doimiy vaqtda** solishtirish; `auth_date` 10 daqiqadan eski bo'lsa rad; bir xil `hash` ikkinchi marta ishlatilsa rad (Redis `lifelog:tg-login:{hash}`, TTL 10 daq — qayta ishlatishdan himoya). Muvaffaqiyatda `UserService.upsertFromTelegram` mantig'i bilan topiladi/yaratiladi (yangi odam bot bilan bir xil: `USER` + `FREE`), tokenlar beriladi. Bot orqali kelgan odam bilan **bir xil** akkaunt.
- `POST /auth/refresh` `{refreshToken}` → yangi juftlik; eski token `used_at` bilan belgilanadi. Allaqachon ishlatilgan token qayta kelsa — butun `family_id` bekor qilinadi (o'g'irlik belgisi) va 401.
- `POST /auth/logout` `{refreshToken}` — shu oila bekor qilinadi. `POST /auth/logout-all` — odamning hamma refresh tokenlari.
- `POST /auth/link-telegram` (autentifikatsiyalangan, widget ma'lumoti): shu `telegramId` bilan `AppUser` **bor** bo'lsa 409 `TELEGRAM_ALREADY_REGISTERED`; yo'q bo'lsa joriy odamga yoziladi.
- `POST /me/credentials` `{email, password}` (Telegram bilan kirgan, emaili yo'q odam uchun): email band bo'lsa 409; odamda allaqachon email bo'lsa 409.
- `POST /me/password` `{currentPassword, newPassword}` — hamma refresh tokenlar bekor qilinadi.
- `GET /me` — odam, rol, tarif (samarali tarif va muddat), bugungi token sarfi va limiti, `telegramLinked`, `emailSet`.

### 7.4 Xavfsizlik

- **Ikkinchi `SecurityFilterChain`** (`@Order(1)`, `securityMatcher("/api/**")`): stateless, CSRF o'chiq (Bearer token), CORS yoqiq, `JwtFilter` (jjwt, HS256, debtly kabi; kalit `lifelog.web.jwt-secret` — kamida 32 bayt, muhit o'zgaruvchisi, bo'sh bo'lsa web API ishga tushmaydi). Mavjud webhook zanjiri (`/telegram/webhook`) va `denyAll` o'zgarmaydi. Bog'liqlik: jjwt 0.13.0.
- **JWT:** `sub = userId`, `iat`, `exp` (15 daqiqa), `jti`. Rol/tarif tokenda **yo'q**: har so'rovda odam bazadan o'qiladi (JWT → `AppUser` konverteri). `BLOCKED` → 403 `ACCOUNT_BLOCKED`. `ROLE_USER`/`ROLE_ADMIN` authority; `/api/v1/admin/**` faqat `ADMIN`.
- **Parol:** BCrypt (kuch 12). Parol hech qachon loglanmaydi/qaytarilmaydi.
- **Cheklovlar (Redis, qiymatlar `lifelog.web.rate-limit.*` da):** login — email+IP bo'yicha 5/15 daq va IP bo'yicha 30/15 daq; register — IP bo'yicha 5/soat; `/auth/telegram` — IP bo'yicha; AI chaqiradigan endpointlar (`POST /meals`, javob, tahrir) — odam bo'yicha 10/daq; boshqa API — odam bo'yicha 120/daq. Oshsa 429 + `Retry-After`.
- **CORS:** faqat `lifelog.web.cors-allowed-origins` (vergul bilan) ro'yxati; `*` yo'q; `Authorization`, `Content-Type` sarlavhalari; credentials yo'q (cookie ishlatilmaydi).
- **Sarlavhalar:** `X-Content-Type-Options: nosniff`, `Cache-Control: no-store` auth javoblarida, `Referrer-Policy`.
- **Yuklash:** rasm fayllari — JPEG/PNG, har biri ≤ 10 MB, soni ≤ tarifdagi `maxPhotosPerMessage`; dekodlanmasa 400; saqlashda JPEG'ga o'tkaziladi (`ImageShrinker` mavjud).
- **Egalik:** barcha ovqat/vazn/rasm so'rovlari `AppUser` bo'yicha (mavjud `MealService.get(u, id)` egalikni tekshiradi); begona resurs → 404.

### 7.5 Xato formati

Debtly konverti: `{success:false, error:{status, code, message, path, fieldErrors[]}}` (`ErrorMessageException(code, status)` + bitta `GlobalExceptionHandler`; matnlar `messages_uz.properties` da). `code` — mashinaga o'qiladigan: `VALIDATION_FAILED` (+ `errors[{field,message}]`), `INVALID_CREDENTIALS`, `UNAUTHORIZED`, `ACCOUNT_BLOCKED`, `FORBIDDEN`, `NOT_FOUND`, `CONFLICT`, `EMAIL_TAKEN`, `TELEGRAM_ALREADY_REGISTERED`, `AI_LIMIT_USER`, `AI_LIMIT_POOL` (→ 429), `AI_NOT_CONFIGURED` (503), `AI_UNAVAILABLE` (502), `NOT_FOOD` (422), `MEAL_NOT_ACTIVE` (409), `RATE_LIMITED` (429), `STORAGE_ERROR` (502). Ichki xatoda stack trace va ichki sinf nomlari chiqmaydi. Bitta `@RestControllerAdvice` (faqat `controller/api` ga tegishli, Telegram webhook'ga ta'sir qilmaydi).

### 7.6 API (`/api/v1`) — hamma yo'llar JWT talab qiladi, aks holda aytilgan

**Ovqat**
- `POST /meals` — `multipart/form-data` (`photos` 1..N, `caption`) yoki `application/json` (`{text}`). Javob 201 `{meals: [MealDto]}` (matnli xabarda bir nechta ovqat vaqti aytilsa bir nechta; rasm bilan doim bitta — Telegramdagidek). Ovqat emas → 422 `NOT_FOOD`.
- `GET /meals/{id}` — `MealDto`.
- `POST /meals/{id}/answers` `{questionIndex, optionIndex}` yoki `{questionIndex, text}`; `POST /meals/{id}/questions/{index}/skip`.
- `PATCH /meals/{id}/items/{pos}` `{grams}` yoki `{name}` (nom o'zgarsa AI chaqiriladi); `POST /meals/{id}/items` `{text}` (AI); `DELETE /meals/{id}/items/{pos}`.
- `PATCH /meals/{id}` `{mealType}`; `POST /meals/{id}/confirm`; `POST /meals/{id}/cancel`.
- `GET /meals/{id}/photos` → `[{url, expiresAt}]` — R2 presigned URL (taxminan 10 daqiqa); baytlar API orqali o'tmaydi.
- `MealDto`: `id, status, mealType, eatenAt, localDate, inputType, items[{position,name,grams,gramsSource,kcal,protein,fat,carbs,confidence}], totals, questions[{index,itemIndex,type,text,options}], currentQuestionIndex, photoCount` [Builder: `Meal`/`MealItem` entity'laridan aniq maydonlar].

**Kunlar:** `GET /days/{date}` (`yyyy-MM-dd` yoki `today`) → `DaySummary` + `previousDate`/`nextDate`; `GET /days/week?end=` → 7 kun.

**Vazn:** `POST /weight` `{kg}` (25–300) → `WeightProgress`; `GET /weight?days=90`.

**Profil:** `GET /me/profile`; `PATCH /me/profile` (jins, yosh ≥ `norm.min-age`, bo'y, vazn, faollik, maqsad, qo'lda norma, vaqt zonasi, eslatma vaqti/yoqiq-o'chiq, `uiLanguage`) — `ProfileService` setterlari, tekshiruv qoidalari botdagi bilan bir xil [Builder: `ProfileStateHandler`/`NumberInput` dagi chegaralarni qayta ishlatish]; `GET /me/limits` → tarif, muddat, bugungi token sarfi, kunlik limit.

**Admin (`ROLE_ADMIN`):**
- `GET /admin/users?page&size`, `GET /admin/users/{id}`, `PATCH /admin/users/{id}/role`, `PUT /admin/users/{id}/limit` (`{tokens|null}`), `PUT /admin/users/{id}/plan` (`{code, expiresAt|null}` → `PlanService.assign`).
- `GET /admin/stats` (umumiy/odam/model/top foydalanuvchilar — `StatsService`), `GET /admin/people-counts`.
- `GET/PUT /admin/settings/free-pool` (`AppSettingService`; qiymat + bugungi sarf).
- AI: `GET /admin/ai` (`AiSettingsService.view`), `GET /admin/ai/providers`, `GET /admin/ai/providers/{p}/models?query&page` (`ModelCatalogService`), `PUT /admin/ai/candidate`, `POST /admin/ai/test-mode/start|stop`, `POST /admin/ai/activate`, `DELETE /admin/ai/candidate`, narx qo'lda belgilash (`PriceService`) [Builder: `ModelAdminCallbackHandler`/`ModelAdminFlow` dagi hamma amalni aks ettiradi; xatti-harakat va tekshiruvlar shu yerdan olinadi].

### 7.7 Yangi/yangilanadigan komponentlar (paketlar code-style bo'yicha)

- `controller/api/` — `AuthController`, `MeController`, `MealController`, `DayController`, `WeightController`, `AdminController`(lar), `ApiExceptionHandler`.
- `payload/api/` — so'rov/javob record'lari (DTO), `MealDto` va boshqalar.
- `config/security/` — `ApiSecurityConfig` (zanjir + CORS + JWT decoder/encoder), JWT→`AppUser` konverteri.
- `service/contract/` + `service/` — **`MealAiService`** (umumiy yadro, §6.2; Telegram servislari ham, web ham ishlatadi), `AuthService`, `RefreshTokenService`; `AttachmentService.storeUpload(AppUser, byte[])` (mavjud Telegram metodiga tegmasdan qo'shiladi), presigned URL uchun `AttachmentStorage` ga metod. Web controller'lar `MealService`, `MealAiService`, `DailySummaryService`, `ProfileService`, `WeightService`, `UserService` va admin servislarni **to'g'ridan-to'g'ri** chaqiradi; faqat entity → DTO o'girish (`MealDto` va b.) alohida mapper'da.
- `service/auth/` — `JwtIssuer`, `TelegramLoginVerifier`, `RateLimiter` (Redis).
- `entity/RefreshToken`, `repository/RefreshTokenRepository`; `AppUser` ga `email`, `passwordHash`, `emailVerified`.
- `config/properties/AppProp` — `lifelog.web.*` (`jwt-secret`, `access-ttl: 15m`, `refresh-ttl: 30d`, `cors-allowed-origins`, `rate-limit.*`).
- `docs/api.md` — frontend dasturchisi uchun shartnoma (endpoint, so'rov/javob, xato kodlari, auth oqimi). Hujjat debtly formatida `docs/api-documentation/controller/<Controller>.md`; springdoc (`@Operation`) Spring Boot 4.2 bilan mosligi tekshirilib qo'shiladi.

## 8. Tekshirish

Yangi test yo'q. Tekshiruv: `./mvnw -q test` (mavjud testlar yashil), va `curl` ssenariysi: register → login → `GET /me` → refresh (eski token qayta ishlatilsa 401) → profil to'ldirish → rasm yuborish → savolga javob → tahrir → confirm → `GET /days/today` → vazn → limit tugaganda 429 `AI_LIMIT_USER` → taqiqlangan odam tokeni 403 → noto'g'ri CORS origin rad etilishi → Telegram widget imzosi noto'g'ri bo'lsa 401 → botdagi odam bilan bir xil akkaunt ekanini tekshirish (bot orqali yozilgan ovqat web'da ko'rinadi).

## 9. Builder'ga qoldirilgan va qilingan qo'shimcha qarorlar

- Aniq DTO maydonlari, `docs/api.md` shakli, rate-limit sonlari, presigned URL muddati, springdoc'ning mosligi.
- Kod yozish qoidasi [Siz]: har implementer `ponytail` skill'i bilan yozadi; bir xil kod ikki joyda bo'lmaydi; tuzilishi aniq, maqsadli, o'qishga qulay.
- **[Claude] qarorlari:** access 15 daq / refresh 30 kun; `auth_date` 10 daq; BCrypt-12; rol har so'rovda bazadan; rasm faqat JPEG/PNG; bitta `family_id` bekor qilish usuli; `BLOCKED` ga 403 (401 emas), shunda frontend "akkaunt yopilgan" va "token eskirgan"ni farqlay oladi.
