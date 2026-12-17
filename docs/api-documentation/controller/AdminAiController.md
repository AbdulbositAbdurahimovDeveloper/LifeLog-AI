- create - 2026.12.17 23:59:00 ✅ · front connect - ⬜

# AdminAiController

Base URL: `http://localhost:8080/api/v1/admin/ai`
Manba: `src/main/java/org/platform/life_log/controller/api/AdminAiController.java`

Faqat **ADMIN** roli; aks holda **403 FORBIDDEN**. Telegram ID'siz (faqat email) admin ham ishlaydi. AI modelini almashtirish: nomzod tanlash → sinov → narx → faollashtirish (botdagi «Model» menyusi bilan bir xil servislar).

| Metod | Yo'l | Kim uchun | Vazifasi |
|-------|------|-----------|----------|
| GET | `/api/v1/admin/ai` | ADMIN | Faol model va nomzod holati |
| GET | `/api/v1/admin/ai/providers` | ADMIN | Provayderlar |
| GET | `/api/v1/admin/ai/providers/{provider}/models` | ADMIN | Provayder modellari (qidiruv, sahifa) |
| PUT | `/api/v1/admin/ai/candidate` | ADMIN | Nomzod modelni belgilash |
| POST | `/api/v1/admin/ai/test-mode/start` | ADMIN | Sinov rejimini yoqish |
| POST | `/api/v1/admin/ai/test-mode/stop` | ADMIN | Sinov rejimini o'chirish |
| PUT | `/api/v1/admin/ai/prices` | ADMIN | Nomzod narxini kiritish |
| POST | `/api/v1/admin/ai/activate` | ADMIN | Nomzodni faollashtirish |
| DELETE | `/api/v1/admin/ai/candidate` | ADMIN | Nomzodni bekor qilish |

Javob `ResponseDTO` ga o'ralgan: `{ "success": true, "data": ... }`. Xato formati va umumiy qoidalar — `AuthController.md`.

Holat javobi (`AiStatusDTO`): `{ "settings": { "active": { "provider", "model", "candidate" } | null, "candidate": {...} | null, "candidateTestOk": false } }`. Provayderlar: `OPENAI`, `OPENROUTER`, `ANTHROPIC`, `GEMINI`.

## Oqim

1. `GET /providers/{provider}/models?query=gpt&page=0` — katalog (sahifada 8 ta; rasm qabul qiladigan chat modellar). Provayder xato qaytarsa `502 AI_PROVIDER_ERROR`.
2. `PUT /candidate` — `{ "provider": "OPENAI", "model": "gpt-x" }`; model katalogda bo'lmasa `400 REQUEST_INVALID`.
3. `POST /test-mode/start` — adminning o'z so'rovlari nomzod modelda ishlaydi; muvaffaqiyatli so'rovdan keyin `candidateTestOk=true`. Nomzod yo'q — `409 ILLEGAL_STATE`.
4. `PUT /prices` — `{ "inputPerMillion": 1.5, "outputPerMillion": 6 }` (USD / 1M token, 0..1000); sinovdan o'tgan nomzod kerak, aks holda `409 ILLEGAL_STATE`.
5. `POST /activate` — narx yo'q bo'lsa `409 PRICE_REQUIRED`, sinovdan o'tmagan bo'lsa `409 ILLEGAL_STATE`; muvaffaqiyatda nomzod hamma uchun faol model bo'ladi.

`DELETE /candidate` — nomzod bekor qilinadi va sinov rejimi o'chadi.

## Namunalar

Holat (`GET /api/v1/admin/ai`), nomzod hali yo'q:

```json
{ "success": true, "data": { "settings": { "active": null, "candidate": null, "candidateTestOk": false } } }
```

Katalog (`GET /api/v1/admin/ai/providers/OPENAI/models?query=gpt&page=0`):

```json
{ "success": true, "data": { "provider": "OPENAI", "models": ["gpt-x", "gpt-x-mini"], "page": 0, "totalPages": 1 } }
```

Nomzod bo'lmaganda test yoki faollashtirish:

```json
{ "success": false, "error": { "status": 409, "code": "ILLEGAL_STATE", "message": "Amalni hozir bajarib bo'lmaydi.", "path": "/api/v1/admin/ai/activate" } }
```
