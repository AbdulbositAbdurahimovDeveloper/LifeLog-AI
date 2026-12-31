- create - 2026.12.31 ✅ · front connect - ⬜

# NotificationController

Base URL: `http://localhost:8080/api/v1/me/notifications`
Manba: `src/main/java/org/platform/life_log/controller/api/NotificationController.java`

Odamga yuborilgan xabarlar (🔔 bo'limi). Token kerak.

| Metod | Yo'l | Kim uchun | Vazifasi |
|-------|------|-----------|----------|
| GET | `/api/v1/me/notifications` | token | Xabarlar ro'yxati |
| GET | `/api/v1/me/notifications/unread-count` | token | O'qilmaganlar soni |
| POST | `/api/v1/me/notifications/read` | token | Hammasini o'qilgan qilish |

Javob `ResponseDTO` ga o'ralgan: `{ "success": true, "data": ... }`. Xato formati va umumiy qoidalar — `AuthController.md`.

## 1. List

`GET /api/v1/me/notifications?page=0&size=20` — yangisi birinchi, `size` 1..100 (standart 20).

```json
{ "success": true, "data": { "content": [{ "id": 5, "type": "DAILY_REMINDER", "title": "Bugun juda yaxshi bo'ldi 🌿", "body": "1 850 kkal, me'yoringiz esa 2 000 kkal. Shu maromda davom eting, zo'r ketyapsiz!", "link": "/today", "read": false, "createdAt": "2026-12-31T16:00:00Z" }], "page": 0, "size": 20, "totalElements": 1, "totalPages": 1 } }
```

`link` — bosilganda ochiladigan sahifa, `null` bo'lishi mumkin.

## 2. Unread count

`GET /api/v1/me/notifications/unread-count` — `{ "count": 1 }`.

## 3. Mark all as read

`POST /api/v1/me/notifications/read` — tanasiz. 🔔 ochilganda chaqiriladi.

## 4. Push xabar tarkibi

Turlari: `DAILY_REMINDER` — odam tanlagan eslatma vaqtida kuniga bir marta; `ANNOUNCEMENT` — admin e'loni (`AdminNotificationController.md`). Sayt yoki ilovaga kirgan odamda 🔔 ga yoziladi, push yoqilgan qurilmalariga esa push ham ketadi.

- `notification.title`, `notification.body` — ko'rsatiladigan matn.
- `data.id`, `data.type`, `data.link` — xabar raqami, turi va ochiladigan sahifa (hammasi matn ko'rinishida). Android bosilganda `data.link` ni ochadi.
- Saytda bosilganda sahifani Firebase'ning o'zi ochadi (`webpush.fcm_options.link`).
