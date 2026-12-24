# Kechki eslatma: nima qanday edi, qanday bo'ldi

Sana: 2026-12-24. Auditdagi 14-topilma.

## O'zgarishlar

### 1. Eslatma har daqiqada tekshiriladi

- **Qanday edi:** tekshiruv har 5 daqiqada ishlardi. 23:56–23:59 ga qo'yilgan eslatma hech qachon kelmasdi: 23:55 da hali erta, 00:00 da esa yangi kun boshlangan bo'lardi.
- **Qanday bo'ldi:** tekshiruv har daqiqada ishlaydi. 23:58 dagi eslatma 23:58 da, 21:03 dagisi 21:05 da emas, 21:03 da keladi.
- **Qayerda:** `EveningSummaryJob.run`.

### 2. Eslatma vaqti sekundsiz saqlanadi

- **Qanday edi:** API `23:59:30` ni sekundi bilan saqlardi. Har daqiqalik tekshiruvda ham bunday eslatma yangi kunga o'tib ketardi.
- **Qanday bo'ldi:** `23:59:30` yuborilsa, `23:59:00` saqlanadi.
- **Qayerda:** `ProfileServiceImpl.setReminderTime`.

### 3. `reminderEnabled: true` eslatmani yoqadi

- **Qanday edi:** `PATCH /api/v1/me/profile` da faqat `false` ishlardi. `true` yuborilsa, `200` qaytardi, lekin eslatma o'chiqligicha qolardi.
- **Qanday bo'ldi:** `true` eslatmani saqlangan vaqti bilan yoqadi. `reminderTime` ham yuborilsa, yangi vaqt saqlanadi.
- **Qayerda:** `ProfileServiceImpl.enableReminder`, `ProfileApiServiceImpl.update`.

## Frontend nima qilishi kerak

Majburiy ish yo'q. Eslatmani yoqish uchun endi `{ "reminderEnabled": true }` ning o'zi yetadi.

## Cheklovlar

- Server eslatma vaqtidan yarim tungacha o'chiq bo'lsa, o'sha kungi xulosa yuborilmaydi.
- Vaqti o'tib ketgan eslatma yoqilsa va bugungi xulosa hali yuborilmagan bo'lsa, u bir daqiqa ichida keladi.
