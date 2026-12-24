# Ism va username: nima qanday edi, qanday bo'ldi

Sana: 2026-12-24. Auditdagi 10-topilma.

## O'zgarishlar

### 1. Ism va familiya

- **Qanday edi:** odam botga har yozganda yoki Telegram orqali kirganda ismi Telegram'dagisi bilan qayta yozilardi. Admin yozgan yoki Google'dan kelgan ism yo'qolardi.
- **Qanday bo'ldi:** Telegram faqat ism hali bo'sh bo'lsa to'ldiradi. Ism bor bo'lsa, ism ham, familiya ham o'zgarmaydi. Shuning uchun admin o'chirgan familiya qaytib kelmaydi.
- **Qayerda:** `UserServiceImpl.upsertFromTelegram`.

### 2. Username

- **Qanday edi:** admin Telegram ulangan odamning username'ini o'zgartira olardi, lekin u keyingi xabarda qaytib qolardi.
- **Qanday bo'ldi:** username doim Telegram'dan olinadi. Admin uni o'zgartirmoqchi bo'lsa, `409 USERNAME_FROM_TELEGRAM` qaytadi va so'rovdagi boshqa maydonlar ham saqlanmaydi. O'zgarmagan username yuborilsa xato bo'lmaydi.
- Telegram ulanmagan odamda admin username'ni oldingidek o'zgartiradi.
- **Qayerda:** `AdminUserServiceImpl.update`.

### 3. Test

- `UserServiceTest` dagi bitta test eski qoidani tekshirardi. U yangi qoidaga moslandi: `upsert_existing_keepsNameAndRole`.

## Frontend nima qilishi kerak

Admin panelda `telegramId` bor odam uchun username maydonini o'chirib (disabled) qo'ying. Qilinmasa ham sayt buzilmaydi, admin xato matnini ko'radi.

## Cheklovlar

- Odam Telegram'da ismini o'zgartirsa, bizda eskisi qoladi. Uni admin o'zgartiradi.
- Oldin ustiga yozilib ketgan ismlar qaytmaydi, admin qayta yozishi kerak.
