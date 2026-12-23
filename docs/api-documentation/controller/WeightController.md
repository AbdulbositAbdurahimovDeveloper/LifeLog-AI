- create - 2026.12.17 23:59:00 ✅ · front connect - ⬜

# WeightController

Base URL: `http://localhost:8080/api/v1/weight`
Manba: `src/main/java/org/platform/life_log/controller/api/WeightController.java`

Vazn kundaligi. Token kerak.

| Metod | Yo'l | Kim uchun | Vazifasi |
|-------|------|-----------|----------|
| POST | `/api/v1/weight` | token | Vazn yozish |
| GET | `/api/v1/weight` | token | Vazn tarixi |

Javob `ResponseDTO` ga o'ralgan: `{ "success": true, "data": ... }`. Xato formati va umumiy qoidalar — `AuthController.md`.

## 1. Log weight

`POST /api/v1/weight` — `{ "kg": 79.5 }` (25..300). Doim yangi o'lchov: tarixga nuqta qo'shiladi, profil vazni va kunlik norma yangilanadi. Xato yozilgan vaznni to'g'rilash — `PATCH /me/profile` (`weightKg`). Javob: `{ "current": 79.5, "changeSinceFirst": -0.5, "changeSince7Days": null, "newTarget": 2200 }` (`newTarget` hisoblab bo'lmasa `null`). `400 VALIDATION_FAILED` — oraliqdan tashqari.

## 2. History

`GET /api/v1/weight?days=90` — `days` 1..365 (standart 90); `[{ "date": "2026-12-17", "kg": 79.5 }]`, eskisi birinchi.

## Namuna

`POST /api/v1/weight` `{ "kg": 79.5 }`:

```json
{ "success": true, "data": { "current": 79.5, "changeSinceFirst": -0.50, "changeSince7Days": null, "newTarget": 2200 } }
```

`GET /api/v1/weight?days=30`:

```json
{ "success": true, "data": [{ "date": "2026-12-17", "kg": 80.00 }, { "date": "2026-12-17", "kg": 79.50 }] }
```

Bir kunda bir nechta o'lchov bo'lishi mumkin; grafik uchun har kunning oxirgisini oling.
