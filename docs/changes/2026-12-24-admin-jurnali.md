# Admin jurnali: nima qanday edi, qanday bo'ldi

Sana: 2026-12-24. Auditdagi 11-topilma.

## O'zgarishlar

### 1. Botdan qilingan ishlar jurnalga tushmasdi

- **Qanday edi:** rol va limit o'zgarishi faqat saytdan qilinsa yozilardi.
- **Qanday bo'ldi:** botdan ham, saytdan ham yoziladi. Qiymat o'zgarmagan bo'lsa (masalan bloklangan odam yana bloklansa) yozuv qo'shilmaydi.
- **Qayerda:** `UserServiceImpl.changeRole`, `setDailyLimit`.

### 2. Botdan bloklash saytdagi kirishlarni bekor qilmasdi

- **Qanday edi:** blok ochilgach eski kirish yana ishlab ketishi mumkin edi.
- **Qanday bo'ldi:** qayerdan bloklansa ham, odamning hamma kirishlari bekor bo'ladi. Blokdan chiqqach qayta kirishi kerak.
- **Qayerda:** `UserServiceImpl.changeRole`.

### 3. Admin botda o'zini bloklay olardi

- **Qanday edi:** taqiq faqat saytda bor edi.
- **Qanday bo'ldi:** botda ham taqiqlangan: "O'zingizni bloklab yoki adminlikdan olib tashlab bo'lmaydi."
- **Qayerda:** `UserServiceImpl.changeRole`, `PeopleCallbackHandler`.

### 4. AI va umumiy sozlamalar

- **Qanday edi:** model, narx va umumiy bepul limit o'zgarishi jurnalga tushmasdi.
- **Qanday bo'ldi:** botdan ham, saytdan ham yoziladi:

| `action` | Qachon | `details` |
|----------|--------|-----------|
| `AI_CANDIDATE_SET` | Sinov uchun model tanlandi | `to`: `"OPENAI/gpt-x"` |
| `AI_CANDIDATE_CANCELLED` | Tanlov bekor qilindi | `from` |
| `AI_MODEL_ACTIVATED` | Model hamma uchun yoqildi | `from` (birinchi marta `null`), `to` |
| `AI_PRICE_CHANGED` | Narx kiritildi | `provider`, `model`, `from` va `to`: `{ "input", "output" }`, 1M token uchun USD |
| `FREE_POOL_CHANGED` | Umumiy bepul limit o'zgardi | `from`, `to` |

- **Qayerda:** `AiSettingsServiceImpl`, `PriceServiceImpl.saveManual`, `AppSettingServiceImpl`.

### 5. Umumiy jurnal API

- **Qanday edi:** jurnal faqat bitta odam bo'yicha ochilardi.
- **Qanday bo'ldi:** `GET /api/v1/admin/audit?page=0&size=20` hamma yozuvni beradi, yangisi birinchi.
- Har yozuvda endi `adminName`, `targetUserId` va `targetName` ham bor. `GET /admin/users/{id}/audit` javobiga ham qo'shildi, eski maydonlar o'zgarmagan.
- **Qayerda:** `AdminStatsController.audit`, `AdminAuditServiceImpl.page`.

## Frontend nima qilishi kerak

1. Admin panelga "Jurnal" sahifasini qo'shing: `GET /api/v1/admin/audit`, sahifalab.
2. Har qatorda: `createdAt`, `adminName`, `action` nomi, `targetName`, `details` dagi `from` → `to`.
3. `targetName` `null` bo'lsa, bu sozlama o'zgarishi yoki o'chirilgan odam. `adminName` `null` bo'lsa, admin akkaunti o'chirilgan.
4. Noma'lum `action` kelsa, uning kodini o'zini ko'rsating.

## Cheklovlar

- Oldin botdan qilingan ishlar jurnalga qo'shilmaydi.
- Narxlarning avtomatik sinxronizatsiyasi va sinov rejimini yoqish/o'chirish yozilmaydi.
- Bazaga yangi ustun yoki jadval qo'shilmadi.
