# Ovqat savollari: nima qanday edi, qanday bo'ldi

Sana: 2026-12-23. Bot va web API bir xil ishlaydi: ikkalasi ham shu servislardan foydalanadi.

## Qisqacha

Foydalanuvchi ro'yxatni tahrirlasa, AI **hozirgi** ro'yxatni ko'rib, ishonchi past taomlar bo'yicha tugmali savollar beradi. Uning tahriri yo'qolmaydi.

## O'zgarishlar

### 1. Tahrir savol javobidan keyin yo'qolardi

- **Qanday edi:** AI'ga birinchi javob (`aiRawResponse`) yuborilardi, unda tahrirlar yo'q edi. Keyin hamma taom o'chirilib, AI javobi yozilardi. Salat qo'shib, Nonni o'chirgan odam "Mol" deb javob bersa, Salat yo'qolib, Non qaytardi.
- **Qanday bo'ldi:** AI'ga bazadagi hozirgi ro'yxat yuboriladi. AI javobi faqat shu ro'yxatdagi taomlarni yangilaydi: o'zi taom qo'sha olmaydi va o'chira olmaydi.
- **Qayerda:** `MealServiceImpl.applyAnswer` (oldin `replaceItems`), `MealQuestions.currentJson`.

### 2. Taom qo'shilganda yoki nomi o'zgarganda savollar yangilanmasdi

- **Qanday edi:** AI faqat yangi taomni ko'rardi, savollar eski ro'yxatniki bo'lib qolardi.
- **Qanday bo'ldi:** shu AI so'rovining o'ziga butun ro'yxat ham beriladi va u yangi savollar qaytaradi. Faqat qo'shilgan yoki nomi o'zgargan taom yangilanadi, boshqalariga tegilmaydi. So'rovlar soni oshmagan.
- **Qayerda:** `MealAiServiceImpl.addItems`, `renameItem`.

### 3. Taom o'chirilgach javob boshqa taomga yozilardi

- **Qanday edi:** savol taomni tartib raqami bilan eslab qolardi. Osh o'chirilsa, "Choy qancha?" savolining javobi Nonga yozilardi.
- **Qanday bo'ldi:** o'chirilgan taomning savollari ketadi, qolganlari o'z taomida qoladi. AI chaqirilmaydi.
- **Qayerda:** `MealQuestions.itemRemoved`.

### 4. Qachon va nima haqida so'raladi

- **Qanday edi:** AI o'zi muhim deb bilganda so'rardi, tartibi tasodifiy edi. Foiz past bo'lsa ham savol chiqmasligi mumkin edi.
- **Qanday bo'ldi:** ishonch **80% dan past** taom so'raladi. Avval kaloriyaga eng ko'p ta'sir qiladigani. 80% va undan yuqori taom yoki grammi qo'lda kiritilgan taomning grammi so'ralmaydi.
- **Qayerda:** `MealQuestions.replace`, `prompts/food-analysis-system.txt`, sozlama `lifelog.meal.min-confidence`.

Ishonch = taomni tanish × grammni bilish. Masalan 75% × 50% = 38%.

### 5. Limitdan keyingi javob indamay tashlanardi

- **Qanday edi:** 2 marta aniqlashtirilgach savol baribir chiqardi, lekin javobi hech narsani o'zgartirmasdi.
- **Qanday bo'ldi:** ko'pi bilan **3 ta savol** beriladi ("Bilmayman" ham sanaladi). Limit tugasa savol chiqmaydi, chiqqan savolning javobi esa doim AI'ga boradi. Taom qo'shilsa yoki nomi o'zgarsa hisob noldan boshlanadi.
- **Qayerda:** `MealQuestions.current`, yangi ustun `meal.questions_asked`, sozlama `lifelog.meal.max-questions` (`max-clarification-rounds` olib tashlandi).

### 6. Tugmalar

- **Qanday edi:** gramm tugmasida faqat son bor edi: `200 g`. "Bilmayman" tanlov savollarida yo'q edi.
- **Qanday bo'ldi:** `Kichik likop · 200 g`, `O'rtacha · 300 g`, `Katta · 400 g`. "Bilmayman" hamma savolda bor. Uzun yozuvli tugmalar bittadan qatorga chiqadi, telefonda kesilmaydi.
- **Qayerda:** `MealCardRenderer`, `AiQuestion.optionLabels`.

### 7. Savol matni (bot)

- **Qanday edi:** `❓ Osh qancha edi?`
- **Qanday bo'ldi:** `🎯 Aniqroq hisoblash uchun savol:` va keyingi qatorda `❓ Osh qancha edi?`
- **Qayerda:** `messages_uz.properties`, `meal.question`.

### 8. AI ishlayotgan paytda ovqat o'zgarsa

- **Qanday edi:** kech kelgan AI javobi yangi tahrirning ustiga yozilardi.
- **Qanday bo'ldi:** savol javobi bo'lsa, AI natijasi tashlanadi va tahrir qoladi. Qo'shish yoki nom o'zgartirish bo'lsa, `409 MEAL_NOT_ACTIVE` qaytadi (botda "Bu karta eskirgan").
- **Qayerda:** `MealServiceImpl.applyAnswer`, `loadUnchanged`.

### 9. Donalab aytilgan ovqat

- **Qanday edi:** "2 ta somsa" uchun AI'ga gramm ishonchini kamida 75% qo'yish aytilgan edi.
- **Qanday bo'ldi:** kamida 85%. Soni aniq aytilgan, shuning uchun gramm so'ralmaydi.
- **Qayerda:** `prompts/food-analysis-system.txt`.

### 10. Baza

- Yangi migratsiya: `20261223_02.add_meal_questions_asked.yml` (`questions_asked int not null default 0`, rollback bor).
- `ai_raw_response` da endi AI'ning xom javobi emas, hozirgi taomlar va savollar turadi.
- `clarification_round` endi savollar to'plami raqami: ro'yxat yoki savollar yangilanganda oshadi.

## API: frontend nima qilishi kerak

| № | Oldin | Endi | Frontend ishi |
|---|-------|------|---------------|
| 1 | `currentQuestion.options` | qo'shimcha `optionLabels[]`, tartibi bir xil | Tugmada `optionLabels[i]` ni ko'rsating, javobda `optionIndex: i` yuboring |
| 2 | Tahrirdan keyin savol eskicha qolardi | `POST /items`, `PATCH /items/{position}`, `DELETE /items/{position}` javobida yangi `currentQuestion` kelishi mumkin | Har javobdan keyin savolni qayta chizing |
| 3 | "Bilmayman" ayrim savollarda edi | Hamma savolda | `POST /questions/{key}/skip` tugmasini doim ko'rsating |
| 4 | Birinchi savol kaliti `0` edi | `100` dan boshlanadi | Kalitni hisoblamang, `currentQuestion.key` ni qaytaring |
| 5 | Qo'shish va nom o'zgartirishda parallel tahrir tekshirilmasdi | `409 MEAL_NOT_ACTIVE` | `GET /meals/{id}` bilan qayta yuklang |

Endpoint yo'llari va so'rov tanalari o'zgarmagan. Eski frontend ham ishlayveradi.

## Cheklovlar

- "Bilmayman" foizni oshirmaydi: foiz faqat haqiqiy javobdan oshadi.
- Taom qo'shilsa yoki nomi o'zgarsa, oldin "Bilmayman" deyilgan savol yana berilishi mumkin.
- Savollarni AI yozadi: past foizli taom uchun savol qaytarmasa, savol chiqmaydi.
