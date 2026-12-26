# Parolni unutdim: nima qo'shildi

Sana: 2026-12-26.

## O'zgarishlar

- **Oldin:** parolni tiklab bo'lmasdi; `POST /me/password` joriy parolni talab qiladi.
- **Endi:** `POST /auth/password/forgot` emailga kod yuboradi, `POST /auth/password/reset` yangi parol qo'yadi va tokenlarni qaytaradi.
- **Qayerda:** `PasswordResetServiceImpl`, `password_reset` jadvali (yangi changelog), `mail/reset-password/card.html`.

## Frontend nima qilishi kerak

Login sahifasiga "Parolni unutdim" oqimini qo'shing. Shartnoma: `docs/api-documentation/controller/AuthController.md`, 10-bo'lim.

## Cheklovlar

- Email tasdiqlanmagan eski akkauntga Telegram yoki Google ulangan bo'lsa, parol tiklanganda u ulanish qoladi.
- Xat fonda ketadi: SMTP ishlamasa foydalanuvchi xato ko'rmaydi, faqat logda `Code email failed` chiqadi.
- Bitta emailga xat chegarasi (soatiga 5) tasdiqlash xati bilan umumiy.
