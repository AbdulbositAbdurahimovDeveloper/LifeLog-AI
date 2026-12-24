# Tashqi so'rovlar va baza ulanishi: nima qanday edi, qanday bo'ldi

Sana: 2026-12-24. Auditdagi 18-topilma.

## O'zgarishlar

### 1. Rasm saqlash baza ulanishini band qilmaydi

- **Qanday edi:** rasm Telegram'dan yuklanib, R2'ga yozilguncha baza ulanishi band turardi. Ulanish 10 ta: R2 sekinlashib, 10 ta rasm birdan yuklansa, rasmga aloqasi yo'q sahifalar ham kutib qolardi.
- **Qanday bo'ldi:** avval rasm yuklanadi va R2'ga yoziladi, keyin bazaga bitta qisqa yozuv tushadi. Bazaga yozish xato bersa, R2'dagi rasm o'chiriladi.
- **Qayerda:** `AttachmentServiceImpl.storeTelegramPhoto`, `storeUpload`.

### 2. Google tekshiruvi baza ulanishini band qilmaydi

- **Qanday edi:** Google token tekshiruvi tranzaksiya ichida edi.
- **Qanday bo'ldi:** avval token tekshiriladi, keyin tranzaksiya ochiladi. Bazadagi o'zgarishlar oldingidek yo hammasi saqlanadi, yo hech biri.
- **Qayerda:** `AuthServiceImpl.loginGoogle`, `linkGoogle`.

## Ataylab o'zgartirilmagan joy

`OnboardingListener`: admin odamni tasdiqlaganda Telegram xabari tranzaksiya ichida yuboriladi. Bu kamdan-kam bo'ladi, tuzatish esa kodni murakkablashtiradi.

## Frontend nima qilishi kerak

Hech narsa: yo'llar, so'rovlar va javoblar o'zgarmadi.

## Cheklovlar

Bazaga yozish ham, rasmni R2'dan o'chirish ham xato bersa, R2'da egasiz rasm qoladi. Bu logga yoziladi: `Photo file not removed`.
