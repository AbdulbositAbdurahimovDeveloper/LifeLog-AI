# AI qiymatlarini tekshirish: nima qanday edi, qanday bo'ldi

Sana: 2026-12-24. Auditdagi 6-topilma.

## O'zgarishlar

### 1. Oqsil, yog', uglevod

- **Qanday edi:** tekshirilmasdi. Manfiy yoki 100 dan katta son bazaga yozilardi va kunlik jamini buzardi. Juda katta sonda butun ovqat saqlanmasdi.
- **Qanday bo'ldi:** har biri 100 grammda **0 dan 100 gacha** bo'lishi shart. Aks holda AI'dan javob bir marta qayta so'raladi. Ikkinchi javob ham xato bo'lsa, foydalanuvchiga AI ishlamayapti xabari chiqadi (API'da `502 AI_UNAVAILABLE`), xato son saqlanmaydi.
- **Qayerda:** `AnalysisParser.macroOf`, qayta so'rash `FoodAnalyzer.analyze` da oldindan bor edi.

### 2. Qayta so'rash matni

- **Qanday edi:** AI'ga faqat "javobing yaroqli JSON emas" deyilardi.
- **Qanday bo'ldi:** sonlarni tekshirish va 0–100 chegarasi ham aytiladi, AI nimani tuzatishni biladi.
- **Qayerda:** `prompts/fix-json.txt`.

### 3. Taom nomi

- **Qanday edi:** 255 belgidan uzun nomda ovqat saqlanmasdi.
- **Qanday bo'ldi:** nom 255 belgigacha qisqartiriladi, ovqat saqlanadi.
- **Qayerda:** `AnalysisParser.nameOf`.

## O'zgarmagani

- AI oqsil, yog' yoki uglevodni umuman bermasa, oldingidek 0 deb olinadi.
- Gramm va kaloriya chegaralari o'sha-o'sha (5000 g, 900 kkal). Ular buzilsa, faqat shu taom tashlab yuboriladi.
- API, bot ko'rinishi va baza o'zgarmadi. Frontend uchun ish yo'q.
