- create - 2026.12.17 23:59:00 ✅ · front connect - ⬜

# AuthController

Base URL: `http://localhost:8080/api/v1/auth`
Manba: `src/main/java/org/platform/life_log/controller/api/AuthController.java`

Ro'yxatdan o'tish, kirish (email+parol yoki Telegram Login Widget), token yangilash va chiqish. Bir akkauntga ikkala usul ham ulanishi mumkin. Access token — JWT (15 daqiqa), refresh token — maxfiy tasodifiy qator (30 kun), har ishlatilganda almashadi.

| Metod | Yo'l | Kim uchun | Vazifasi |
|-------|------|-----------|----------|
| POST | `/api/v1/auth/register` | hamma | Email+parol bilan akkaunt ochish (FREE tarif, USER roli) |
| POST | `/api/v1/auth/login` | hamma | Email+parol bilan kirish |
| POST | `/api/v1/auth/telegram` | hamma | Telegram Login Widget orqali kirish (birinchi marta akkaunt ochiladi) |
| POST | `/api/v1/auth/refresh` | hamma | Refresh tokenni yangisiga almashtirish |
| POST | `/api/v1/auth/logout` | hamma | Berilgan refresh token seansini bekor qilish |
| POST | `/api/v1/auth/logout-all` | token | Barcha seanslarni bekor qilish |
| POST | `/api/v1/auth/link-telegram` | token | Email akkauntga Telegram ulash |

Javob `ResponseDTO` ga o'ralgan: `{ "success": true, "data": ... }`. Xato formati va umumiy qoidalar — `AuthController.md`.

`AuthDTO.TokenDTO`: `accessToken`, `refreshToken`, `expiresIn` (soniya, access uchun).

## Umumiy qoidalar (barcha controller'lar uchun)

**Xato formati.** `{ "success": false, "error": { "status": 409, "code": "EMAIL_TAKEN", "message": "...", "path": "/api/v1/auth/register", "fieldErrors": [{ "field": "email", "message": "..." }] } }`. `fieldErrors` faqat `VALIDATION_FAILED` da. `message` o'zbek tilida; mijoz mantiq uchun `code` dan foydalanadi.

**Umumiy xato kodlari:** `VALIDATION_FAILED` 400, `REQUEST_INVALID` 400, `UNAUTHORIZED` 401, `ACCOUNT_BLOCKED` 403, `FORBIDDEN` 403 (admin bo'lmasa `/admin/**`), `RESOURCE_NOT_FOUND`/`NOT_FOUND` 404, `ILLEGAL_STATE` 409, `RATE_LIMITED` 429 (+ `Retry-After` sarlavhasi, soniya), `AI_LIMIT_USER`/`AI_LIMIT_POOL` 429, `INTERNAL_ERROR` 500.

**Token oqimi.** Har so'rovda `Authorization: Bearer <accessToken>`. Access eskirsa (401 `UNAUTHORIZED`) — `POST /auth/refresh` ni chaqirib yangi juftlikni oling va so'rovni qayta yuboring. Refresh ham 401 qaytarsa (eskirgan, bekor yoki **allaqachon ishlatilgan**) — qayta login. Eski refresh tokenni qayta ishlatish o'g'irlik belgisi: shu seansning barcha tokenlari bekor bo'ladi. Refresh tokenni xavfsiz joyda saqlang (access — xotirada).

**Telegram Login Widget maydonlari.** Vidjet qaytargan obyektni o'zgartirmay yuboring: `id`, `first_name`, `last_name`, `username`, `photo_url`, `auth_date`, `hash` (camelCase nomlar ham qabul qilinadi). Server `hash` ni bot tokeni bilan tekshiradi; `auth_date` 10 daqiqadan eski bo'lmasligi kerak; bir xil `hash` ikki marta ishlamaydi (`INVALID_TELEGRAM_LOGIN` 401).

**Cheklovlar (Redis).** Ro'yxatdan o'tish — IP bo'yicha 1 soatda 5; login — email+IP bo'yicha 15 daqiqada 5 va IP bo'yicha 30; AI endpointlar — odam bo'yicha daqiqada 10; boshqa API — daqiqada 120. Oshsa `429 RATE_LIMITED` va `Retry-After`.

**Sozlash (`.env`).** `WEB_JWT_SECRET` (kamida 32 bayt, majburiy), `WEB_ALLOWED_ORIGINS` (vergul bilan, CORS ruxsat etilgan frontend manzillari), `WEB_SWAGGER_ENABLED` (`true` bo'lsa `/api/swagger-ui.html`, `/api/docs`), `TELEGRAM_BOT_TOKEN` (Telegram kirish uchun).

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
{ "success": true, "data": { "accessToken": "<jwt>", "refreshToken": "<token>", "expiresIn": 900 } }
```

| HTTP | `code` | Qachon |
|------|--------|--------|
| 400 | `VALIDATION_FAILED` | Email/parol noto'g'ri |
| 409 | `EMAIL_TAKEN` | Email band (katta-kichik harfga qaramaydi) |
| 429 | `RATE_LIMITED` | IP bo'yicha limit |

## 2. Login

`POST /api/v1/auth/login` — `email`, `password`. Javob register bilan bir xil.

Email yo'q yoki parol noto'g'ri bo'lsa **bir xil** javob: `401 INVALID_CREDENTIALS`. Bloklangan akkaunt — `403 ACCOUNT_BLOCKED`. Limit — `429 RATE_LIMITED`.

## 3. Telegram login

`POST /api/v1/auth/telegram` — vidjet obyekti. Javob register bilan bir xil.

| HTTP | `code` | Qachon |
|------|--------|--------|
| 401 | `INVALID_TELEGRAM_LOGIN` | Imzo noto'g'ri, eskirgan yoki qayta ishlatilgan |
| 403 | `ACCOUNT_BLOCKED` | Akkaunt bloklangan |
| 503 | `TELEGRAM_NOT_CONFIGURED` | Serverda bot tokeni yo'q |

Botda bor odam shu `id` bilan kirsa **o'sha akkaunt** ochiladi (bot ovqatlari ko'rinadi).

## 4. Refresh

`POST /api/v1/auth/refresh` — `{ "refreshToken": "<token>" }`. Yangi `accessToken` va **yangi** `refreshToken` qaytadi; eskisi endi ishlamaydi. `401 UNAUTHORIZED` — yaroqsiz, eskirgan yoki qayta ishlatilgan token.

## 5. Logout

`POST /api/v1/auth/logout` — `{ "refreshToken": "<token>" }`. Seans bekor bo'ladi (token noma'lum bo'lsa ham `200`). `POST /api/v1/auth/logout-all` — token egasining hamma seansi.

## 6. Link Telegram

`POST /api/v1/auth/link-telegram` (token kerak) — vidjet obyekti.

| HTTP | `code` | Qachon |
|------|--------|--------|
| 401 | `INVALID_TELEGRAM_LOGIN` | Imzo yaroqsiz |
| 409 | `TELEGRAM_ALREADY_LINKED` | Akkauntga Telegram allaqachon ulangan |
| 409 | `TELEGRAM_ALREADY_REGISTERED` | Bu Telegram'ning o'z akkaunti bor — akkauntlar **birlashtirilmaydi** |
