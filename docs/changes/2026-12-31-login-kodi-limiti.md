# `/login` kodi uchun umumiy limit: nima qanday edi, qanday bo'ldi

Sana: 2026-12-31. Xavfsizlik auditidagi 2-topilma.

## O'zgarish

- **Qanday edi:** xato urinishlar faqat bitta IP bo'yicha cheklangan edi (15 daqiqada 30 ta). Kod so'rovga bog'lanmagan, shuning uchun ko'p IP'dan taxmin qilib begona akkauntga tushish mumkin edi.
- **Qanday bo'ldi:** hamma IP'dan birga 15 daqiqada 50 ta xato kodga ruxsat bor. Undan keyin oyna tugaguncha hech qanday kod tekshirilmaydi, to'g'risi ham. To'g'ri kod bilan kirish limitni yemaydi. IP limiti ham qoldi.
- **Qayerda:** `TelegramCodeLogin.consumeDirectCode`. Son: `AppProp.Web.RateLimit.loginCodeFailures`, oyna: `loginWindow`.

Kod 6 raqamli bo'lib qoldi. Havola orqali kirish (`/telegram-code/verify`), Google va email bu limitga kirmaydi.

## Frontend nima qilishi kerak

Hech narsa. Limit tugasa, `POST /api/v1/auth/telegram-code/login` IP limitidagi bilan bir xil javob beradi: 429, `RATE_LIMITED`, `Retry-After`.

## Cheklovlar

- Kimdir ataylab 50 ta xato kod yuborsa, `/login` kodi bilan kirish hammaga 15 daqiqagacha yopiladi.
- Taxmin ehtimoli nolga tushmaydi, faol kodlar soniga qarab o'sadi. Bir vaqtda o'rtacha 10 ta faol kod bo'lsa, kodni so'rovga yoki foydalanuvchiga bog'lash kerak.
