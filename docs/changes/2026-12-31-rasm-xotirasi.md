# Rasm va server xotirasi: nima qanday edi, qanday bo'ldi

Sana: 2026-12-31. Xavfsizlik auditidagi 1-topilma.

## O'zgarishlar

### 1. Katta rasm to'liq ochilmaydi

- **Qanday edi:** rasm asl o'lchamida xotiraga ochilardi, ustiga RGB nusxasi ham yaratilardi. 50 megapikselli bitta rasm 768 MB heap'ga ham sig'masdi, fayli esa 194 KB bo'lishi mumkin edi.
- **Qanday bo'ldi:** 4096 pikseldan uzun rasm o'qish paytidayoq kichraytiriladi. 50 megapikseldan katta rasm oldingidek rad etiladi.
- **Qayerda:** `ImageShrinker.convert`.

### 2. Bir vaqtda ko'pi bilan 2 ta rasm

- **Qanday edi:** parallel yuborilgan rasmlar birga ochilardi.
- **Qanday bo'ldi:** 2 tasi ochiladi, qolganlari navbat kutadi.
- **Qayerda:** `ImageShrinker.DECODING`.

### 3. Saytdan yuklangan rasm kichikroq saqlanadi

- **Qanday edi:** R2'ga asl o'lchamda saqlanardi.
- **Qanday bo'ldi:** uzun tomoni ko'pi bilan 2048 piksel. AI'ga ketadigan nusxa o'zgarmadi (1024). Eski rasmlarga tegilmaydi.

## O'lchov

50 megapikselli rasmdan 8 tasi parallel (Java 17, klass alohida ishga tushirilgan):

| Heap | PNG | Interlaced PNG | Progressive JPEG |
|------|-----|----------------|------------------|
| 512 MB | 8/8 o'tdi | 8/8 | 8/8 |
| 256 MB | 6/8 o'tdi | 8/8 | 8/8 |

## Frontend nima qilishi kerak

Hech narsa.

## Cheklovlar

- 256 MB heap'da ikkita eng katta PNG birga ochilsa, xotira hali ham yetmasligi mumkin.
- Progressive JPEG heap'dan tashqarida ham xotira oladi. Yuqoridagi sinovda butun jarayon 609 MB gacha chiqdi.
- Ko'p akkaunt birga katta rasm yuborsa, navbat uzayadi va boshqalarning rasmi kutib qoladi.
