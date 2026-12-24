- create - 2026.12.17 23:59:00 ✅ · front connect - ⬜

# MealController

Base URL: `http://localhost:8080/api/v1/meals`
Manba: `src/main/java/org/platform/life_log/controller/api/MealController.java`

Botdagi ovqat oqimining web varianti: rasm/matn → AI tahlil → savollar → tahrir → tasdiqlash. Bot va web **bir xil** ovqatlar bilan ishlaydi. Faqat o'z ovqatlari; begona yoki yo'q id — `404 MEAL_NOT_FOUND`. Taom `position` 1 dan boshlanadi.

| Metod | Yo'l | Kim uchun | Vazifasi |
|-------|------|-----------|----------|
| POST | `/api/v1/meals (multipart)` | token | Rasm(lar)dan qoralama ovqat(lar) (AI) |
| POST | `/api/v1/meals (json)` | token | Matndan qoralama ovqat(lar) (AI) |
| GET | `/api/v1/meals/{id}` | token | Ovqat va joriy savol |
| POST | `/api/v1/meals/{id}/answers` | token | Savolga javob (AI) |
| POST | `/api/v1/meals/{id}/questions/{key}/skip` | token | Savolni o'tkazib yuborish |
| PATCH | `/api/v1/meals/{id}/items/{position}` | token | Taom grammi yoki nomini tuzatish (nom — AI) |
| POST | `/api/v1/meals/{id}/items` | token | Ovqatga taom qo'shish (AI) |
| DELETE | `/api/v1/meals/{id}/items/{position}` | token | Taomni o'chirish |
| PATCH | `/api/v1/meals/{id}` | token | Ovqat turini o'zgartirish |
| POST | `/api/v1/meals/{id}/confirm` | token | Tasdiqlash (kunga qo'shiladi) |
| POST | `/api/v1/meals/{id}/cancel` | token | Qoralamani bekor qilish yoki saqlangan ovqatni o'chirish |
| GET | `/api/v1/meals/{id}/photos` | token | Rasmlarning vaqtinchalik havolalari |

Javob `ResponseDTO` ga o'ralgan: `{ "success": true, "data": ... }`. Xato formati va umumiy qoidalar — `AuthController.md`.

`MealDTO.ResponseDTO`: `id`, `status` (`DRAFT`/`SAVED`/`CANCELLED`/`DELETED`), `mealType` (`BREAKFAST`/`LUNCH`/`DINNER`/`SNACK`), `inputType`, `eatenAt`, `localDate`, `items[]`, `totals {kcal, protein, fat, carbs}`, `currentQuestion` (yo'q bo'lsa `null`).
`ItemDTO`: `position`, `name`, `grams`, `gramsSource`, `kcal`, `kcalPer100`, `proteinPer100`, `fatPer100`, `carbsPer100`, `confidence`, `userCorrected`. `QuestionDTO`: `key`, `itemIndex` (0 dan), `type` (`GRAMS`/`CHOICE`/`TEXT`), `text`, `options[]`, `optionLabels[]` (tugma yozuvi, `options` bilan bir xil tartibda).

Savol ishonchi (`confidence`) 80% dan past taom haqida beriladi, ko'pi bilan 3 ta; `skip` ham sanaladi. Taom qo'shilsa yoki nomi o'zgarsa hisob noldan boshlanadi.

**AI endpointlar** (`create`, `answers`, `PATCH item`, `POST items`) daqiqada 10 ta; kunlik token limiti tugasa `429 AI_LIMIT_USER` (yoki bepul umumiy chegara — `AI_LIMIT_POOL`). Ovqat emas — `422 NOT_FOOD`. AI sozlanmagan — `503 AI_NOT_CONFIGURED`, AI ishlamayapti — `502 AI_UNAVAILABLE`. Qoralama muddati o'tsa yoki ovqat yakunlangan bo'lsa — `409 MEAL_NOT_ACTIVE`.

## 1. Create from photos

`POST /api/v1/meals` — `multipart/form-data`: `photos` (1..N, JPEG yoki PNG, har biri ≤ 10 MB; N — tarifdagi chegara), `caption` (ixtiyoriy). Sarf limiti tugagan bo'lsa rasm saqlanmaydi. Javob — qoralamalar massivi (izohda bir necha ovqat vaqti bo'lsa bir nechta).

```bash
curl -X POST 'http://localhost:8080/api/v1/meals' -H 'Authorization: Bearer <access_token>' \
  -F 'photos=@plov.jpg' -F 'caption=tushlik'
```

| HTTP | `code` | Qachon |
|------|--------|--------|
| 400 | `TOO_MANY_PHOTOS` / `REQUEST_INVALID` | Rasm soni tarifdan ko'p; rasm ochilmaydi |
| 413 | `PAYLOAD_TOO_LARGE` | Fayl juda katta |
| 415 | `UNSUPPORTED_IMAGE` | JPEG/PNG emas |
| 422 | `NOT_FOOD` | Ovqat topilmadi |

## 2. Create from text

`POST /api/v1/meals` — `application/json`: `{ "text": "2 ta olma va choy" }` (≤ 1000). Javob yuqoridagidek.

## 3. Get

`GET /api/v1/meals/{id}` — `ResponseDTO`. Javob namunasi:

```json
{ "success": true, "data": { "id": 42, "status": "DRAFT", "mealType": "LUNCH", "inputType": "TEXT", "eatenAt": "2026-12-17T09:00:00Z", "localDate": "2026-12-17",
  "items": [{ "position": 1, "name": "olma", "grams": 150, "gramsSource": "ESTIMATED", "kcal": 150, "kcalPer100": 100, "proteinPer100": 5, "fatPer100": 3, "carbsPer100": 20, "confidence": 56, "userCorrected": false }],
  "totals": { "kcal": 150, "protein": 8, "fat": 5, "carbs": 30 },
  "currentQuestion": { "key": 100, "itemIndex": 0, "type": "GRAMS", "text": "Olma qancha edi?", "options": ["100", "150", "200"],
    "optionLabels": ["Kichik · 100 g", "O'rtacha · 150 g", "Katta · 200 g"] } } }
```

## 4. Answer

`POST /api/v1/meals/{id}/answers` — `questionKey` (`currentQuestion.key`), va `optionIndex` (variant tartibi, 0 dan) **yoki** `text`. `GRAMS` savolida gramm to'g'ridan-to'g'ri qo'llanadi. `409 MEAL_NOT_ACTIVE` — kalit eskirgan; `400 INVALID_ANSWER` — javob yaroqsiz. Javob — yangilangan ovqat (keyingi savol `currentQuestion` da).

## 5. Skip

`POST /api/v1/meals/{id}/questions/{key}/skip` — savolni javobsiz o'tkazadi; javob — yangilangan ovqat.

## 6. Correct item

`PATCH /api/v1/meals/{id}/items/{position}` — `{ "grams": 250 }` (1..5000) **yoki** `{ "name": "banan" }`; ikkalasi birga yoki hech biri bo'lsa `400`. Yo'q `position` — `400 REQUEST_INVALID`. Nom o'zgarsa savollar yangilanadi: `currentQuestion` ni qayta chizing.

## 7. Add items / delete item

`POST /api/v1/meals/{id}/items` — `{ "text": "yana bir banan" }` (≤ 500); topilmasa `422 NOT_FOOD`. `DELETE /api/v1/meals/{id}/items/{position}` — qolgan taomlar qayta raqamlanadi, o'chirilgan taomning savollari ketadi. Oxirgi taom o'chirilmaydi: `409 MEAL_LAST_ITEM`, butun ovqat uchun `POST /meals/{id}/cancel`. Ikkalasida ham javobdagi `currentQuestion` yangi bo'lishi mumkin. Qo'shish yoki nom o'zgartirish paytida ro'yxat boshqa joydan o'zgarsa — `409 MEAL_NOT_ACTIVE`.

## 8. Meal type

`PATCH /api/v1/meals/{id}` — `{ "mealType": "LUNCH" }`.

## 9. Confirm / cancel

`POST /api/v1/meals/{id}/confirm` — qoralama saqlanadi va kun jamiga qo'shiladi. `POST /api/v1/meals/{id}/cancel` — qoralama bekor qilinadi (`CANCELLED`), saqlangan ovqat tarix va kun jamidan o'chiriladi (`DELETED`); takror yuborilsa ham `200`. Qaytarish yo'q, shuning uchun saqlangan ovqatda foydalanuvchidan tasdiq so'rang. Holat mos kelmasa `409 MEAL_NOT_ACTIVE`.

## 10. Photos

`GET /api/v1/meals/{id}/photos` — `[{ "url": "https://...", "expiresAt": "..." }]`; havola 10 daqiqa amal qiladi, bucket ommaviy emas. `502 STORAGE_ERROR` — saqlash xatosi.

## Namunalar

**Javobda savol yo'q, ovqat tasdiqlangan** (`POST /meals/42/confirm`):

```json
{ "success": true, "data": { "id": 42, "status": "SAVED", "mealType": "LUNCH", "inputType": "TEXT", "eatenAt": "2026-12-17T09:00:00Z", "localDate": "2026-12-17",
  "items": [{ "position": 1, "name": "banan", "grams": 250, "gramsSource": "USER", "kcal": 250, "kcalPer100": 100, "proteinPer100": 5, "fatPer100": 3, "carbsPer100": 20, "confidence": 80, "userCorrected": true }],
  "totals": { "kcal": 250, "protein": 13, "fat": 8, "carbs": 50 }, "currentQuestion": null } }
```

**Rasm havolalari** (`GET /meals/42/photos`):

```json
{ "success": true, "data": [{ "url": "https://<bucket-host>/users-1-2026-12-17-1766000000000.jpg?X-Amz-Signature=...", "expiresAt": "2026-12-17T16:34:12Z" }] }
```

**AI limiti tugagan** (`429`):

```json
{ "success": false, "error": { "status": 429, "code": "AI_LIMIT_USER", "message": "Bugungi AI limitingiz tugadi.", "path": "/api/v1/meals" } }
```

## Frontend uchun tavsiya etilgan oqim

1. `POST /meals` (rasm yoki matn) → qoralama(lar) qaytadi. Har bir qoralama uchun 2-6 bandlarni takrorlang.
2. `currentQuestion` `null` bo'lmasa — foydalanuvchiga ko'rsating: `type=GRAMS|CHOICE` da `optionLabels` tugmalar (javobda shu tartibdagi `optionIndex`), `TEXT` da erkin matn; "Bilmayman" (`/skip`) hamma savolda. Javobni `POST /answers` ga `questionKey` bilan yuboring. Javobda keyingi savol keladi.
3. Savol qolmagach (`currentQuestion: null`) — taomlar ro'yxatini `items` dan chizing; foydalanuvchi grammni (`PATCH /items/{position}`), nomni, turini o'zgartirishi yoki taom qo'shishi/o'chirishi mumkin. Tahrirdan keyin yangi savol kelishi mumkin (2-bandga qayting). Har amal javobida to'liq yangi ovqat qaytadi — holatni shu javob bilan almashtiring.
4. `POST /confirm` — ovqat `SAVED` bo'ladi va kunga qo'shiladi. `DRAFT` ni 24 soat ichida tasdiqlamasangiz muddati o'tadi (`409 MEAL_NOT_ACTIVE`).
5. `409 MEAL_NOT_ACTIVE` kelsa — ovqatni `GET /meals/{id}` bilan qayta yuklang.
6. Bot va web bir xil ovqatlarni ko'radi: botda yozilgan ovqatning `id` si bilan ham `GET /meals/{id}` ishlaydi (Telegram orqali kirgan akkauntda).
