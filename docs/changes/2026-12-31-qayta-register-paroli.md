# Qayta ro'yxatdan o'tishdagi parol: nima qanday edi, qanday bo'ldi

Sana: 2026-12-31. Xavfsizlik auditidagi 4-topilma.

## O'zgarish

- **Qanday edi:** tasdiqlanmagan email bilan `register` qayta chaqirilsa, kod tasdiqlangach oxirgi yozilgan parol saqlanardi. Email egasi kodni yozib, begona odam qo'ygan parolni tasdiqlab qo'yishi mumkin edi.
- **Qanday bo'ldi:** parol birinchisi bilan bir xil bo'lsa, hammasi avvalgidek. Boshqa bo'lsa, ikkala parol ham saqlanmaydi: egasi kod bilan kiradi, akkaunt parolsiz qoladi.
- **Qayerda:** `AuthServiceImpl.register`, `AppUserRepository.clearUnverifiedPassword`, `EmailVerificationServiceImpl.confirm`.

## Bilish kerak

Kodni tasdiqlamasdan boshqa parol bilan qayta ro'yxatdan o'tgan odam keyingi safar parol bilan kira olmaydi (`INVALID_CREDENTIALS`). U parolni tiklaydi yoki "Xavfsizlik" bo'limida yangi parol qo'yadi.

## Frontend nima qilishi kerak

Hech narsa. So'rov va javoblar o'zgarmadi.
