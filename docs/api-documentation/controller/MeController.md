- create - 2026.12.17 23:59:00 ✅ · front connect - ⬜

# MeController

Base URL: `http://localhost:8080/api/v1/me`
Manba: `src/main/java/org/platform/life_log/controller/api/MeController.java`

Joriy odam ma'lumoti va kirish usullarini boshqarish. Token kerak.

| Metod | Yo'l | Kim uchun | Vazifasi |
|-------|------|-----------|----------|
| GET | `/api/v1/me` | token | Akkaunt, tarif, bugungi sarf |
| POST | `/api/v1/me/credentials` | token | Telegram orqali kirgan odamga email+parol qo'shish (emailga kod ketadi) |
| POST | `/api/v1/me/credentials/verify` | token | Shu emailni kod bilan tasdiqlash |
| POST | `/api/v1/me/password` | token | Parolni almashtirish |

Javob `ResponseDTO` ga o'ralgan: `{ "success": true, "data": ... }`. Xato formati va umumiy qoidalar — `AuthController.md`.

`UserDTO.MeDTO`: `id`, `role` (`USER`/`ADMIN`), `firstName`, `email` (yo'q bo'lsa `null`), `telegramLinked`, `googleLinked`, `plan`, `planExpiresAt`, `dailyTokenLimit`, `usedToday`.

## 1. Me

`GET /api/v1/me`

```json
{ "success": true, "data": { "id": 1, "role": "USER", "firstName": "Ali", "email": "ali@example.com", "telegramLinked": false, "googleLinked": false, "plan": "FREE", "planExpiresAt": null, "dailyTokenLimit": 10000, "usedToday": 0 } }
```

## 2. Credentials

`POST /api/v1/me/credentials` — `email`, `password` (8–72). `409 CREDENTIALS_ALREADY_SET` — akkauntda email bor; `409 EMAIL_TAKEN` — email band; `429 RATE_LIMITED`; `502 MAIL_SEND_FAILED`; `503 MAIL_NOT_CONFIGURED`.

Javob: `{ "verificationRequired": true, "expiresIn": 300 }` — emailga kod va havola ketdi, email va parol tasdiqlangandan keyin saqlanadi. `verificationRequired: false` — email Google orqali allaqachon tasdiqlangan, parol darhol o'rnatildi. Kodni qayta yuborish uchun shu so'rovni takrorlang.

`POST /api/v1/me/credentials/verify` — `{ "code": "123456" }`. `400 VERIFICATION_CODE_INVALID` — kod noto'g'ri yoki eskirgan; `409 EMAIL_TAKEN` — shu orada email boshqa akkauntda band bo'lgan. Xatdagi havola ham ishlaydi (`/auth/verify-email/link`).

## 3. Change password

`POST /api/v1/me/password` — `currentPassword`, `newPassword` (8–72). Hamma seanslar (refresh tokenlar) bekor bo'ladi — qayta login kerak. `401 INVALID_CREDENTIALS` — joriy parol noto'g'ri.
