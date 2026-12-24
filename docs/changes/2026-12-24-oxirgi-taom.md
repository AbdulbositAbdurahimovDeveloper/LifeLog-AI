# Oxirgi taomni o'chirish: nima qanday edi, qanday bo'ldi

Sana: 2026-12-24. Auditdagi 9-topilma.

## O'zgarishlar

### 1. Saytda oxirgi taomni o'chirish

- **Qanday edi:** bot oxirgi taomni o'chirishga yo'l qo'ymasdi, sayt esa o'chirardi. Ichi bo'sh, 0 kkal ovqat qolardi va uni saqlasa ham bo'lardi.
- **Qanday bo'ldi:** sayt ham o'chirmaydi va `409 MEAL_LAST_ITEM` qaytaradi. Ovqat o'zgarmaydi. Qoralama va saqlangan ovqatda bir xil.
- **Qayerda:** `MealServiceImpl.removeItem`. Tekshiruv endi bitta joyda, bot ham, sayt ham shundan o'tadi.

### 2. Bot

- **Qanday edi:** tekshiruv `MealEditServiceImpl.remove` ichida edi.
- **Qanday bo'ldi:** xato umumiy servisdan keladi. Foydalanuvchi ko'radigan matn o'zgarmadi.
- **Qayerda:** `MealEditServiceImpl.guarded`. Matn kaliti `meal.edit.last_item` o'rniga `api.error.MEAL_LAST_ITEM`.

## Frontend nima qilishi kerak

`DELETE /meals/{id}/items/{position}` dan `409 MEAL_LAST_ITEM` kelsa, "Butun ovqatni o'chirasizmi?" deb so'rang. "Ha" bo'lsa `POST /meals/{id}/cancel` ni chaqiring: u qoralamani ham, saqlangan ovqatni ham olib tashlaydi.

## Cheklovlar

- Ikki taomli ovqatda ikkala taom aynan bir lahzada o'chirilsa, tekshiruv buni ushlamasligi mumkin (qator qulflanmaydi).
- Oldin bo'sh saqlangan ovqatlar bo'lsa, ular o'zgarmaydi. Lokal bazada bunday ovqat yo'q, serverda tekshirilmagan.
