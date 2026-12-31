- create - 2026.12.31 ✅ · front connect - ⬜

# AdminNotificationController

Base URL: `http://localhost:8080/api/v1/admin/notifications`
Manba: `src/main/java/org/platform/life_log/controller/api/AdminNotificationController.java`

E'lon va reklama yuborish. Faqat **ADMIN** roli; aks holda **403 FORBIDDEN**.

| Metod | Yo'l | Kim uchun | Vazifasi |
|-------|------|-----------|----------|
| GET | `/api/v1/admin/notifications/reach` | ADMIN | Nechta odam va qurilmaga borishini ko'rish (hech narsa yubormaydi) |
| POST | `/api/v1/admin/notifications/draft` | ADMIN | Matnni AI bilan tayyorlash (hech narsa yubormaydi) |
| POST | `/api/v1/admin/notifications` | ADMIN | E'lon yuborish |

Javob `ResponseDTO` ga o'ralgan: `{ "success": true, "data": ... }`. Xato formati va umumiy qoidalar — `AuthController.md`.

`audience`: `ME` — faqat o'zingizga (sinov), `ALL` — sayt yoki ilovaga kirgan hamma odamga. Faqat botdan foydalanadiganlarga bormaydi.

## 1. Reach

`GET /api/v1/admin/notifications/reach?audience=ALL` — `{ "users": 42, "devices": 30 }`. `users` — 🔔 ga yoziladigan odamlar, `devices` — push boradigan qurilmalar.

## 2. Send

`POST /api/v1/admin/notifications`

```json
{ "title": "Yangi versiya chiqdi 🎉", "body": "Ochib ko'ring, yangiliklar sizni kutyapti.", "link": "/today", "audience": "ME" }
```

- `title` 1..100, `body` 1..500 belgi. HTML ishlamaydi.
- `link` ixtiyoriy: sayt ichidagi sahifa, `/` bilan boshlanadi. Tashqi manzil — `400 VALIDATION_FAILED`.

Javob: `{ "users": 1, "devices": 2 }`. Push fonda ketadi. `ALL` ni qaytarib bo'lmaydi va u admin jurnaliga (`ANNOUNCEMENT_SENT`) yoziladi.

Front tartibi: xohlasa `/draft` bilan matn tayyorlash, keyin `ME` bilan sinash, keyin `reach?audience=ALL` sonini ko'rsatib tasdiq so'rash, keyin `ALL`. So'rov ketayotganda tugma o'chiq tursin: ikki marta bosilsa, xabar ikki marta boradi.

## 3. Draft

`POST /api/v1/admin/notifications/draft` — matnni tayyorlaydi, hech kimga yubormaydi va saqlamaydi.

```json
{ "title": "yangi yil", "body": "hammani tabriklash", "prompt": "Samimiy va qisqa qil, bitta emoji qo'sh" }
```

- `title` 100, `body` 500, `prompt` 1000 belgigacha; hammasi ixtiyoriy, lekin kamida bittasi to'ldirilgan bo'lsin, aks holda `400 VALIDATION_FAILED`.
- `prompt` bor — AI matn yozadi. `prompt` bo'sh — AI chaqirilmaydi, matn o'zi qaytadi.

Javob: `{ "title": "Yangi yil bilan! 🎄", "body": "...", "aiUsed": true }`.

Matn yoqmasa, qaytgan `title` va `body` ni yangi `prompt` bilan yana yuboring: server oldingi so'rovni eslamaydi.

Xatolar: `503 AI_NOT_CONFIGURED` — faol model tanlanmagan, `502 AI_UNAVAILABLE` — AI javob bermadi yoki javobi yaroqsiz. Xatoda formadagi matn saqlanib qolsin. Javob bir necha o'n soniya kechikishi mumkin: kutish belgisini ko'rsating va tugmani o'chirib turing.
