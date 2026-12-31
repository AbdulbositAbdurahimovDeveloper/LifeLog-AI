- create - 2026.12.17 23:59:00 ✅ · front connect - ⬜

# LifeLogAI Web API — umumiy ma'lumot

Base URL: `http://localhost:8080/api/v1`. Barcha javoblar `{ "success": true, "data": ... }` yoki `{ "success": false, "error": {...} }` ko'rinishida. Xato formati, token oqimi, rate limit va `.env` sozlamalari — `controller/AuthController.md` (umumiy qoidalar bo'limi).

## Controller'lar

| Fayl | Nima uchun |
|------|------------|
| `AuthController.md` | register, email tasdiqlash, login, Telegram login, refresh, logout, Telegram ulash |
| `MeController.md` | joriy odam, email+parol qo'shish, parol almashtirish, push token |
| `NotificationController.md` | 🔔 xabarlar ro'yxati, o'qilmaganlar soni |
| `MealController.md` | ovqat: yaratish (rasm/matn), savollar, tahrir, tasdiqlash, rasm havolalari |
| `DayController.md` | kunlik va haftalik xulosa |
| `WeightController.md` | vazn yozish va tarixi |
| `ProfileController.md` | profil, norma, eslatma, tarif limiti |
| `AdminUserController.md` | odamlar, rol, limit, tarif (ADMIN) |
| `AdminStatsController.md` | statistika, odamlar soni, bepul chegara, admin jurnali (ADMIN) |
| `AdminNotificationController.md` | e'lon va reklama yuborish: 🔔 va push (ADMIN) |
| `AdminAiController.md` | AI modelini almashtirish (ADMIN) |

Swagger (`.env` da `WEB_SWAGGER_ENABLED=true`): `/api/swagger-ui.html`, OpenAPI JSON — `/api/docs`.

## Frontend ishga tushirish tartibi

1. Foydalanuvchi kirishi: `POST /auth/login` yoki `/auth/telegram` → `accessToken` + `refreshToken`. `/auth/register` token bermaydi: emailga kod ketadi, token `/auth/verify-email` dan olinadi.
2. Har so'rovda `Authorization: Bearer <accessToken>`.
3. 401 kelsa → `POST /auth/refresh` (bir vaqtda faqat bitta refresh so'rovi yuboring, aks holda ikkinchisi "qayta ishlatilgan" deb seansni bekor qiladi) → so'rovni takrorlang. Refresh ham 401 bersa → login sahifasi.
4. `GET /me` — rol (`ADMIN` bo'lsa admin bo'limini ko'rsating), tarif, bugungi sarf.
5. Profil to'ldirilmagan bo'lsa (`GET /me/profile` da `onboardingCompleted=false` yoki maydonlar `null`) — `PATCH /me/profile` bilan to'ldirtiring: kunlik norma shundan hisoblanadi.

## Telegram Login Widget'ni ulash

Frontend sahifasiga vidjetni qo'shing (bot username'i BotFather'dagi bot; domen BotFather'da `/setdomain` bilan ruxsat etilgan bo'lishi shart):

```html
<script async src="https://telegram.org/js/telegram-widget.js?22"
        data-telegram-login="<bot_username>" data-size="large"
        data-onauth="onTelegramAuth(user)" data-request-access="write"></script>
<script>
  function onTelegramAuth(user) {
    // user — { id, first_name, last_name, username, photo_url, auth_date, hash } — o'zgartirmay yuboring
    fetch('/api/v1/auth/telegram', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(user) });
  }
</script>
```

Kirgan odamga `POST /auth/link-telegram` ham xuddi shu obyektni qabul qiladi (email akkauntga Telegram ulash).

## Enum qiymatlari

| Nom | Qiymatlar |
|-----|-----------|
| `role` | `USER`, `ADMIN`, `BLOCKED` |
| `mealType` | `BREAKFAST`, `LUNCH`, `DINNER`, `SNACK` |
| `status` (ovqat) | `DRAFT` (tasdiqlanmagan), `SAVED`, `CANCELLED`, `DELETED`; tahrir faqat `DRAFT` va `SAVED` da mumkin, qolganida `409 MEAL_NOT_ACTIVE` |
| `inputType` | `PHOTO`, `TEXT`, `LABEL` |
| `gramsSource` | `ESTIMATED`, `USER` va boshqalar — faqat ko'rsatish uchun |
| question `type` | `GRAMS`, `CHOICE`, `TEXT` |
| `sex` | `MALE`, `FEMALE` |
| `activity` | `SEDENTARY`, `LIGHT`, `MODERATE`, `ACTIVE`, `VERY_ACTIVE` |
| `goal` | `LOSE`, `MAINTAIN`, `GAIN` |
| `provider` (AI) | `OPENAI`, `OPENROUTER`, `ANTHROPIC`, `GEMINI` |

## Barcha xato kodlari

`VALIDATION_FAILED`, `REQUEST_INVALID`, `INVALID_ANSWER`, `UNSUPPORTED_IMAGE` (415), `PAYLOAD_TOO_LARGE` (413), `TOO_MANY_PHOTOS`, `UNAUTHORIZED`, `INVALID_CREDENTIALS`, `INVALID_TELEGRAM_LOGIN`, `TELEGRAM_NOT_CONFIGURED` (503), `ACCOUNT_BLOCKED`, `FORBIDDEN`, `NOT_FOUND`, `RESOURCE_NOT_FOUND`, `USER_NOT_FOUND`, `ENTITY_NOT_FOUND`, `MEAL_NOT_FOUND`, `EMAIL_TAKEN`, `EMAIL_NOT_VERIFIED` (403), `VERIFICATION_CODE_INVALID` (400), `MAIL_NOT_CONFIGURED` (503), `MAIL_SEND_FAILED` (502), `CREDENTIALS_ALREADY_SET`, `TELEGRAM_ALREADY_LINKED`, `TELEGRAM_ALREADY_REGISTERED`, `MEAL_NOT_ACTIVE`, `MEAL_LAST_ITEM` (409), `USERNAME_FROM_TELEGRAM` (409), `CANNOT_DELETE_ADMIN` (409), `ILLEGAL_ROLE_CHANGE`, `ILLEGAL_STATE`, `PRICE_REQUIRED` (409), `NOT_FOOD` (422), `RATE_LIMITED`, `AI_LIMIT_USER`, `AI_LIMIT_POOL` (429), `AI_NOT_CONFIGURED` (503), `AI_UNAVAILABLE`, `AI_PROVIDER_ERROR`, `STORAGE_ERROR` (502), `INTERNAL_ERROR` (500).
