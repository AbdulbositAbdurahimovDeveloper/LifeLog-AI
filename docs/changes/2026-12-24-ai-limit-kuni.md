# Kunlik AI limiti: nima qanday edi, qanday bo'ldi

Sana: 2026-12-24. Auditdagi 15-topilma.

## O'zgarishlar

### 1. Limit kuni hamma uchun Toshkent bo'yicha

- **Qanday edi:** ishlatilgan token odamning o'z vaqt zonasidagi sana bilan saqlanardi. Limiti tugagan odam zonasini almashtirsa, sana o'zgarib, yangi limit ochilardi.
- **Qanday bo'ldi:** sana hamma uchun `Asia/Tashkent` bo'yicha olinadi. Zonani almashtirish limitga ta'sir qilmaydi. Bepul umumiy limit oldin ham shunday hisoblanardi.
- **Qayerda:** `DailyLimitServiceImpl`.

## O'zgarmagan joylar

Ovqat tarixi, kunlik kaloriya, vazn va kechki eslatma odamning o'z vaqt zonasida qoladi.

## Frontend nima qilishi kerak

Hech narsa: yo'llar, so'rovlar va javoblar o'zgarmadi. Limit qachon yangilanishi ko'rsatilsa, u Toshkent vaqti bilan 00:00.

## Cheklovlar

- Boshqa zonadagi odamda limit o'z yarim tunida yangilanmaydi. Masalan, Moskvada 22:00 da yangilanadi.
- Limit yumshoq: saytdan bir vaqtda yuborilgan so'rovlar uni oshirib yuborishi mumkin. Saytda AI so'rovlar daqiqada 10 tadan oshmaydi, ortig'i ham hisobga yoziladi.
