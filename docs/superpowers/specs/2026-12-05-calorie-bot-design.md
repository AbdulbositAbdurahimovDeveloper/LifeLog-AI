# LifeLogAI — kaloriya hisoblovchi Telegram bot: dizayn

- **Sana:** 2026-12-05
- **Holat:** egasi tomonidan tasdiqlangan (2026-12-06)
- **Belgilar:**
  - **[Siz]** — loyiha egasining qarori.
  - **[Claude]** — Claude taklifi; egasi e'tiroz bildirmagan, lekin o'zgartirishi mumkin.
  - **[Builder]** — quruvchi o'zi hal qiladi.

---

## 1. Nima va nima uchun

Loyiha egasi va uning yaqinlari (yopiq, kichik guruh) uchun Telegram bot. Foydalanuvchi yegan taomi yoki mahsulotining rasmini (yoki matnini) yuboradi. Bot AI yordamida:

- undagi har bir taomni taniydi;
- kaloriya va oqsil/yog'/uglevodni baholaydi;
- har bir baho qanchalik ishonchli ekanini foizda ko'rsatadi;
- yetishmagan ma'lumotni (og'irlik, tarkib) tugma yoki yozma javob orqali so'raydi;
- saqlangan ovqatlarni kunlik hisobga qo'shib boradi.

Har bir foydalanuvchining maqsadi bor: **ozish, vaznni ushlab turish yoki semirish** [Siz]. Bot hamma narsani shu maqsadga mos kunlik normaga solishtirib ko'rsatadi.

Hozir faqat Telegram chat. Mini app keyin qo'shiladi [Siz].

## 2. Maqsadlar

- Rasm → taomlar ro'yxati, har biri bilan: gramm, kkal, oqsil/yog'/uglevod, ishonch foizi [Siz].
- AI aniq bilmagan narsani so'rash; javobdan keyin natija va ishonch yangilanadi [Siz].
- Kunlik jami va normaga nisbatan holat; tarix (rasmlar bilan); vazn kuzatuvi.
- Admin AI provayder va modelni Telegram ichidan, botni to'xtatmasdan, xavfsiz almashtiradi [Siz].
- Botdan foydalanish faqat admin ruxsati bilan [Siz].
- Har bir foydalanuvchi bo'yicha AI so'rovlari soni va taxminiy xarajatni ko'rish [Siz].
- Vaqt o'tishi bilan o'zimizning taomlar ma'lumoti to'plami yig'iladi [Siz].

## 3. Maqsad emas (hozir qilinmaydi)

- Mini app (lekin arxitektura unga tayyor bo'ladi — §12).
- Veb admin panel.
- Ovozli xabar, to'lovlar, ommaviy foydalanuvchilar.
- Tayyor ovqat bazasi (USDA va h.k.) va taomlar jadvalidan AI o'rniga foydalanish (§7.5).
- Bir provayder ishlamay qolganda boshqasiga avtomatik o'tish.
- Oqsil/yog'/uglevod uchun alohida kunlik normalar (faqat jami ko'rsatiladi).
- O'zbekchadan boshqa tillar (lekin qo'shish oson bo'ladi — §11).
- Prod deploy va devops (image, nginx sozlamasi, CI, zaxira) — egasi keyin o'zi hal qiladi [Siz].
- 18 yoshgacha bo'lganlar uchun norma va AI asosidagi shaxsiy tavsiyalar — keyinroq [Siz].

## 4. Anti-maqsadlar (texnik ishlasa ham muvaffaqiyatsizlik)

- Ishonch foizini "aniq o'lchov"dek ko'rsatish. U modelning o'z bahosi va bot buni yashirmaydi.
- API kalitlar biror joyda ko'rinishi: chatda, logda, bazada, xatolik xabarida.
- Begona odam botni ishlatib, egasi hisobiga AI xarajat qilishi.
- Model almashtirish noto'g'ri ketib, hamma foydalanuvchilar uchun bot ishlamay qolishi.
- Kimningdir eski tarixi o'z-o'zidan o'zgarib ketishi (masalan, taomlar jadvali yangilanganda).
- Xavfli darajada past kaloriya normasini tavsiya qilish.

## 5. Cheklovlar

- **Mavjud loyiha:** Spring Boot 4.2.0, Java 17, Maven. `pom.xml`da JPA, Liquibase, Spring Security, Spring MVC (`spring-boot-starter-webmvc`), PostgreSQL drayveri va Lombok bor. Shu stekda qolinadi.
- Spring Boot 4'da JSON uchun Jackson 3 (`tools.jackson.*` paketlari) ishlatiladi — Builder kod yozishdan oldin tekshirsin.
- Java 17: virtual threadlar yo'q; fon ishlari uchun oddiy `ThreadPoolTaskExecutor`.
- AI provayderlar va OpenRouter'ga HTTP so'rovlar uchun `WebClient` [Siz] (`spring-boot-starter-webclient`); ilova Spring MVC'da qoladi. Telegram — §10.1 dagi kutubxona orqali.
- Redis Docker'da [Siz]; vazifalari — §10.3.
- Telegram bilan faqat **webhook** orqali, long polling emas [Siz]. Egasining serveri va domeni bor, serverda nginx ishlaydi [Siz].
- Postgres Docker'da [Siz]; rasmlar S3-mos saqlashda, diskda emas: **Cloudflare R2** [Siz] (avval Docker'dagi MinIO edi).
- API kalitlar faqat `.env` / muhit o'zgaruvchilarida [Siz].
- Foydalanuvchilar bir necha kishi — yuqori yuklama talab qilinmaydi.

## 6. Yondashuvlar (ko'rib chiqilgan yo'llar)

### 6.1 Kaloriya qanday hisoblanadi

| Yo'l | Mazmuni | Afzalligi | Kamchiligi |
|---|---|---|---|
| A | AI jami kkalni o'zi aytadi | Eng oddiy | Gramm o'zgarsa AI'ga qayta so'rov; natija har safar biroz boshqacha |
| **B** | **AI: taom nomi, gramm, 100 g dagi kkal/O/Y/U, ishonch. Jamini dastur hisoblaydi** | Gramm o'zgarsa darhol, AI'siz, barqaror va arzon | AI'ning 100 g qiymatlariga bog'liq |
| C | Tayyor ovqat bazasi + AI | Eng barqaror | O'zbek taomlari bazalarda yomon qoplangan; to'ldirish katta ish |

**Tanlandi: B** [Siz]. Ustiga o'zimizning taomlar jadvali yig'iladi [Siz] — kelajakda C'ga o'tish uchun poydevor (§7.5).

### 6.2 AI provayderlar bilan ishlash

- A. Tayyor kutubxona (Spring AI) — ish vaqtida provayder almashtirish va token/narxni olish uchun noqulay.
- **B. O'z yengil adapterlarimiz** — **tanlandi** [Siz]. Egasining sababi: tayyor kutubxona bitta provayder bilan yaxshi ishlaydi, bizga esa o'zimizga kerakli yo'l kerak.

### 6.3 Admin panel

- **A. Telegram ichida: reply + inline tugmalar, sahifalash (oldingi/keyingi) bilan** — **tanlandi** [Siz].
- B. Thymeleaf veb-sahifa — rad etildi.
- C. Alohida React ilova — bu hajm uchun ortiqcha.

### 6.4 Infra

Claude long polling va diskda rasm saqlashni taklif qilgan edi. Egasi **webhook + Docker'dagi Postgres + Docker'dagi MinIO**ni tanladi [Siz]. MinIO'ning rasmiy Docker image'lari endi chiqarilmaydi, shuning uchun bir muddat Amazon S3 tanlandi; Amazon akkaunti topilmagach, yana lokal MinIO'ga qaytildi — Chainguard manba koddan yig'adigan bepul `chainguard/minio` image'i bilan [Siz; image tanlovi Claude]. Prod deploy keyinroq, egasining o'zi tomonidan [Siz].

Keyinroq (2026-12-09) MinIO ham olib tashlandi: rasmlar **Cloudflare R2**'da saqlanadi [Siz]. Eski rasmlarni MinIO'dan R2'ga egasi o'zi ko'chiradi (rclone) [Siz]. Kod S3 API ustida qoldi, shuning uchun faqat klient sozlamasi o'zgardi [Claude].

---

## 7. Funksiyalar

### 7.1 Kirish va rollar

- Rollar: `BLOCKED` (taqiqlangan), `USER`, `ADMIN` [Siz].
- Istalgan odam `/start` bosa oladi. Bot Telegram bergan ma'lumotlarni (telegram_id, username, ism, familiya, language_code) bazaga yozadi. Yangi odamning roli `BLOCKED` [Siz].
- `BLOCKED` odam hech qanday AI so'rovi qila olmaydi. Xabarlariga "Ruxsat kutilmoqda" deb javob beriladi, lekin tez-tez emas (soatda ko'pi bilan bir marta) [Claude].
- Yangi odam `/start` bosganda barcha adminlarga xabar ketadi: "Ism (@username, id) ruxsat so'rayapti" + [✅ Ruxsat berish] [❌ Rad etish] [Claude].
  - Rad etilgan odam qayta `/start` bossa, adminlarga qayta xabar ketmaydi. Admin uni keyin "👥 Odamlar"dan ochishi mumkin [Claude].
- Birinchi admin(lar) `ADMIN_TELEGRAM_IDS` env'dan olinadi. Ular har doim `ADMIN`; bot orqali ularning rolini pasaytirib bo'lmaydi [Claude].
- Rol har bir update'da bazadan tekshiriladi; `callback_data`ga ishonilmaydi [Claude].
- Ruxsat berilgan odamga xabar ketadi va profil to'ldirish boshlanadi (§7.2).

### 7.2 Profil va kunlik norma [Claude, egasi qabul qilgan]

Ruxsatdan keyin qisqa so'rovnoma (tugmalar yoki raqam yozish orqali):

1. Jins
2. Yosh
3. Bo'y (sm)
4. Vazn (kg)
5. Faollik (5 daraja)
6. Maqsad: ozish / ushlab turish / semirish

"Keyinroq" bilan o'tkazib yuborish mumkin — u holda faqat jami ko'rsatiladi, normasiz.

- **Norma:** Mifflin–St Jeor bo'yicha BMR × faollik koeffitsienti (1.2 / 1.375 / 1.55 / 1.725 / 1.9). Maqsad bo'yicha: ozish ×0.80, ushlab turish ×1.00, semirish ×1.15 [Claude].
- **Ozish normasining pastki chegarasi:** ayol 1200, erkak 1500 kkal [Claude]. Norma ko'rsatilganda "bu tibbiy maslahat emas" eslatmasi bo'ladi.
- Koeffitsientlar va pastki chegaralar `application.yaml`da sozlanadi, kodga qotirilmaydi — egasi keyin mutaxassis bilan maslahatlashib o'zgartiradi [Siz].
- **Yosh:** norma faqat 18 yosh va undan kattalar uchun hisoblanadi [Siz]. 18 yoshgacha bo'lgan foydalanuvchi ham botdan foydalanadi (ovqat kiritish, jami, tarix), faqat norma va "ozish" maqsadisiz; bot buni muloyim tushuntiradi [Claude].
- Foydalanuvchi normani qo'lda kiritishi mumkin. Qo'lda kiritilgan norma vazn o'zgarganda avtomatik qayta hisoblanmaydi. Pastki chegaradan past qo'lda kiritilgan norma ogohlantirish bilan qabul qilinadi [Claude].
- **Vaqt zonasi:** standart `Asia/Tashkent`, profilda o'zgartiriladi. "Kun" foydalanuvchining vaqt zonasida hisoblanadi.
- [👤 Profil] tugmasi: profilni ko'rish, maydonlarni o'zgartirish, norma, vaqt zonasi, kechki xulosa vaqti.

### 7.3 Ovqat kiritish

**Kirish turlari:**

1. **Rasm** (izohli yoki izohsiz) [Siz]. Telegram albomi (bir nechta rasm birga) bitta ovqat sifatida qabul qilinadi, ko'pi bilan 5 ta rasm — masalan, taom ikki tomondan yoki qadoqning old tomoni + tarkib jadvali [Claude]. Albom rasmlari `media_group_id` bo'yicha qisqa vaqt (~2 s) yig'ib olinadi va AI'ga bitta so'rovda yuboriladi.
2. **Matn**: "2 ta somsa va choy" [Claude, qabul qilingan].
3. **Qadoq tarkib jadvali (yorliq) rasmi** — AI 100 g dagi qiymatlarni yorliqdan o'qiydi, manba `LABEL`, ishonch yuqori; yeyilgan miqdor so'raladi [Claude, qabul qilingan].

**Oqim:**

1. Bot darhol "⏳ Tahlil qilinmoqda…" xabarini yuboradi. Natija tayyor bo'lgach shu xabar tahrirlanadi [Claude].
2. Rasm(lar) Telegram'dan yuklab olinadi (`getFile`), Cloudflare R2'ga yoziladi va AI'ga base64 ko'rinishida yuboriladi (bucket yopiq, provayder unga kira olmaydi).
3. AI javobi (§8.3) asosida `meal` `DRAFT` holatda saqlanadi va natija kartasi chiqadi:

```
🍚 Palov, ~300 g — 480 kkal (ishonch: 55%)
🥗 Salat, ~100 g — 60 kkal (ishonch: 60%)
Jami: 540 kkal · Oqsil 22 g · Yog' 25 g · Uglevod 64 g

❓ Palov qancha edi?
[200 g] [300 g] [400 g] [Boshqa…] [Bilmayman]

[✅ Yedim] [✏️ To'g'rilash] [❌ Bekor qilish]
```

4. **Savollar:**
   - **Gramm** savoliga javob (tugma yoki yozib) → dastur kkalni o'zi qayta hisoblaydi, AI chaqirilmaydi; porsiya ishonchi 100 bo'ladi.
   - **Boshqa savollar** (nima ekanligi, tarkibi: "mol yoki qo'y go'shti?") → AI qayta chaqiriladi: oldingi rasm, oldingi javob va foydalanuvchi javobi bilan [Claude].
   - "Bilmayman" → baho o'zgarmaydi.
   - AI qayta chaqiriladigan aniqlashtirish bosqichlari ko'pi bilan 2 ta (xarajat uchun) [Claude].
5. **✅ Yedim** (iste'mol qilganini tasdiqlash) → `SAVED`, kunlik jamiga qo'shiladi; javobda "Bugun: 1 240 / 2 200 kkal". Faqat tasdiqlangan ovqat jamiga kiradi [Siz]. **❌ Bekor qilish** → `CANCELLED`, jamiga kirmaydi [Siz].
6. **✏️ To'g'rilash** → taomni tanlash → [Gramm] [Nomi] [O'chirish]; shuningdek [➕ Taom qo'shish].
   - Nomi o'zgarsa yoki taom qo'shilsa → AI'ga arzon matnli so'rov (100 g qiymatlari uchun).
   - To'g'rilangan taom `user_corrected` belgisini oladi. Bu faqat signal: taomlar jadvalini "ishonchli" qilmaydi (§7.5).
7. Rasmda ovqat bo'lmasa — bot muloyim javob beradi, hech narsa saqlanmaydi (AI so'rovi esa xarajatda hisoblanadi).
8. 24 soat ichida saqlanmagan `DRAFT` avtomatik bekor qilinadi [Claude]. Bekor qilingan va o'chirilgan ovqatlar bazadan o'chirilmaydi: ular tarix va jamidan yashiriladi, rasmlari esa R2'da qoladi [Siz]. `/yordam`da rasmlar saqlanishi aytiladi. `food_reference.times_used` kamaytirilmaydi [Claude].
9. Ovqat turi (nonushta / tushlik / kechki ovqat / gazak) vaqtga qarab avtomatik qo'yiladi, to'g'rilash mumkin [Claude; vaqt oraliqlari — Builder].

**Ishonch foizi:**

- AI har bir taom uchun ikki ishonch beradi:
  - `identification_confidence` — bu qanday taom va 100 g qiymatlari qanchalik to'g'ri;
  - `portion_confidence` — gramm qanchalik to'g'ri.
- Ko'rsatiladigan foiz = identification × portion / 100 [Claude; formula keyin sozlanishi mumkin].
- Gramm foydalanuvchidan kelsa → portion = 100.
- UI'da "ishonch" deb yoziladi, "aniqlik" emas. `/yordam`da bu AI bahosi ekanligi tushuntiriladi.
- Kaloriya, jami va O/Y/U jami doim dastur tomonidan hisoblanadi; AI'ning jami raqamlariga ishonilmaydi.

### 7.4 Ko'rish: bugun, hafta, tarix, vazn, eslatma [Claude, qabul qilingan]

Pastki (reply) menyu: [📊 Bugun] [📅 Tarix] [⚖️ Vazn] [👤 Profil]; adminlarda qo'shimcha [⚙️ Admin] (bosilganda pastki menyu admin menyusiga almashadi — §7.6).

- **Bugun:** ovqatlar ro'yxati (tur bo'yicha), jami / norma, qolgan yoki (semirishda) yetishmayotgan kkal, O/Y/U jami.

```
📅 Bugun
Nonushta: 420 kkal · Tushlik: 780 kkal
Jami: 1 200 / 2 600 kkal (maqsad: semirish)
Yetishmayapti: 1 400 kkal
Oqsil 60 g · Yog' 40 g · Uglevod 150 g
```

- **Hafta:** har kun jami va normaga nisbati (matnli chiziqcha), o'rtacha.
- **Tarix:** kunma-kun, [⬅️ Oldingi kun] [Keyingi kun ➡️]. Ovqat bosilganda rasmi va tafsiloti chiqadi; o'chirish mumkin (yashirish — §7.3, 8-band).
- **Vazn:** `/vazn 72.5` yoki tugma orqali. Boshlang'ich vazndan va oxirgi 7 kundan o'zgarish ko'rsatiladi. Profil vazni yangilanadi va norma avtomatik qayta hisoblanadi (qo'lda kiritilmagan bo'lsa).
- **Kechki xulosa:** standart 21:00 (foydalanuvchi vaqtida). Profilda vaqtni o'zgartirish yoki o'chirish mumkin. Kun davomida saqlanmagan qoralamalar bo'lsa, xulosada ular [✅ Yedim] tugmasi bilan qayta ko'rsatiladi [Claude].
- Buyruqlar: `/start`, `/bugun`, `/hafta`, `/tarix`, `/vazn`, `/profil`, `/yordam`.

### 7.5 Taomlar jadvali [Siz: yig'ish; Claude: qoidalar]

- Har bir AI bahosidagi taom `canonical_name` bo'yicha `food_reference`ga yoziladi yoki uning `times_used` qiymati oshiriladi.
- `canonical_name` — AI beradi: inglizcha, kichik harf, birlik shaklda (`plov`, `samsa`, `lagman`) [Claude]. Bu keyin tashqi bazalar bilan moslashtirishni osonlashtiradi. Mukammal moslash (plov / osh / palov) v1 vazifasi emas.
- Manbalar: `AI` va `LABEL` [Claude].
  - Faqat `LABEL` (qadoq tarkib jadvalidan o'qilgan) → `trusted = true`, AI qiymatlarining ustidan yozadi.
  - Foydalanuvchi to'g'rilashi (nom, gramm) jadvalni "ishonchli" qilmaydi: nom o'zgarganda ham 100 g qiymatlari AI'dan keladi, gramm o'zgarishi esa jadvalga umuman ta'sir qilmaydi. To'g'rilashlar signal sifatida saqlanadi: `meal_item.user_corrected` va jadvalda `user_corrected_count`.
  - `AI` manba ishonchli yozuvning ustidan yozmaydi. Ishonchli yozuv yo'q bo'lsa, birinchi AI qiymatlari saqlanadi va faqat `times_used` oshadi.
  - Keyinroq (hozir emas): admin yozuvni tasdiqlashi (`ADMIN_VERIFIED`).
- **v1'da jadval faqat yig'iladi, AI javobini almashtirmaydi** [Claude]. Aks holda AI'ning bitta xato bahosi "haqiqat"ga aylanib takrorlanadi.
- Har bir `meal_item` o'z 100 g qiymatlarining nusxasini saqlaydi — jadval o'zgarsa ham tarix o'zgarmaydi [Claude].

### 7.6 Admin (Telegram ichida) [Siz]

**Tugmalar tartibi [Siz]:**

- [⚙️ Admin] bosilganda pastki **reply** menyu admin menyusiga almashadi: [🤖 Provayder] [🧠 Model] [👥 Odamlar] [📈 Statistika] [⬅️ Asosiy menyu].
- Bo'limlar ichidagi ro'yxatlar va amallar **inline** bo'ladi: provayder tanlash, modellar ro'yxati (sahifalangan), odamlar ro'yxati, odam kartasi va uni tahrirlash.

**Provayder va model — xavfsiz almashtirish:**

- Faqat `.env`da kaliti bor provayderlar ko'rsatiladi [Claude]. Kalitlar hech qachon ko'rsatilmaydi [Siz].
- Model ro'yxati provayderdan olinadi va sahifalanadi: [⬅️ Oldingi] [n/m] [Keyingi ➡️] [Siz], hamda [🔎 Qidirish] — model nomining bir qismini yozish orqali [Claude].
  - **OpenRouter:** `GET /api/v1/models`; faqat `architecture.input_modalities` ichida `image` bor modellar.
  - **OpenAI / Anthropic / Gemini:** o'z models API'lari. Rasm qo'llash ishonchli ko'rinmaydigan joyda sinov hal qiladi; Builder chat/vision bo'lmagan modellarni (embedding, tts va h.k.) nom bo'yicha chiqarib tashlashi mumkin.
- Tanlangan model **nomzod** bo'ladi. Faol model hamma uchun ishlashda davom etadi [Siz].
- [🧪 Sinab ko'r] → shu admin uchun **sinov rejimi**: uning yuborgan rasmlari nomzod model orqali ishlaydi, qolgan hamma — faol model orqali [Siz]. Sinov rejimida har bir javob tagida "🧪 nomzod: provider/model" belgisi bo'ladi.
- Kamida bitta muvaffaqiyatli sinovdan keyin (javob kelgan va JSON to'g'ri) [✅ Faollashtir] chiqadi [Claude]. Bosilganda nomzod hamma uchun faol bo'ladi va sinov rejimi yopiladi. [❌ Bekor] — nomzod tashlanadi, faol model o'zgarmaydi.
- Kim, qachon, qaysi modelga almashtirgani yoziladi.

**Odamlar:**

- Inline sahifalangan ro'yxat: ism, username, rol, oxirgi faollik.
- Odam bosilganda inline karta: Telegram ma'lumotlari, rol, profil qisqacha, AI so'rovlari statistikasi [Siz].
- Kartadagi tahrirlash tugmalari: [User qilish] [Admin qilish] [Taqiqlash] va [Kunlik limit] — shu odamga alohida limit qo'yish [Claude].
- Env adminlarni o'zgartirib bo'lmaydi; oxirgi adminni olib tashlab bo'lmaydi [Claude].

**Statistika [Siz]:**

- Har foydalanuvchi bo'yicha: AI so'rovlari soni (bugun / shu oy / jami), tokenlar, taxminiy xarajat ($).
- Umumiy jami va model bo'yicha.
- **Narx** [Siz: jadvalda saqlash va har kuni tekshirish; Claude: manba — OpenRouter API, chunki u provayderlarning o'z narxini ustama qo'ymasdan beradi]:
  - Har kuni belgilangan vaqtda (masalan 03:00) OpenRouter `GET /api/v1/models`dan narxlar olinadi. Narx o'zgarmagan bo'lsa hech narsa qo'shilmaydi; o'zgargan bo'lsa `ai_model_price`ga yangi `effective_from` sanasi bilan qator qo'shiladi, eskisi tarixda qoladi.
  - To'g'ridan-to'g'ri OpenAI / Anthropic / Gemini modellari OpenRouter'dagi mos model bilan solishtiriladi (masalan `gpt-4o` → `openai/gpt-4o`). Mos model topilmasa, admin narxni qo'lda kiritadi (manba `ADMIN`).
  - Har bir AI so'rovining xarajati so'rov paytidagi narx bilan hisoblanib, `ai_usage_log`ga yoziladi. Keyin narx o'zgarsa, eski xarajatlar o'zgarmaydi.
  - Narx noma'lum bo'lsa ham token soni saqlanadi, xarajat "—" bo'lib turadi.
  - OpenRouter balansini to'ldirishdagi komissiya (karta bilan 5.5%) so'rov narxiga kirmaydi; statistikada bu haqda izoh bo'ladi [Claude].

**Admin bildirishnomalari [Claude]:**

- Yangi ruxsat so'rovi.
- AI xatolari (10 daqiqada ko'pi bilan bir marta).

**Kunlik limit [Claude]:** har bir foydalanuvchiga kuniga N ta AI so'rov (standart 50, `.env`da sozlanadi); adminlarga cheklov yo'q. Tasodifiy katta xarajatdan himoya. Limitga yetganda foydalanuvchiga xabar beriladi. Admin odam kartasidan shaxsiy limit qo'yishi mumkin.

---

## 8. AI qatlami

### 8.1 Interfeys

Bitta port (nomi — Builder):

- **Kirish:** rasmlar ro'yxati (bayt + mime, 1–5 ta) yoki matn, kontekst (oldingi javob, foydalanuvchi javobi), til.
- **Chiqish:** tahlil natijasi (§8.3) + usage (kirish/chiqish tokenlari, xarajat bo'lsa, kechikish).

### 8.2 Adapterlar [Siz: o'zimiz yozamiz]

- `OpenAiCompatibleAdapter` — **OpenAI va OpenRouter** (Chat Completions; rasm `image_url` data URL sifatida). Base URL va kalit provayderga qarab tanlanadi.
- `AnthropicAdapter` — Messages API, base64 rasm bloki.
- `GeminiAdapter` — `generateContent`, `inline_data`.
- HTTP: Spring `WebClient` [Siz]. Timeout ~60 s; 5xx yoki timeout bo'lsa bir marta qayta urinish.
- Qaysi adapter va model ishlatilishi har so'rovda `ai_settings`dan o'qiladi (sinov rejimidagi admin uchun — nomzod).
- **Strukturali javob:** provayder JSON sxema / strukturali chiqishni qo'llasa — undan foydalaniladi, aks holda prompt orqali JSON so'raladi. Javob har doim validatsiya qilinadi; buzuq JSON bo'lsa bir marta "JSONni tuzat" bilan qayta so'raladi [Claude].
- Ikkala urinish ham muvaffaqiyatsiz bo'lsa: foydalanuvchiga "AI hozir javob bermayapti, birozdan keyin urinib ko'ring", adminlarga bildirishnoma.

### 8.3 AI javobi shakli (taxminiy; aniq sxema — Builder)

```json
{
  "is_food": true,
  "kind": "DISH | PACKAGED | LABEL",
  "items": [
    {
      "name": "Palov",
      "canonical_name": "plov",
      "grams": 300,
      "grams_source": "ESTIMATED | LABEL | USER",
      "per_100g": { "kcal": 160, "protein": 5, "fat": 7, "carbs": 20 },
      "identification_confidence": 85,
      "portion_confidence": 45
    }
  ],
  "questions": [
    { "item_index": 0, "type": "GRAMS", "text": "Palov taxminan qancha edi?", "options": [200, 300, 400] },
    { "item_index": 0, "type": "CHOICE", "text": "Go'shti qanday edi?", "options": ["Mol", "Qo'y", "Tovuq"] }
  ],
  "note": "ixtiyoriy qisqa izoh"
}
```

- Prompt nomlar va savollarni foydalanuvchi tilida (hozir o'zbek, lotin) yozishni talab qiladi; ishonch 0–100.
- Savol turlari: `GRAMS` (tugmalar + [Boshqa…] + [Bilmayman]), `CHOICE` (AI bergan variantlar + [Boshqa…]), `TEXT` (erkin javob).

### 8.4 Xarajat hisobi

Har bir AI chaqiruvi `ai_usage_log`ga yoziladi: foydalanuvchi, provayder, model, maqsad (`ANALYZE` / `CLARIFY` / `RENAME` / `TEST`), kirish/chiqish tokenlari, xarajat, kechikish, muvaffaqiyat yoki xato kodi, `meal_id`.

---

## 9. Ma'lumotlar modeli (Liquibase bilan)

Taxminiy jadvallar; aniq ustun nomlari, turlari va indekslar — Builder.

| Jadval | Mazmun |
|---|---|
| `app_user` | telegram_id (unique), username, ism, familiya, Telegram language_code, rol, ui_language (`uz`), timezone, kechki xulosa vaqti / yoqilganmi, suhbat holati (state + jsonb payload), access_requested_at, access_decided_by / at, shaxsiy kunlik AI limiti (ixtiyoriy), last_seen_at |
| `user_profile` | jins, tug'ilgan yil, bo'y, vazn, faollik, maqsad, kunlik norma, norma qo'lda kiritilganmi |
| `weight_log` | user, vazn, vaqt |
| `meal` | user, status (`DRAFT` / `SAVED` / `CANCELLED` / `DELETED`), ovqat turi, kirish turi (`PHOTO` / `TEXT` / `LABEL`), eaten_at (UTC) + local_date, izoh, AI xom javobi (jsonb), provayder / model, aniqlashtirish bosqichi, bot xabari id'si |
| `attachment` | har qanday fayl [Siz: umumiy nom]: turi (`PHOTO`, keyin `VOICE`, `DOCUMENT`…), S3 kaliti, mime, hajmi, Telegram file_id / file_unique_id, media_group_id, kim yuklagan, vaqt |
| `meal_attachment` | meal ↔ attachment bog'lanishi, tartib raqami [Claude] |
| `meal_item` | meal, nom, canonical_name, gramm, gramm manbasi, 100 g dagi kkal/O/Y/U (nusxa), ikki ishonch, user_corrected, food_reference_id |
| `food_reference` | canonical_name (unique), ko'rinadigan nom, 100 g qiymatlari, manba, trusted, times_used, user_corrected_count, oxirgi model, vaqtlar |
| `ai_settings` | bitta qator: faol provayder/model, nomzod provayder/model, nomzod sinovdan o'tganmi, kim/qachon o'zgartirgan |
| `ai_model_price` | provayder, model, 1M kirish / chiqish token narxi, manba (`OPENROUTER` / `ADMIN`), `effective_from` (narx qaysi kundan amal qiladi), oxirgi tekshirilgan vaqt — narx tarixi saqlanadi |
| `ai_usage_log` | §8.4 |
| `telegram_update` | update_id (PK) — webhook takrorlarini oldini olish; N kundan keyin tozalanadi |

- Fayllar `attachment`da bir marta saqlanadi. Ularni ishlatadigan har bir jadval o'z bog'lovchi jadvali orqali ulanadi (masalan, keyin `weight_log_attachment`). Shunda tashqi kalitlar (FK) saqlanadi va yangi funksiya qo'shilganda `attachment` o'zgarmaydi [Claude].
- Admin sinov rejimi `app_user`da maydon yoki alohida jadval sifatida — Builder.
- Suhbat holati (masalan "gramm kutilmoqda: meal_item 42", "profil: bo'y kutilmoqda") bazada saqlanadi — ilova qayta ishga tushsa yo'qolmaydi [Claude].

---

## 10. Infra va xavfsizlik

### 10.1 Telegram webhook [Siz]

- `POST /telegram/webhook`. `setWebhook`da `secret_token` beriladi; har bir so'rovda `X-Telegram-Bot-Api-Secret-Token` sarlavhasi tekshiriladi.
- Update darhol `telegram_update`ga yoziladi (takror bo'lsa tashlanadi), ishlov fon ipiga beriladi va Telegram'ga darhol 200 qaytariladi. Sababi: AI 10–60 s olishi mumkin, Telegram esa sekin javobda update'ni qayta yuboradi.
- Bitta foydalanuvchining update'lari ketma-ket ishlanadi (poyga holatlari bo'lmasligi uchun); turli foydalanuvchilar parallel [Claude].
- Ilova ishga tushganda `setWebhook` (url, secret, `allowed_updates: [message, callback_query]`) chaqiriladi.
- `callback_data` ≤ 64 bayt: uzun model nomlari o'rniga qisqa id yoki indekslar ishlatiladi.
- Telegram bilan ishlash uchun `telegrambots` 10.4.0 kutubxonasi (`telegrambots-meta` + `telegrambots-client`, Jackson 3) [Siz]. U tayyor DTO'lar, yuborish metodlari va tugma builder'larini beradi. Webhook'ni esa o'zimizning controller qabul qiladi: secret tekshiruvi, takroriy update'larni tashlash va har foydalanuvchi uchun ketma-ketlik kerak. Avval Claude o'z `WebClient` klientini taklif qilgan edi; egasi kutubxonani tanladi.

### 10.2 Spring Security

Veb admin yo'q. Webhook yo'li secret-token filtri bilan ochiq, healthcheck ochiq, qolgan hamma narsa yopiq. Starter standart holatda hammasini yopadi — webhook uchun ruxsat aniq berilishi kerak.

### 10.3 Docker Compose va ishga tushirish [Siz]

- **Bu ish doirasida:** `docker-compose.yml` dev servislari uchun (fayl tayyor):
  - Postgres 18 — host port 5433 (5432 mahalliy PostgreSQL 16 da band);
  - Redis — yangi konteyner yaratilmaydi: kompyuterdagi mavjud `redis` konteyneri (7.4, port 6379) ishlatiladi [Siz]. Boshqa loyihalardan ajratish uchun alohida DB raqami (`REDIS_DATABASE=1`) va `lifelog:` kalit prefiksi [Claude];
  - rasmlar uchun konteyner yo'q: ular Docker'da emas, Cloudflare R2'da (quyida).
- Ilova IntelliJ'dan ishga tushiriladi va `.env`ni `spring.config.import: optional:file:.env[.properties]` orqali o'qiydi [Claude]. Webhook uchun tunnel (cloudflared yoki ngrok).
- **Redis vazifalari** [Siz: Redis; Claude: vazifalar]: albom rasmlarini ~2 s yig'ish (`media_group_id`), bitta foydalanuvchi update'larini ketma-ket ishlash uchun qulf, kunlik AI limiti hisoblagichlari, provayder model ro'yxati keshi (sahifalash uchun), bildirishnomalarni cheklash (throttle). Doimiy ma'lumotlar (suhbat holati, ovqatlar, update takrorlari) Postgres'da qoladi.
- **Prod deploy bu ish doirasida emas** [Siz]: egasi keyin o'zi aytadi. Ma'lum fakt: serverda nginx bor [Siz], shuning uchun Caddy ishlatilmaydi. Ilova reverse proxy ortida ishlashga tayyor bo'lishi kerak (`X-Forwarded-*` sarlavhalari; webhook URL `APP_BASE_URL`dan olinadi).
- **Dev uchun alohida test bot** (BotFather'dan) [Claude]: bitta botda faqat bitta webhook bo'ladi, aks holda dev prod'ni buzadi.
- **Rasm saqlash: Cloudflare R2, S3 API orqali** [Siz]:
  - Yopiq bucket, R2'da oldindan yaratilgan; ommaviy kirish yo'q. Ilova bucket yaratmaydi: ishga tushganda faqat `headBucket` bilan ulanishni tekshiradi va xato bo'lsa ogohlantirish yozadi [Claude].
  - Kalit: `users-{userId}-{yyyy}-{MM}-{dd}-{epochMillis}.jpg` (sana UTC, oxirida `long` millisekund) [Siz]. 2026-12-09 gacha kalit `users/{userId}/{yyyy}/{MM}/{attachmentId}.jpg` edi; eski rasmlar eski kaliti bilan qoladi, kalit har bir `attachment` qatorida saqlanadi.
  - Klient: AWS SDK for Java v2 (`software.amazon.awssdk:s3`) [Claude]: `endpointOverride` (`https://<R2_ACCOUNT_ID>.r2.cloudflarestorage.com`), region `auto`, path-style, `WHEN_REQUIRED` checksum. Kalitlar `.env`dan `StaticCredentialsProvider` orqali, standart qiymatlarsiz.
  - Sozlamalar `r2.*` prefiksida (`R2Prop` record, `@NotBlank`), muhit o'zgaruvchilari: `R2_ACCOUNT_ID`, `R2_ACCESS_KEY_ID`, `R2_SECRET_ACCESS_KEY`, `R2_BUCKET`. API token faqat shu bucket'ga Object Read & Write huquqi bilan bo'lsin; rasmlar o'chirilmaydi [Claude].
  - SDK xatolari `StorageException`ga o'raladi: xabarda amal, kalit, xato turi va status bor, maxfiy qiymat yo'q [Claude].
### 10.4 Maxfiy ma'lumotlar

- `.env` gitignore'da; `.env.example` (qiymatsiz) repoda. Ikkalasi ham yaratilgan.
- O'zgaruvchilar (`.env.example`da):
  - Telegram: `TELEGRAM_BOT_TOKEN`, `TELEGRAM_WEBHOOK_SECRET`, `APP_BASE_URL`, `ADMIN_TELEGRAM_IDS`;
  - AI: `OPENAI_API_KEY`, `ANTHROPIC_API_KEY`, `GEMINI_API_KEY`, `OPENROUTER_API_KEY`, `AI_DAILY_LIMIT_PER_USER`;
  - servislar: `POSTGRES_*`, `REDIS_*`, `R2_*`.
- Kalitlar va rasm base64'lari hech qachon logga yozilmaydi. Provayder xatolik javoblari foydalanuvchiga ko'rsatilmaydi.

---

## 11. Til [Siz: hozir faqat o'zbekcha, keyin qo'shish oson bo'lsin]

- Barcha bot matnlari `messages_uz.properties`da (Spring `MessageSource`), lotin yozuvida [Claude]. Kodda matn qotirilmaydi.
- `app_user.ui_language` (standart `uz`). Yangi til = yangi fayl + profilda tanlash tugmasi.
- AI promptiga til uzatiladi.

## 12. Mini app'ga tayyorgarlik (hozir qurilmaydi)

- Domen servislari (ovqat, profil, statistika, AI) Telegram qatlamidan alohida; Telegram handlerlari faqat ularni chaqiradi.
- Keyin: REST API + Telegram WebApp `initData` tekshiruvi; rasmlar R2 presigned URL orqali.

## 13. Builder'ga qoldirilganlar

- Paket tuzilishi, klass nomlari, aniq promptlar va JSON sxema.
- Ovqat turi vaqt oraliqlari, sahifa hajmi (masalan 8 ta), xabar matnlari.
- Test strategiyasi: hisob-kitob, norma va ishonch uchun unit testlar; adapterlar uchun soxta HTTP; Postgres uchun Testcontainers; saqlash uchun `S3Client` mock qilinadi (haqiqiy R2'ga so'rov yuborilmaydi).
- `telegram_update` tozalash muddati.
