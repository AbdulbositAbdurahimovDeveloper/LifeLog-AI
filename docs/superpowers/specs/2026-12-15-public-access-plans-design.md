# LifeLogAI — ommaga ochish, tariflar va token limiti: dizayn

- **Sana:** 2026-12-15
- **Holat:** amalga oshirilgan (branch `feat/public-access-plans`), yakuniy tekshiruvdan keyin
- **Belgilar:** **[Siz]** — egasining qarori, **[Claude]** — taklif (o'zgartirish mumkin), **[Builder]** — quruvchi hal qiladi
- **Bog'liq:** web (auth + REST API) alohida, keyingi loyiha. Bu hujjat faqat birinchi bosqich: botni ommaga ochish va limitlar.

## 1. Nima va nima uchun

Bot hozir yopiq: yangi odam admin tasdiqlamaguncha hech narsa qila olmaydi. Uni ommaga ochamiz: **tasdiqlash yo'q**, har kim kiradi va bepul tarifda cheklangan AI bilan ishlaydi [Siz]. AI xarajati nazoratda qolishi uchun limit **token** bilan o'lchanadi, chaqiruv yoki rasm soni bilan emas [Siz]. Foydalanuvchilar ko'payganda pullik obunaga o'tiladi, shuning uchun tarif tushunchasi hozirdan bo'ladi [Siz]. **To'lov va obunani sotish hozir qilinmaydi**, faqat unga yo'l ochib qo'yiladi [Siz].

## 2. Maqsadlar

- Yangi odam avtomatik `USER` + `FREE` tarifi bo'ladi, admin xabari va tasdiqlash yo'q [Siz].
- FREE: kuniga **10 000 token** [Siz]. Bu taxminan 2–3 ta rasm.
- Barcha FREE foydalanuvchilar uchun umumiy kunlik chegara, boshida **100 000 token** [Siz]; admin uni kodni o'zgartirmasdan (botdagi admin menyusidan) o'zgartiradi [Siz].
- Tasdiqlangan/pullik tariflar ham limitga ega (token bo'yicha) [Siz]; admin bitta odamga alohida limit qo'ya oladi.
- Tarif + amal qilish muddati ma'lumotlar bazasida bor: keyin to'lov shu ikki maydonni o'zgartirishi yetarli [Siz].
- Hisob bitta joyda yuritiladi, shunda bot ham, keyingi web ham bir xil limitga bo'ysunadi.
- AI'ga yuboriladigan rasm 1024 px gacha kichraytiriladi (token tejash) [Claude].

## 3. Maqsad emas

- To'lov, to'lov tizimi integratsiyasi, obuna sotish oqimi, hisob-faktura, `subscription`/`payment` jadvallari.
- Web auth va REST API (keyingi loyiha).
- Rasmni webp qilish: token kamaytirmaydi, shuning uchun bu hujjatda yo'q.
- Tarif narxlari, `PRO` ning aniq limiti: tarif jadvalida bo'ladi, qiymatni egasi keyin belgilaydi.

## 4. Anti-maqsadlar

- Begona odamlar botni ishlatib egasi hisobiga cheksiz AI xarajat qilishi (umumiy chegara aynan shuning uchun).
- Umumiy chegara tugaganda hamma narsaning to'xtashi: faqat FREE'ning **AI** qismi to'xtaydi; profil, tarix, vazn, pullik odamlar ishlayveradi.
- Rad etilgan (taqiqlangan) odamning qaytib kirib ketishi: `BLOCKED` o'zgarmaydi.
- Eski tarixga tegib ketish: mavjud ovqat, vazn, profil ma'lumotlari o'zgarmaydi.

## 5. Cheklovlar

- Stek: Spring Boot 4.2, Java 17, Postgres, Redis (limit hisoblagichlari uchun), Liquibase. Kod uslubi `docs/superpowers/code-style.md` bo'yicha.
- Telegram kodiga imkon qadar tegilmaydi. Tegiladigan joylar §7 da sanalgan.
- Token AI javobidan **keyin** ma'lum bo'ladi, shuning uchun limit yumshoq: tekshiruv AI'dan oldin, hisobga qo'shish keyin. Oxirgi so'rov limitdan biroz oshishi mumkin [Siz tushuntirilgan].

## 6. Yondashuvlar

| Yo'l | Mazmuni | Natija |
|---|---|---|
| A | `Role` + har bir odamga alohida limit | Eng oson, lekin obunaga o'tganda hammasini qayta yozish kerak |
| **B** | **`plan` jadvali + `AppUser.plan` + `planExpiresAt`; `Role` faqat ruxsat uchun** | **Tanlandi** [Siz]. To'lov keyin bitta metod bo'ladi |
| C | To'liq billing jadvallari hozirdan | Ortiqcha: to'lov tizimi noma'lum, maydonlar taxmin bo'ladi |

## 7. Dizayn (B)

### 7.1 Ma'lumotlar modeli

- Yangi `plan` jadvali: `code` (`FREE`, `PRO`...), `daily_token_limit`, `max_photos_per_message`, `active`. Boshlang'ich qator: `FREE` — 10 000 token, 1 rasm. `PRO` qatori ham yaratiladi, limiti [Builder: FREE'dan katta, masalan 200 000] — egasi keyin o'zgartiradi, hozir hech kimga berilmaydi.
- `AppUser`: yangi `plan` (FK, default `FREE`) va `planExpiresAt` (null = muddatsiz). Muddat o'tgan bo'lsa **samarali tarif** `FREE` (alohida job kerak emas, o'qishda hisoblanadi).
- `AppUser.dailyAiLimit` endi **token** ma'nosida (null = tarif limiti). Eski qiymatlar chaqiruv sonida edi, shuning uchun migratsiyada hammasi `null` qilinadi.
- Yangi `app_setting` jadvali (kalit/qiymat): birinchi kalit `free_pool_daily_tokens` = 100 000. Keyin web admin ham o'sha jadvalni o'qiydi.
- `Role`: `BLOCKED`, `USER`, `ADMIN` o'zgarmaydi. `BLOCKED` endi faqat taqiqlangan odam degani.

### 7.2 Kirish (tasdiqlashni olib tashlash)

- `UserServiceImpl.upsertFromTelegram`: yangi odam `USER` (+ `FREE`) bo'ladi; env-adminlar avvalgidek `ADMIN`.
- `AccessGateImpl`: yangi odamlar uchun adminga so'rov yuborish to'xtatiladi. `BLOCKED` odamga eski "ruxsat yo'q" xabari qoladi.
- Admin menyusidagi "kutayotganlar" ko'rinishi endi bo'sh bo'ladi; uni olib tashlash yoki qoldirish [Builder].
- **Migratsiya:** `BLOCKED` bo'lib, qarori yo'q (`access_decided_at IS NULL`) odamlar → `USER`. Rad etilganlar `BLOCKED` qoladi.

### 7.3 Token hisobi va limit (`DailyLimitService`)

- **Hisobga qo'shish:** `AiUsageServiceImpl.record` yozgandan keyin `inputTokens + outputTokens` ni Redis'ga qo'shadi: odam kaliti (odamning vaqt zonasi kuni bo'yicha, avvalgi `lifelog:ai-limit:` kabi) va, odam samarali tarifi `FREE` bo'lsa, umumiy kalit (`Asia/Tashkent` kuni). Muvaffaqiyatsiz chaqiruv ham token sarflagan bo'lsa hisobga kiradi.
- **Tekshiruv:** `FoodAnalyzer` (hozir `tryConsume` chaqiradigan yagona joy, `FoodAnalyzer.java:51`) endi "byudjet bormi?" deb so'raydi. Rad etish sharti: odam ishlatgani ≥ uning limiti **yoki** (FREE bo'lsa) umumiy ishlatilgan ≥ `free_pool_daily_tokens`. `DailyLimitExceededException` o'sha joyda qoladi, lekin sababni ajratadi (shaxsiy limit / umumiy chegara) — foydalanuvchiga mos xabar uchun.
- Adminlar uchun limit yo'q (avvalgidek).
- **Rasm soni:** `plan.max_photos_per_message` dan ortiq rasm (albom) kelsa, ortiqchasi qabul qilinmaydi va foydalanuvchiga aytiladi. Hozirgi `meal.max-photos: 5` yuqori chegara bo'lib qoladi.
- **Rasm kichraytirish:** AI'ga ketadigan nusxa uzun tomoni 1024 px gacha (R2'dagi asl rasm o'zgarmaydi). Joyi: `AttachmentServiceImpl.imagesForMeal` va `MealIntakeServiceImpl` dagi `ImageInput` yasash [Builder].
- Qolgan limit foydalanuvchiga ko'rsatiladigan joylar (`remaining`) token hisobiga o'tadi.

### 7.4 Admin boshqaruvi (Telegram)

- Admin menyusiga bitta tugma: "FREE umumiy limit" — joriy qiymat va bugungi sarf ko'rinadi, yangi qiymat yoziladi (`app_setting` ga). Bu yangi `UserState` talab qilishi mumkin [Builder].
- Mavjud "odamga limit qo'yish" (`ADMIN_USER_LIMIT`) token ma'nosiga o'tadi; kartadagi matn ("chaqiruv" → "token") yangilanadi.
- Odam kartasida samarali tarif va muddat ko'rinadi; tarifni qo'lda o'zgartirish (to'lovsiz sinash va keyingi qo'lda berish uchun) — [Builder: minimal, bitta tugma yoki keyinroq].

### 7.5 Obunaga tayyorlik (hozir qurilmaydi)

Keyin to'lov tizimi tanlangach kerak bo'ladigan narsa: to'lov muvaffaqiyatli bo'lganda `AppUser.plan` va `planExpiresAt` ni qo'yadigan bitta servis metodi. Qolgani (limit, tekshiruv, admin ko'rinishi) tayyor bo'ladi. To'lov jadvallari shu paytda qo'shiladi.

## 8. Test va tekshirish

Egasining qoidasi bo'yicha yangi test yozilmaydi (xotira: "no new tests"). Tekshiruv: kompilyatsiya + mavjud test to'plami + qo'lda ssenariy (yangi odam kiradi → rasm yuboradi → limitga yetadi → umumiy chegarani pasaytirib FREE to'xtashini ko'rish).

## 9. Builder'ga qoldirilgan va qilingan qo'shimcha qarorlar

- `PRO` limiti, "kutayotganlar" ko'rinishining taqdiri, tarifni qo'lda o'zgartirish tugmasi, rasm kichraytirishning aniq joyi, yangi `UserState`.
- **[Claude] qarorlari:** umumiy chegara kuni `Asia/Tashkent`; muddat o'tishi o'qishda hisoblanadi (job yo'q); FREE'da 1 rasm/xabar; limit tugaganda profil/tarix/vazn ishlayveradi.
