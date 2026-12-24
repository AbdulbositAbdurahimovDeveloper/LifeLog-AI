# AI modellar ro'yxati: nima qanday edi, qanday bo'ldi

Sana: 2026-12-24. Auditdagi 13-topilma.

## O'zgarishlar

### 1. Sayt bot ro'yxatiga tegmaydi

- **Qanday edi:** bot va sayt bitta adminning ro'yxatini Redis'da bitta kalitda saqlardi. Saytda qidirilsa, botdagi "3-model" tugmasi boshqa modelni tanlardi.
- **Qanday bo'ldi:** sayt Redis'dan foydalanmaydi. U ro'yxatni oldin ham har so'rovda provayderdan olardi, shuning uchun tezligi o'zgarmadi.
- **Qayerda:** `ModelCatalogServiceImpl.find`, `AdminApiServiceImpl.models`.

### 2. Botda har ro'yxat alohida saqlanadi

- **Qanday edi:** botda qidirilsa, eski ro'yxat ustiga yozilardi. Eski xabardagi tugma yangi ro'yxatdan tanlardi.
- **Qanday bo'ldi:** har yuklash va har qidiruv o'z kaliti bilan saqlanadi: `lifelog:admin:{id}:catalog:{listId}`, 1 soat. Tugmada ham `listId` bor, shuning uchun eski xabardagi tugma ham o'zida yozilgan modelni tanlaydi.
- **Qayerda:** `ModelCatalogServiceImpl.save`, `Keyboards.catalog`, `ModelAdminCallbackHandler`, `ModelAdminStateHandler`.

### 3. Saytda modelni nomzod qilish

- **Qanday edi:** model qidiruv natijasining faqat birinchi 8 tasi ichidan tekshirilardi. Nomi qisqa model 9-o'rinda chiqsa, `400` qaytardi.
- **Qanday bo'ldi:** butun katalogdan aniq nom bo'yicha tekshiriladi.
- **Qayerda:** `ModelCatalogServiceImpl.exists`, `AdminApiServiceImpl.setCandidate`.

## Frontend nima qilishi kerak

Hech narsa: yo'llar, so'rovlar va javoblar o'zgarmadi.

## Cheklovlar

- Ro'yxat 1 soatdan keyin o'chadi. Undan keyin tugma "Ro'yxat eskirdi" deydi va hech narsa tanlamaydi.
- Yangi versiya chiqishidan oldin yuborilgan tugmalar ham "Ro'yxat eskirdi" deydi.
