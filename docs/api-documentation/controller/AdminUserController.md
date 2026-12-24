- create - 2026.12.17 23:59:00 ✅ · front connect - ⬜

# AdminUserController

Base URL: `http://localhost:8080/api/v1/admin/users`
Manba: `src/main/java/org/platform/life_log/controller/api/AdminUserController.java`

Faqat **ADMIN** roli; aks holda **403 FORBIDDEN**. Telegram ID'siz (faqat email) admin ham ishlaydi. Odamlar ro'yxati va boshqaruvi; botdagi «Odamlar» menyusi bilan bir xil servislar.

| Metod | Yo'l | Kim uchun | Vazifasi |
|-------|------|-----------|----------|
| GET | `/api/v1/admin/users` | ADMIN | Ro'yxat (paging) |
| GET | `/api/v1/admin/users/{id}` | ADMIN | Bitta odam |
| PATCH | `/api/v1/admin/users/{id}/role` | ADMIN | Rolni o'zgartirish |
| PUT | `/api/v1/admin/users/{id}/limit` | ADMIN | Shaxsiy kunlik token limiti |
| PUT | `/api/v1/admin/users/{id}/plan` | ADMIN | Tarif biriktirish |

Javob `ResponseDTO` ga o'ralgan: `{ "success": true, "data": ... }`. Xato formati va umumiy qoidalar — `AuthController.md`.

`AdminDTO.UserDTO`: `id`, `telegramId` (yo'q bo'lsa `null`), `email`, `username`, `firstName`, `lastName`, `role`, `plan`, `planExpiresAt`, `dailyAiLimit`, `createdAt`, `lastSeenAt`. Parol hash'i va tokenlar hech qachon qaytmaydi.

## 1. List

`GET /api/v1/admin/users?page=0&size=20` — `page` ≥ 0, `size` 1..100. Javob `PageDTO`: `{ "content": [...], "page": 0, "size": 20, "totalElements": 2, "totalPages": 1 }`, yangisi birinchi.

## 2. Role

`PATCH /api/v1/admin/users/{id}/role` — `{ "role": "USER" | "ADMIN" | "BLOCKED" }`. `409 ILLEGAL_ROLE_CHANGE` — `.env` adminlari, oxirgi admin va adminning o'zi o'zgarmaydi. Bloklansa hamma kirishlari bekor bo'ladi. Bloklangan odamning tokeni darhol `403 ACCOUNT_BLOCKED` beradi.

## 3. Limit

`PUT /api/v1/admin/users/{id}/limit` — `{ "limit": 5000 }` (0..10 000 000); `{ "limit": null }` — shaxsiy limit olib tashlanadi (tarif limiti ishlaydi).

## 4. Plan

`PUT /api/v1/admin/users/{id}/plan` — `{ "planCode": "FREE", "expiresAt": null }`; `expiresAt` bo'sh — muddatsiz. Noma'lum yoki faol bo'lmagan tarif — `400 REQUEST_INVALID`. Yo'q odam — `404 USER_NOT_FOUND` (hamma `/admin/users/{id}` yo'llarida).

## Namuna

`GET /api/v1/admin/users?page=0&size=20`:

```json
{ "success": true, "data": { "content": [
  { "id": 2, "telegramId": 55, "email": "u@example.com", "username": null, "firstName": null, "lastName": null, "role": "USER", "plan": "FREE", "planExpiresAt": null, "dailyAiLimit": null, "createdAt": "2026-12-17T16:29:48Z", "lastSeenAt": null }
], "page": 0, "size": 20, "totalElements": 1, "totalPages": 1 } }
```

Telegram'ga ulanmagan akkauntda `telegramId` `null`; email'siz (faqat Telegram) akkauntda `email` `null`.
