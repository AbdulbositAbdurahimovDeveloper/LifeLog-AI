- create - 2026.12.17 23:59:00 ✅ · front connect - ⬜

# AuthController

Base URL: `http://localhost:8080/api/v1/auth`
Manba: `src/main/java/org/platform/life_log/controller/api/AuthController.java`

Ro'yxatdan o'tish, kirish (email+parol yoki Telegram Login Widget), token yangilash va chiqish. Bir akkauntga ikkala usul ham ulanishi mumkin. Access token — JWT (15 daqiqa), refresh token — maxfiy tasodifiy qator (30 kun), har ishlatilganda almashadi.

| Metod | Yo'l | Kim uchun | Vazifasi |
|-------|------|-----------|----------|
| POST | `/api/v1/auth/register` | hamma | Email+parol bilan akkaunt ochish (FREE tarif, USER roli), emailga kod yuborish |
| POST | `/api/v1/auth/verify-email` | hamma | Emailni kod bilan tasdiqlash, token olish |
| POST | `/api/v1/auth/verify-email/link` | hamma | Havola tokeni bilan tasdiqlash (hozir ishlatilmaydi: xatda havola yo'q) |
| POST | `/api/v1/auth/verify-email/resend` | hamma | Yangi kod yuborish |
| POST | `/api/v1/auth/login` | hamma | Email+parol bilan kirish |
| POST | `/api/v1/auth/password/forgot` | hamma | Parolni tiklash kodini emailga yuborish |
| POST | `/api/v1/auth/password/reset` | hamma | Kod bilan yangi parol qo'yish, token olish |
| POST | `/api/v1/auth/telegram` | hamma | Telegram Login Widget orqali kirish (birinchi marta akkaunt ochiladi) |
| POST | `/api/v1/auth/telegram-webapp` | hamma | Telegram Mini App (`initData`) orqali kirish |
| POST | `/api/v1/auth/google` | hamma | Google ID token orqali kirish (birinchi marta akkaunt ochiladi) |
| POST | `/api/v1/auth/refresh` | hamma | Refresh tokenni yangisiga almashtirish |
| POST | `/api/v1/auth/logout` | hamma | Berilgan refresh token seansini bekor qilish |
| POST | `/api/v1/auth/logout-all` | token | Barcha seanslarni bekor qilish |
| POST | `/api/v1/auth/link-telegram` | token | Email akkauntga Telegram ulash |
| POST | `/api/v1/auth/link-google` | token | Akkauntga Google ulash |

Javob `ResponseDTO` ga o'ralgan: `{ "success": true, "data": ... }`. Xato formati va umumiy qoidalar — `AuthController.md`.

`AuthDTO.TokenDTO`: `accessToken`, `refreshToken`, `expiresIn` (soniya, access uchun).

## Umumiy qoidalar (barcha controller'lar uchun)

**Xato formati.** `{ "success": false, "error": { "status": 409, "code": "EMAIL_TAKEN", "message": "...", "path": "/api/v1/auth/register", "fieldErrors": [{ "field": "email", "message": "..." }] } }`. `fieldErrors` faqat `VALIDATION_FAILED` da. `message` o'zbek tilida; mijoz mantiq uchun `code` dan foydalanadi.

**Umumiy xato kodlari:** `VALIDATION_FAILED` 400, `REQUEST_INVALID` 400, `UNAUTHORIZED` 401, `ACCOUNT_BLOCKED` 403, `FORBIDDEN` 403 (admin bo'lmasa `/admin/**`), `RESOURCE_NOT_FOUND`/`NOT_FOUND` 404, `ILLEGAL_STATE` 409, `RATE_LIMITED` 429 (+ `Retry-After` sarlavhasi, soniya), `AI_LIMIT_USER`/`AI_LIMIT_POOL` 429, `INTERNAL_ERROR` 500.

**Token oqimi.** Har so'rovda `Authorization: Bearer <accessToken>`. Access eskirsa (401 `UNAUTHORIZED`) — `POST /auth/refresh` ni chaqirib yangi juftlikni oling va so'rovni qayta yuboring. Refresh ham 401 qaytarsa (eskirgan, bekor yoki **allaqachon ishlatilgan**) — qayta login. Eski refresh token ishlatilganidan keyin 30 soniya ichida qayta kelsa (ikki tab, yetib kelmagan javob), yana yangi juftlik beriladi. Keyinroq kelsa, bu o'g'irlik belgisi: shu seansning barcha tokenlari bekor bo'ladi. Refresh tokenni xavfsiz joyda saqlang (access — xotirada).

**Telegram Login Widget maydonlari.** Vidjet qaytargan obyektni o'zgartirmay yuboring: `id`, `first_name`, `last_name`, `username`, `photo_url`, `auth_date`, `hash` (camelCase nomlar ham qabul qilinadi). Server `hash` ni bot tokeni bilan tekshiradi; `auth_date` 10 daqiqadan eski bo'lmasligi kerak; bir xil `hash` ikki marta ishlamaydi (`INVALID_TELEGRAM_LOGIN` 401).

**Cheklovlar (Redis).** Ro'yxatdan o'tish — IP bo'yicha 1 soatda 5; login — email+IP bo'yicha 15 daqiqada 5 va IP bo'yicha 30; AI endpointlar — odam bo'yicha daqiqada 10; boshqa API — daqiqada 120. Tasdiqlash xati — bitta emailga 1 soatda 5, qayta yuborish IP bo'yicha 1 soatda 20; kod kiritish — IP bo'yicha 15 daqiqada 30. Parolni tiklash shu chegaralarni tasdiqlash bilan birga sarflaydi. Oshsa `429 RATE_LIMITED` va `Retry-After`.

**Sozlash (`.env`).** `WEB_JWT_SECRET` (kamida 32 bayt, majburiy), `WEB_ALLOWED_ORIGINS` (vergul bilan, CORS ruxsat etilgan frontend manzillari), `WEB_SWAGGER_ENABLED` (`true` bo'lsa `/api/swagger-ui.html`, `/api/docs`), `TELEGRAM_BOT_TOKEN` (Telegram kirish uchun), `GOOGLE_CLIENT_ID` (Google kirish uchun), `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `SMTP_FROM` (tasdiqlash xati), `WEB_APP_URL` (botdagi sayt tugmalari shu manzilga olib boradi).

## 1. Register

`POST /api/v1/auth/register`

| Maydon | Tip | Majburiy | Izoh |
|--------|-----|----------|------|
| `email` | string | ha | to'g'ri email, ko'pi bilan 254; kichik harfga o'tkaziladi |
| `password` | string | ha | 8–72 belgi |
| `firstName` | string | yo'q | ko'pi bilan 100 |

```bash
curl -X POST 'http://localhost:8080/api/v1/auth/register' -H 'Content-Type: application/json' \
  -d '{"email": "ali@example.com", "password": "password123", "firstName": "Ali"}'
```

```json
{ "success": true, "data": { "verificationRequired": true, "expiresIn": 300 } }
```

**Token qaytmaydi.** Emailga 6 xonali kod ketadi. U 5 daqiqa amal qiladi, bir marta ishlaydi. Email hali tasdiqlanmagan bo'lsa qayta register qilish mumkin: yangi kod ketadi. Parol birinchisi bilan bir xil bo'lsa saqlanadi; boshqa bo'lsa ikkala parol ham saqlanmaydi: kod bilan kiriladi, keyin parol `/auth/password/forgot` yoki `/me/credentials` orqali qo'yiladi.

| HTTP | `code` | Qachon |
|------|--------|--------|
| 400 | `VALIDATION_FAILED` | Email/parol noto'g'ri |
| 409 | `EMAIL_TAKEN` | Email tasdiqlangan akkauntniki yoki Telegram/Google ulangan akkauntda turibdi |
| 429 | `RATE_LIMITED` | IP yoki email bo'yicha limit |
| 502 | `MAIL_SEND_FAILED` | SMTP xatni qabul qilmadi; akkaunt ochilgan, `resend` yoki qayta register yetarli |
| 503 | `MAIL_NOT_CONFIGURED` | Serverda `SMTP_HOST` yoki `SMTP_FROM` yo'q |

### Emailni tasdiqlash

`POST /api/v1/auth/verify-email` — `{ "email": "ali@example.com", "code": "123456" }`.

**Hozir ishlatilmaydi:** xavfsizlik uchun havola xatdan olib tashlangan. `POST /api/v1/auth/verify-email/link` — `{ "token": "<havoladagi token>" }`. Havola: `<WEB_APP_URL>/verify-email?token=...`. Bu frontend sahifasi: tokenni o'qib shu endpointga POST yuboradi. GET endpoint ataylab yo'q, chunki pochta skanerlari havolani o'zi ochib tasdiqlab yuborishi mumkin.

Ikkalasining javobi — `AuthDTO.TokenDTO` (`accessToken`, `refreshToken`, `expiresIn`).

`POST /api/v1/auth/verify-email/resend` — `{ "email": "ali@example.com" }`. Eski kod ishlamay qoladi. Email topilmasa yoki allaqachon tasdiqlangan bo'lsa ham `200`.

| HTTP | `code` | Qachon |
|------|--------|--------|
| 400 | `VERIFICATION_CODE_INVALID` | Kod/havola noto'g'ri, eskirgan, ishlatilgan yoki 5 ta urinish tugagan |
| 403 | `ACCOUNT_BLOCKED` | Akkaunt bloklangan |
| 429 | `RATE_LIMITED` | Limit |

## 2. Login

`POST /api/v1/auth/login` — `email`, `password`. Javob — `AuthDTO.TokenDTO`.

Email yo'q yoki parol noto'g'ri bo'lsa **bir xil** javob: `401 INVALID_CREDENTIALS`. Bloklangan akkaunt — `403 ACCOUNT_BLOCKED`. Email tasdiqlanmagan — `403 EMAIL_NOT_VERIFIED`: `resend` ni chaqirib, kod sahifasini oching. Limit — `429 RATE_LIMITED`.

## 3. Telegram login

`POST /api/v1/auth/telegram` — vidjet obyekti. Javob — `AuthDTO.TokenDTO`.

| HTTP | `code` | Qachon |
|------|--------|--------|
| 401 | `INVALID_TELEGRAM_LOGIN` | Imzo noto'g'ri, eskirgan yoki qayta ishlatilgan |
| 403 | `ACCOUNT_BLOCKED` | Akkaunt bloklangan |
| 503 | `TELEGRAM_NOT_CONFIGURED` | Serverda bot tokeni yo'q |

Botda bor odam shu `id` bilan kirsa **o'sha akkaunt** ochiladi (bot ovqatlari ko'rinadi).

## 4. Refresh

`POST /api/v1/auth/refresh` — `{ "refreshToken": "<token>" }`. Yangi `accessToken` va **yangi** `refreshToken` qaytadi, darrov yangisini saqlang: eskisi 30 soniyadan keyin ishlamaydi. `401 UNAUTHORIZED` — yaroqsiz, eskirgan, bekor yoki 30 soniyadan keyin qayta ishlatilgan token.

## 5. Logout

`POST /api/v1/auth/logout` — `{ "refreshToken": "<token>" }`. Seans bekor bo'ladi (token noma'lum bo'lsa ham `200`). `POST /api/v1/auth/logout-all` — token egasining hamma seansi.

## 6. Link Telegram

`POST /api/v1/auth/link-telegram` (token kerak) — vidjet obyekti.

| HTTP | `code` | Qachon |
|------|--------|--------|
| 401 | `INVALID_TELEGRAM_LOGIN` | Imzo yaroqsiz |
| 409 | `TELEGRAM_ALREADY_LINKED` | Akkauntga Telegram allaqachon ulangan |
| 409 | `TELEGRAM_ALREADY_REGISTERED` | Bu Telegram'ning o'z akkaunti bor — akkauntlar **birlashtirilmaydi** |

## 7. Google login

`POST /api/v1/auth/google` — `{ "idToken": "<Google ID token>" }`. Javob — `AuthDTO.TokenDTO`. Server imzo, `aud`, `iss`, `exp` va `email_verified` ni tekshiradi. Tartib: `google_id` bo'yicha → tasdiqlangan email bo'yicha (Google ulanadi; akkaunt emaili tasdiqlanmagan bo'lsa eski **parol o'chiriladi** va barcha seanslar bekor qilinadi; bunday akkauntga Telegram yoki boshqa Google ulangan bo'lsa u **birlashtirilmaydi**: undan email va parol olinadi) → yangi USER/FREE akkaunt (parolsiz).

| HTTP | `code` | Qachon |
|------|--------|--------|
| 401 | `INVALID_GOOGLE_LOGIN` | Token yaroqsiz, eskirgan, `aud`/`iss` noto'g'ri yoki email tasdiqlanmagan |
| 403 | `ACCOUNT_BLOCKED` | Akkaunt bloklangan |
| 409 | `GOOGLE_ALREADY_REGISTERED` | Parallel so'rov tufayli akkaunt to'qnashuvi |
| 429 | `RATE_LIMITED` | Limit |
| 503 | `GOOGLE_NOT_CONFIGURED` | Serverda `GOOGLE_CLIENT_ID` yo'q |

## 8. Link Google

`POST /api/v1/auth/link-google` (token kerak) — `{ "idToken": "..." }`. Muvaffaqiyatda `200`, `data: null`.

| HTTP | `code` | Qachon |
|------|--------|--------|
| 401 | `INVALID_GOOGLE_LOGIN` | Token yaroqsiz |
| 409 | `GOOGLE_ALREADY_LINKED` | Akkauntga Google allaqachon ulangan |
| 409 | `GOOGLE_ALREADY_REGISTERED` | Bu Google'ning o'z akkaunti bor — birlashtirilmaydi |

## 9. Telegram Mini App login

`POST /api/v1/auth/telegram-webapp` — `{ "initData": "<window.Telegram.WebApp.initData, xom qator>" }`. Javob — `AuthDTO.TokenDTO`. Imzo Login Widget'dan farqli (kalit `HMAC("WebAppData", botToken)`), `auth_date` 24 soatgacha amal qiladi. `user.id` bo'yicha akkaunt topiladi yoki yangi USER/FREE akkaunt ochiladi.

| HTTP | `code` | Qachon |
|------|--------|--------|
| 401 | `INVALID_TELEGRAM_LOGIN` | Imzo noto'g'ri, `auth_date` eskirgan yoki `user` yo'q |
| 403 | `ACCOUNT_BLOCKED` | Akkaunt bloklangan |
| 429 | `RATE_LIMITED` | Limit |
| 503 | `TELEGRAM_NOT_CONFIGURED` | Serverda bot tokeni yo'q |

`TELEGRAM_BOT_TOKEN` Mini App ochilgan bot tokeni bo'lishi shart.

## 10. Parolni unutdim

Sayt oqimi: email so'raladi → `forgot` → kod va yangi parol so'raladi → `reset` → foydalanuvchi kirgan bo'ladi.

### 10.1. Kod yuborish

`POST /api/v1/auth/password/forgot` (token kerak emas) — `{ "email": "ali@example.com" }`.

| Maydon | Tip | Majburiy | Izoh |
|--------|-----|----------|------|
| `email` | string | ha | to'g'ri email, ko'pi bilan 254; kichik harfga o'tkaziladi |

```json
{ "success": true, "data": { "expiresIn": 300 } }
```

Javob akkaunt bor-yo'qligidan qat'i nazar bir xil. Xat fonda ketadi, shuning uchun SMTP xatosi ham javobda ko'rinmaydi. Qayta yuborish ham shu endpoint: yangi kod ketadi, eskisi ishlamay qoladi.

| HTTP | `code` | Qachon |
|------|--------|--------|
| 400 | `VALIDATION_FAILED` | Email bo'sh yoki noto'g'ri (`fieldErrors`) |
| 400 | `REQUEST_INVALID` | JSON buzilgan |
| 429 | `RATE_LIMITED` | Bitta emailga 1 soatda 5, IP bo'yicha 1 soatda 20; `Retry-After` |
| 503 | `MAIL_NOT_CONFIGURED` | Serverda `SMTP_HOST` yoki `SMTP_FROM` yo'q |
| 500 | `INTERNAL_ERROR` | Kutilmagan xato |

### 10.2. Yangi parol qo'yish

`POST /api/v1/auth/password/reset` (token kerak emas).

| Maydon | Tip | Majburiy | Izoh |
|--------|-----|----------|------|
| `email` | string | ha | kod so'ralgan email |
| `code` | string | ha | xatdagi 6 xonali kod |
| `newPassword` | string | ha | 8–72 belgi |

```json
{ "email": "ali@example.com", "code": "123456", "newPassword": "new-password-1" }
```

```json
{ "success": true, "data": { "accessToken": "...", "refreshToken": "...", "expiresIn": 900 } }
```

Parol almashadi, email tasdiqlangan bo'ladi, eski refresh tokenlarning hammasi bekor bo'ladi (eski access token 15 daqiqagacha ishlashi mumkin). Paroli yo'q akkaunt (masalan, faqat Google) ham shu yo'l bilan parol qo'yadi. Kod 5 daqiqa amal qiladi, 5 ta urinish, bir marta ishlaydi; emailni tasdiqlash kodi bu yerda ishlamaydi va aksincha.

| HTTP | `code` | Qachon |
|------|--------|--------|
| 400 | `VALIDATION_FAILED` | Maydon bo'sh yoki parol 8–72 belgi emas (`fieldErrors`) |
| 400 | `REQUEST_INVALID` | JSON buzilgan yoki parol 72 baytdan uzun (kirill harfi, emoji) |
| 400 | `RESET_CODE_INVALID` | Kod noto'g'ri, eskirgan, ishlatilgan, almashtirilgan, urinishlar tugagan yoki bunday akkaunt yo'q |
| 403 | `ACCOUNT_BLOCKED` | Kod to'g'ri, lekin akkaunt bloklangan; parol o'zgarmaydi |
| 429 | `RATE_LIMITED` | IP bo'yicha 15 daqiqada 30; `Retry-After` |
| 500 | `INTERNAL_ERROR` | Kutilmagan xato |

O'chirilgan akkaunt uchun `forgot` xat yubormaydi, `reset` esa `RESET_CODE_INVALID` qaytaradi (login'dagi kabi, mavjud emasdek).
