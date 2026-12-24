# Adminni o'chirish: nima qanday edi, qanday bo'ldi

Sana: 2026-12-24. Auditdagi 12-topilma.

## O'zgarishlar

### 1. Admin akkauntini o'chirish

- **Qanday edi:** bir admin boshqa adminni, `.env` dagi asosiy adminni ham, saytdan butunlay o'chira olardi. Ovqat, rasm va vazn tarixi yo'qolardi, asosiy admin esa keyingi xabarida bo'sh akkaunt bilan yana admin bo'lardi.
- **Qanday bo'ldi:** admin bo'lgan odam o'chirilmaydi: `409 CANNOT_DELETE_ADMIN`. Avval roli `USER` qilinadi, keyin o'chiriladi.
- `.env` dagi asosiy adminni va oxirgi adminni tushirib bo'lmaydi, demak ular o'chmaydi ham.
- **Qayerda:** `AdminUserServiceImpl.delete`.

### 2. Xato kodi

- O'chirishda `LAST_ADMIN` endi kelmaydi, uning o'rnida `CANNOT_DELETE_ADMIN`. Bloklashda `LAST_ADMIN` oldingidek qoladi.

### 3. Test

- `AdminUserControllerTest` dagi ikki test yangi qoidaga moslandi: `delete_admin_is409` va `delete_demotedAdminThatTouchedAiSettings_isDeletable`.

## Frontend nima qilishi kerak

Majburiy ish yo'q. Tavsiya: `role` `ADMIN` bo'lsa, "O'chirish" tugmasini yopib, "Avval oddiy foydalanuvchiga tushiring" deb yozing.

## Cheklovlar

- Oddiy adminni boshqa admin avval tushirib, keyin o'chira oladi. Ikkala ish ham jurnalga yoziladi.
- Bloklangan odam admin hisoblanmaydi: oldin admin bo'lgan bo'lsa ham, uni o'chirsa bo'ladi. `.env` dagi admin bundan mustasno.
- Asosiy adminni o'chirish uchun uning ID'sini `.env` dagi `ADMIN_TELEGRAM_IDS` dan olib, serverni qayta ishga tushirish kerak.
