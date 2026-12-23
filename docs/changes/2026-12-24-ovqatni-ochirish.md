# Saqlangan ovqatni o'chirish: nima qanday edi, qanday bo'ldi

Sana: 2026-12-24. Auditdagi 4-topilma.

## O'zgarishlar

### 1. API: saqlangan ovqatni o'chirish

- **Qanday edi:** `POST /meals/{id}/cancel` faqat qoralamada ishlardi. Saqlangan ovqatda `409 MEAL_NOT_ACTIVE` qaytardi, xato saqlangan ovqat kun hisobida qolib ketardi.
- **Qanday bo'ldi:** shu yo'lning o'zi saqlangan ovqatni ham o'chiradi: `SAVED` → `DELETED`. Qoralama oldingidek `DRAFT` → `CANCELLED`.
- **Qayerda:** `MealApiServiceImpl.cancel`, `MealServiceImpl.delete`.

### 2. Bot: tarixda ochilgan ovqat tugmalari

- **Qanday edi:** bitta tugma bor edi: `🗑 Xabarni o'chirish`. U faqat xabarni yopardi, lekin ovqat o'chadigandek ko'rinardi.
- **Qanday bo'ldi:** ikkita alohida tugma:

| Tugma | Nima qiladi |
|-------|-------------|
| `💬 Faqat xabarni o'chirish` | Faqat xabar yo'qoladi. Ovqat tarixda va kaloriya hisobida qoladi |
| `🗑 Ovqatni tarixdan o'chirish` (qizil) | Avval so'raydi, keyin ovqat tarixdan chiqadi va kaloriyasi kundan ayriladi |

- **Qayerda:** `Keyboards.historyMeal`, `messages_uz.properties` (`history.close`, `history.delete`).

### 3. Bot: tasdiqlash

- **Qanday bo'ldi:** birinchi bosishda hech narsa o'chmaydi. "Rostdan o'chiraymi?" xabarchasi va ikki tugma chiqadi: `🗑 Ha, tarixdan o'chirilsin` va `⬅️ Yo'q, ovqat qolsin`.
- **Qayerda:** `HistoryCallbackHandler.askDelete`, `keepMeal`.

### 4. Bot: o'chirilgandan keyin

- **Qanday bo'ldi:** xabarda nima o'chgani va kun kaloriyasi qanchadan qanchaga tushgani yoziladi. Tarixdagi kun kartasi ham yangilanadi.
- **Qayerda:** `HistoryCallbackHandler.deleteMeal`, `MealChangeFormatter.deleted`.

## O'zgarmagani

- Eski ovqat kartasidagi `❌ Bekor qilish` tugmasi saqlangan ovqatni o'chirmaydi: u faqat qoralama uchun.
- O'chirilgan ovqat bazada `DELETED` holatida qoladi, lekin uni qaytarish tugmasi yo'q.
- Bazaga yangi ustun yoki jadval qo'shilmadi.

## Frontend nima qilishi kerak

1. Saqlangan ovqatda "O'chirish" tugmasini qo'shing va foydalanuvchidan tasdiq so'rang: API o'zi so'ramaydi.
2. `POST /meals/{id}/cancel` yuboring. Javobda `status: "DELETED"` keladi.
3. Kun hisobini qayta yuklang.
