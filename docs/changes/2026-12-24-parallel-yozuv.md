# Parallel so'rovlarda yozuv yiqilishi: nima qanday edi, qanday bo'ldi

Sana: 2026-12-24. Auditdagi 5-topilma.

## O'zgarishlar

### 1. Yangi odamning profili

- **Qanday edi:** kod "profil bormi?" deb qidirardi, topilmasa qo'shardi. Sayt birdaniga ikkita so'rov yuborsa, ikkalasi ham "yo'q" javobini olib, bittasi `409` bilan yiqilardi.
- **Qanday bo'ldi:** bazaga bitta buyruq beriladi: "yo'q bo'lsa qo'sh". Ikkinchi so'rov xato bermaydi, tayyor profilni oladi.
- **Qayerda:** `UserProfileRepository.insertIfAbsent`, `ProfileServiceImpl.load`.

### 2. Umumiy taomlar ro'yxati (`food_reference`)

- **Qanday edi:** ikki odam bir vaqtda ro'yxatda yo'q taomni yozsa, bittasining **butun ovqati** saqlanmasdi, AI puli esa sarflanib bo'lardi.
- **Qanday bo'ldi:** "yo'q bo'lsa qo'sh, bor bo'lsa sanog'ini oshir" bitta buyruqda bajariladi. Ikkala ovqat ham saqlanadi.
- **Qayerda:** `FoodReferenceRepository.upsert`, `FoodReferenceServiceImpl.recordAiEstimates`.

### 3. Taomlar tartibi

- **Qanday edi:** bir xil taomlar turli tartibda kelsa (osh, non va non, osh), ikki so'rov bir-birini kutib qolardi va baza bittasini bekor qilardi.
- **Qanday bo'ldi:** taomlar ro'yxatga doim nom tartibida yoziladi. Kartadagi tartib o'zgarmaydi.
- **Qayerda:** `FoodReferenceServiceImpl.recordAiEstimates`, `MealServiceImpl.references`.

### 4. Sanoqlar

- **Qanday edi:** ikkita parallel so'rov `times_used` ni 10 deb o'qib, ikkalasi 11 yozardi. `user_corrected_count` da ham shunday edi.
- **Qanday bo'ldi:** sanoqni bazaning o'zi oshiradi, yo'qolmaydi.

### 5. Izoh

- **Qanday edi:** `food_reference` nega kerakligi faqat loyiha rejasida yozilgan edi.
- **Qanday bo'ldi:** `FoodReference` da izoh bor: jadval hozircha faqat yig'iladi, kaloriya hisobida ishlatilmaydi.

## O'zgarmagani

- AI har ovqatni alohida baholaydi, kaloriya `meal_item` dan hisoblanadi.
- Ro'yxat yig'ilishda davom etadi. 100 g qiymatlarini oldingidek faqat qadoq yorlig'i (`LABEL`) almashtiradi.
- API, bot ko'rinishi va baza tuzilishi o'zgarmadi. Frontend uchun ish yo'q.

## Tekshiruv

8 ta parallel so'rov, 25 marta (jami 200 tadan), haqiqiy Postgres'da:

| | Eski kod | Yangi kod |
|---|---|---|
| Profil: yiqilgan so'rovlar | 162 / 200 | 0 / 200 |
| Ovqat: saqlanmagani | 175 / 200 | 0 / 200 |
| Noto'g'ri sanoqlar | 100 / 100 | 0 / 100 |

Test ataylab eng yomon holatni yaratadi: hamma so'rov bir lahzada va hamma taom yangi. Haqiqiy ishlatishda bu ancha kam uchraydi.
