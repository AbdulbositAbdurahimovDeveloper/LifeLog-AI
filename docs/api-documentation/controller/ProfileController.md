- create - 2026.12.17 23:59:00 ✅ · front connect - ⬜

# ProfileController

Base URL: `http://localhost:8080/api/v1/me`
Manba: `src/main/java/org/platform/life_log/controller/api/ProfileController.java`

Profil, kunlik norma, eslatma va tarif limiti. Token kerak.

| Metod | Yo'l | Kim uchun | Vazifasi |
|-------|------|-----------|----------|
| GET | `/api/v1/me/profile` | token | Profil |
| PATCH | `/api/v1/me/profile` | token | Profilni qisman yangilash |
| GET | `/api/v1/me/limits` | token | Tarif va AI limiti |

Javob `ResponseDTO` ga o'ralgan: `{ "success": true, "data": ... }`. Xato formati va umumiy qoidalar — `AuthController.md`.

`ProfileDTO.ResponseDTO`: `sex`, `age`, `heightCm`, `weightKg`, `activity` (`SEDENTARY`…`VERY_ACTIVE`), `goal` (`LOSE`/`MAINTAIN`/`GAIN`), `dailyTargetKcal`, `targetManual`, `belowFloor` (faqat PATCH javobida), `onboardingCompleted`, `timezone`, `reminderEnabled`, `reminderTime` (`HH:mm:ss`).

## 1. Update profile

`PATCH /api/v1/me/profile` — faqat yuborilgan maydonlar o'zgaradi; keyin avtomatik norma qayta hisoblanadi.

| Maydon | Qoida |
|--------|-------|
| `sex` | `MALE`/`FEMALE` |
| `age` | 5..100 |
| `heightCm` | 100..250 |
| `weightKg` | 25..300; standart holatda vazn tarixidagi oxirgi yozuvni to'g'rilaydi (sanasi o'zgarmaydi) |
| `weightIsNew` | ixtiyoriy; `true` — `weightKg` yangi o'lchov, tarixga bugungi nuqta bo'lib qo'shiladi |
| `activity`, `goal` | enum |
| `manualTarget` | 800..6000 kkal; qo'lda norma. `belowFloor=true` — xavfsiz chegaradan past |
| `autoTarget` | `true` — avtomatik normaga qaytish |
| `timezone` | IANA nomi (`Asia/Tashkent`), ≤ 64 |
| `reminderTime` | `"20:30"`; eslatma yoqiladi; sekundlar tashlab yuboriladi |
| `reminderEnabled` | `true` — eslatma saqlangan vaqti bilan yoqiladi; `false` — o'chadi |

`400 VALIDATION_FAILED` — oraliq buzilgan; `400 REQUEST_INVALID` — noto'g'ri vaqt zonasi (hech narsa saqlanmaydi).

## 2. Limits

`GET /api/v1/me/limits` → `{ "plan": "FREE", "planExpiresAt": null, "dailyTokenLimit": 10000, "usedToday": 0 }`. `usedToday` hamma uchun Toshkent vaqti bilan 00:00 da yangilanadi (`timezone` ga bog'liq emas).
