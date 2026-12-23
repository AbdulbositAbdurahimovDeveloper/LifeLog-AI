# Vazn tarixi: nima qanday edi, qanday bo'ldi

Sana: 2026-12-24. Auditdagi 7-topilma.

## Qisqacha

Xato yozilgan vaznni to'g'rilash va yangi o'lchov endi ikki xil narsa. 80 deb xato yozib, keyin 78 ga to'g'rilagan odamda "2 kg ozdi" chiqmaydi.

| Kun | Nima qilindi | Tarixda |
|-----|--------------|---------|
| 1-kun | 80 yozildi | 80 |
| 3-kun | "Xato yozgan edim" → 78 | 78 (sanasi 1-kun) |
| 10-kun | "Yangi o'lchov" → 77.5 | 78 → 77.5, ya'ni −0.5 kg |

## O'zgarishlar

### 1. Profildagi vazn tarixga yozilmasdi

- **Qanday edi:** profildan yozilgan vazn faqat `user_profile` ga tushardi. Grafik va "boshidan" o'zgarish uni bilmasdi.
- **Qanday bo'ldi:** vazn qayerdan yozilsa ham `weight_log` yangilanadi. Birinchi vazn darrov, bugungi sana bilan yoziladi.
- **Qayerda:** `WeightServiceImpl.correct`, `log`.

### 2. Bot: ikki tugma

- **Qanday edi:** profilda vazn o'zgarsa, bot hech narsa so'ramasdi.
- **Qanday bo'ldi:** eski va yangi vazn ko'rsatiladi va so'raladi:
  - `✏️ Xato yozgan edim`: oxirgi yozuv to'g'rilanadi, sanasi o'zgarmaydi.
  - `⚖️ Yangi o'lchov`: bugungi sana bilan yangi nuqta qo'shiladi.
- Birinchi vaznda, profil hali to'ldirilayotganda va vazn o'zgarmagan bo'lsa so'ralmaydi.
- **Qayerda:** `ProfileFlow.weightTyped`, `weightChosen`, `ProfileRenderer.weightChange`.

### 3. API: `weightIsNew`

- **Qanday edi:** `PATCH /me/profile` dagi `weightKg` tarixga yozilmasdi.
- **Qanday bo'ldi:** ixtiyoriy `weightIsNew` maydoni bor. `true` bo'lsa yangi o'lchov, yuborilmasa yoki `false` bo'lsa oxirgi yozuv to'g'rilanadi.
- **Qayerda:** `ProfileApiServiceImpl.update`, `ProfileDTO.UpdateDTO`.

### 4. Boshlang'ich vazn sanasi

- **Qanday edi:** profil oxirgi marta o'zgargan kun olinardi: maqsad yoki bo'y o'zgarsa ham sana surilardi.
- **Qanday bo'ldi:** yangi foydalanuvchida vazn yozilgan kun saqlanadi. Tarixi bo'sh eski foydalanuvchida aniq sana noma'lum, shuning uchun u oldingidek taxminiy.

## Frontend nima qilishi kerak

1. Majburiy ish yo'q: hozirgi sayt `weightKg` yuborsa, tuzatish deb olinadi.
2. Tavsiya: profilda vazn o'zgarganda ikki tugma ko'rsating va "Yangi o'lchov" tanlansa `weightIsNew: true` yuboring.
3. "Vazn" sahifasi (`POST /weight`) o'zgarmadi: u doim yangi o'lchov.

## Cheklovlar

- Botda tugma bosilmaguncha yangi vazn saqlanmaydi.
- "Xato yozgan edim" faqat oxirgi yozuvni to'g'rilaydi, eskirog'ini emas.
- Oldin ustiga yozilib ketgan vaznlarni tiklab bo'lmaydi.
- Bazaga yangi ustun yoki jadval qo'shilmadi.
