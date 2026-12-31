- create - 2026.12.17 23:59:00 ✅ · front connect - ⬜

# MeController

Base URL: `http://localhost:8080/api/v1/me`
Manba: `src/main/java/org/platform/life_log/controller/api/MeController.java`

Joriy odam ma'lumoti va kirish usullarini boshqarish. Token kerak.

| Metod | Yo'l | Kim uchun | Vazifasi |
|-------|------|-----------|----------|
| GET | `/api/v1/me` | token | Akkaunt, tarif, bugungi sarf |
| PUT | `/api/v1/me/push-token` | token | Shu qurilmaning bildirishnoma tokenini saqlash |
| DELETE | `/api/v1/me/push-token` | token | Shu qurilmada bildirishnomani o'chirish |
| POST | `/api/v1/me/credentials` | token | Telegram orqali kirgan odamga email+parol qo'shish (emailga kod ketadi) |
| POST | `/api/v1/me/credentials/verify` | token | Shu emailni kod bilan tasdiqlash |
| POST | `/api/v1/me/password` | token | Parolni almashtirish |

Javob `ResponseDTO` ga o'ralgan: `{ "success": true, "data": ... }`. Xato formati va umumiy qoidalar — `AuthController.md`.

`UserDTO.MeDTO`: `id`, `role` (`USER`/`ADMIN`), `firstName`, `email` (yo'q bo'lsa `null`), `telegramLinked`, `googleLinked`, `hasPassword` (parol o'rnatilganmi), `plan`, `planExpiresAt`, `dailyTokenLimit`, `usedToday`, `pushTokenRequired` (shu qurilma tokenini yuborsin, 4-bo'lim).

## 1. Me

`GET /api/v1/me`

```json
{ "success": true, "data": { "id": 1, "role": "USER", "firstName": "Ali", "email": "ali@example.com", "telegramLinked": false, "googleLinked": false, "hasPassword": true, "plan": "FREE", "planExpiresAt": null, "dailyTokenLimit": 10000, "usedToday": 0, "pushTokenRequired": true } }
```

## 2. Credentials

`POST /api/v1/me/credentials` — `email`, `password` (8–72). `409 CREDENTIALS_ALREADY_SET` — akkauntda email bor; `409 EMAIL_TAKEN` — email band; `429 RATE_LIMITED`; `502 MAIL_SEND_FAILED`; `503 MAIL_NOT_CONFIGURED`.

Javob: `{ "verificationRequired": true, "expiresIn": 300 }` — emailga kod ketdi, email va parol tasdiqlangandan keyin saqlanadi. `verificationRequired: false` — email Google orqali allaqachon tasdiqlangan, parol darhol o'rnatildi. Kodni qayta yuborish uchun shu so'rovni takrorlang.

`POST /api/v1/me/credentials/verify` — `{ "code": "123456" }`. `400 VERIFICATION_CODE_INVALID` — kod noto'g'ri yoki eskirgan; `409 EMAIL_TAKEN` — shu orada email boshqa akkauntda band bo'lgan.

## 3. Change password

`POST /api/v1/me/password` — `currentPassword`, `newPassword` (8–72). Hamma seanslar (refresh tokenlar) bekor bo'ladi — qayta login kerak. `401 INVALID_CREDENTIALS` — joriy parol noto'g'ri.

## 4. Push token

Qurilma — login seansi: server uni access tokendan taniydi, qurilma raqamini yuborish shart emas.

`GET /api/v1/me` dagi `pushTokenRequired: true` — shu qurilma tokeni saqlanmagan yoki 24 soatdan beri yangilanmagan. Ruxsat berilmagan qurilmada ham `true` keladi, front uni e'tiborsiz qoldiradi.

`PUT /api/v1/me/push-token` — `{ "token": "<Firebase tokeni>", "platform": "WEB" }` (`WEB` yoki `ANDROID`, token 512 belgigacha). Bir seansda bitta token: yangisi eskisini almashtiradi. Token boshqa odamda bo'lsa, shu odamga o'tadi. `401 UNAUTHORIZED` — seans yopilgan yoki access token eski: odatdagidek refresh qilib, qayta yuboring.

`DELETE /api/v1/me/push-token` — faqat shu qurilmada o'chiradi (token yo'q bo'lsa ham `200`).

Front qachon yuboradi:

1. Odam "Yoqish" ni bosib ruxsat berganda — darrov.
2. Ilova yoki sayt ochilganda: `pushTokenRequired: true` **va** ruxsat berilgan **va** odam shu qurilmada o'chirib qo'ymagan bo'lsa.
3. Firebase yangi token berganda.

O'chirilgandan keyin `pushTokenRequired` yana `true` bo'ladi, brauzer ruxsati esa turaveradi. Shuning uchun "o'chirilgan" belgisini front o'zida saqlasin.

Chiqish, hamma qurilmadan chiqish, parol almashtirish va bloklash tokenlarni o'zi o'chiradi.
