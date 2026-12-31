# Tasdiqlash xatidagi havola: nima qanday edi, qanday bo'ldi

Sana: 2026-12-31. Xavfsizlik auditidagi 3-topilma.

## O'zgarish

- **Qanday edi:** emailni tasdiqlash xatida kod va "Emailni tasdiqlash" tugmasi bor edi. Hujumchi o'z akkauntiga begona emailni yozsa, email egasi tugmani bosib, hujumchi akkauntiga ulanib va kirib qolardi.
- **Qanday bo'ldi:** xatda faqat 6 xonali kod bor. Kodni faqat so'rov yuborilgan oynaga yozish mumkin.
- **Qayerda:** `VerificationMailer.send`, `mail/verify-email/card.html`, `mail/verify-email/banner.html`, `mail.verify.text`.

Havola kodi o'chirilmadi, izohga olindi. `POST /api/v1/auth/verify-email/link` ham qoldi, lekin tokeni hech kimga yuborilmaydi.

## Havolani qaytarish kerak bo'lsa

`VerificationMailer.send` dagi TODO bo'yicha izohlar ochiladi. Avval mavjud akkauntga email ulashda (`POST /me/credentials`) havola yopilishi kerak, aks holda muammo qaytadi.

## Frontend nima qilishi kerak

Hech narsa. Saytda ham, mobil ilovada ham kod yozish joyi bor. Saytdagi `/verify-email?token=...` sahifasiga endi havola kelmaydi.
