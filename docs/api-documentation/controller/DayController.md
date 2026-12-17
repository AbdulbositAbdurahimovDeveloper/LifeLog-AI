- create - 2026.12.17 23:59:00 ✅ · front connect - ⬜

# DayController

Base URL: `http://localhost:8080/api/v1/days`
Manba: `src/main/java/org/platform/life_log/controller/api/DayController.java`

Kunlik xulosa (faqat tasdiqlangan ovqatlar), odamning vaqt zonasida. Token kerak.

| Metod | Yo'l | Kim uchun | Vazifasi |
|-------|------|-----------|----------|
| GET | `/api/v1/days/today` | token | Bugun |
| GET | `/api/v1/days/{date}` | token | Berilgan kun + qo'shni kunlar |
| GET | `/api/v1/days/week` | token | 7 kunlik xulosa |

Javob `ResponseDTO` ga o'ralgan: `{ "success": true, "data": ... }`. Xato formati va umumiy qoidalar — `AuthController.md`.

`DaySummary`: `date`, `kcalByType {BREAKFAST: kcal, ...}`, `totals {kcal, protein, fat, carbs}`, `target` (kunlik norma, bo'lmasa `null`), `goal`, `meals[]`.

## 1. Day / today

`GET /api/v1/days/today`, `GET /api/v1/days/2026-12-17` → `{ "summary": DaySummary, "previousDate": "2026-12-16", "nextDate": null }`. `previousDate`/`nextDate` — ovqati bor eng yaqin kunlar (varaqlash uchun), `nextDate` bugundan oshmaydi. Sana noto'g'ri bo'lsa `400 REQUEST_INVALID`.

## 2. Week

`GET /api/v1/days/week?end=2026-12-17` — `end` ixtiyoriy (standart — bugun); `DaySummary` massivi, eskisi birinchi, jami 7 ta.
