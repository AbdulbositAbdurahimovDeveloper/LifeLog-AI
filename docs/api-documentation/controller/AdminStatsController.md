- create - 2026.12.17 23:59:00 ✅ · front connect - ⬜

# AdminStatsController

Base URL: `http://localhost:8080/api/v1/admin`
Manba: `src/main/java/org/platform/life_log/controller/api/AdminStatsController.java`

Faqat **ADMIN** roli; aks holda **403 FORBIDDEN**. Telegram ID'siz (faqat email) admin ham ishlaydi. Statistika va bepul umumiy chegara.

| Metod | Yo'l | Kim uchun | Vazifasi |
|-------|------|-----------|----------|
| GET | `/api/v1/admin/stats` | ADMIN | AI sarfi: bugun, kecha, oy, o'tgan oy, jami, top odamlar, modellar |
| GET | `/api/v1/admin/stats/daily` | ADMIN | Kunma-kun AI sarfi (grafik uchun) |
| GET | `/api/v1/admin/people-counts` | ADMIN | Odamlar soni |
| GET | `/api/v1/admin/settings/free-pool` | ADMIN | FREE tarif umumiy kunlik chegarasi |
| PUT | `/api/v1/admin/settings/free-pool` | ADMIN | Chegarani o'zgartirish |

Javob `ResponseDTO` ga o'ralgan: `{ "success": true, "data": ... }`. Xato formati va umumiy qoidalar — `AuthController.md`.

`UsageSummary`: `requests`, `inputTokens`, `outputTokens`, `costUsd` (narx noma'lum bo'lsa `null`).

## 1. Stats

`GET /api/v1/admin/stats` → `{ "today", "yesterday", "month", "lastMonth", "lastMonthToDate", "total": UsageSummary, "topUsers": [{ "userId", "firstName", "username", "usage" }], "perModel": { "openai/gpt-x": UsageSummary } }`. Sanalar adminning vaqt zonasida; top — joriy oy, 20 tagacha, xarajat kamayish tartibida.

Taqqoslash uchun: `yesterday` — kecha; `lastMonth` — o'tgan to'liq oy; `lastMonthToDate` — o'tgan oyning 1-kunidan bugungi kun raqamigacha (masalan bugun 20-dekabr bo'lsa, 1–20-noyabr; o'tgan oy qisqaroq bo'lsa, uning oxirigacha). Eski maydonlar o'zgarmagan.

## 1a. Daily stats

`GET /api/v1/admin/stats/daily?from=2026-12-14&to=2026-12-20` → `DailyStat[]`, sanalar o'sish tartibida, har kunga bitta element.

| Parametr | Standart | Izoh |
|----------|----------|------|
| `from` | `to` dan 6 kun oldin | `YYYY-MM-DD`, shu kun ham kiradi |
| `to` | bugun (adminning vaqt zonasida) | `YYYY-MM-DD`, shu kun ham kiradi |

Ikkalasi ham berilmasa — oxirgi 7 kun (bugun bilan). Ma'lumoti bo'lmagan kunlar **nol bilan** qaytadi. `from > to` yoki oraliq 366 kundan katta bo'lsa — **400 `VALIDATION_FAILED`**; sana noto'g'ri formatda bo'lsa — **400 `REQUEST_INVALID`**.

`DailyStat`: `date`, `requests`, `inputTokens`, `outputTokens`, `costUsd` (narx noma'lum yoki so'rov yo'q bo'lsa `null`), `activeUsers` (shu kuni kamida bitta AI so'rov yuborgan odamlar), `newUsers` (shu kuni ro'yxatdan o'tganlar).

## 2. People counts

`GET /api/v1/admin/people-counts` → `{ "total", "admins", "users", "blocked", "activeToday", "newThisWeek" }`.

## 3. Free pool

`GET /api/v1/admin/settings/free-pool` → `{ "tokens": 100000, "usedToday": 1234 }`. `PUT` — `{ "tokens": 150000 }` (0..9 999 999 999), javob `GET` bilan bir xil; yangi qiymat botdagi admin menyusida ham ko'rinadi.

## Namunalar

`GET /api/v1/admin/people-counts`:

```json
{ "success": true, "data": { "total": 2, "admins": 1, "users": 0, "blocked": 1, "activeToday": 0, "newThisWeek": 2 } }
```

`GET /api/v1/admin/stats/daily?from=2026-12-19&to=2026-12-20`:

```json
{ "success": true, "data": [
  { "date": "2026-12-19", "requests": 12, "inputTokens": 9000, "outputTokens": 1500, "costUsd": 0.0123, "activeUsers": 4, "newUsers": 1 },
  { "date": "2026-12-20", "requests": 0, "inputTokens": 0, "outputTokens": 0, "costUsd": null, "activeUsers": 0, "newUsers": 0 }
] }
```

`GET /api/v1/admin/stats`:

```json
{ "success": true, "data": {
  "today": { "requests": 12, "inputTokens": 9000, "outputTokens": 1500, "costUsd": 0.0123 },
  "yesterday": { "requests": 20, "inputTokens": 15000, "outputTokens": 2500, "costUsd": 0.02 },
  "lastMonth": { "requests": 300, "inputTokens": 200000, "outputTokens": 30000, "costUsd": 0.4 },
  "lastMonthToDate": { "requests": 190, "inputTokens": 130000, "outputTokens": 20000, "costUsd": 0.26 },
  "month": { "requests": 210, "inputTokens": 150000, "outputTokens": 26000, "costUsd": 0.31 },
  "total": { "requests": 210, "inputTokens": 150000, "outputTokens": 26000, "costUsd": 0.31 },
  "topUsers": [{ "userId": 7, "firstName": "Ali", "username": "ali", "usage": { "requests": 40, "inputTokens": 30000, "outputTokens": 5000, "costUsd": 0.05 } }],
  "perModel": { "openai/gpt-x": { "requests": 210, "inputTokens": 150000, "outputTokens": 26000, "costUsd": 0.31 } } } }
```

`GET /api/v1/admin/settings/free-pool`: `{ "success": true, "data": { "tokens": 123456, "usedToday": 0 } }`.
