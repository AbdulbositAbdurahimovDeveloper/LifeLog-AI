# LifeLogAI — Kaloriya AI

Ovqat kaloriyasini hisoblaydigan Telegram bot. Foydalanuvchi ovqat rasmini, matnini yoki tarkib jadvalini
yuboradi. AI taomlarni aniqlaydi, grammini va 100 g dagi qiymatini baholaydi. Bot esa kunlik kaloriya,
vazn va kunlik normani yuritadi. Bot interfeysi o'zbek tilida (lotin yozuvi).

## Imkoniyatlar

### Foydalanuvchi uchun

- **Ovqat qo'shish.** Rasm (albomda 5 tagacha), matn yoki tarkib jadvali yuboriladi. AI taomlarni,
  grammni, kaloriya va makronutrientlarni (oqsil, yog', uglevod) baholaydi.
- **Aniqlashtiruvchi savollar.** Ishonchi 80% dan past taomlar bo'yicha eng ko'pi bilan 3 ta savol beriladi:
  gramm (tayyor variantlar bilan), tanlov yoki erkin javob. Ro'yxat tahrirlansa, savollar yangilanadi.
- **Qoralama karta.** «✅ Yedim» ovqatni saqlaydi, «✏️ To'g'rilash» taom, gramm, nom yoki ovqat turini
  o'zgartiradi, «❌ Bekor qilish» qoralamani o'chiradi. Saqlanmagan qoralama 24 soatdan keyin bekor bo'ladi.
- **Bir xabarda bir necha ovqat.** «Nonushtaga ..., tushlikka ...» kabi matn har bir ovqat uchun alohida
  karta bo'lib chiqadi. Ovqat vaqti aytilmasa, tur soatga qarab belgilanadi: 05–11 nonushta, 11–16 tushlik,
  16–22 kechki ovqat, qolgan vaqt gazak.
- **Bugun / Hafta / Tarix.** Kun kartasi rasm ko'rinishida chiqadi. Tarixda kunlar orasida yurish,
  ovqatni ochib ko'rish mumkin.
  «💬 Faqat xabarni o'chirish» ovqatga tegmaydi, «🗑 Ovqatni tarixdan o'chirish» tasdiq so'rab, ovqatni tarix
  va kun hisobidan chiqaradi.
- **Vazn.** Vazn yozib boriladi. Profilda vazn o'zgarsa, bot xatoni to'g'rilashmi yoki yangi o'lchovmi deb so'raydi.
- **Profil va norma.** Jins, yosh, bo'y, vazn, faollik va maqsad kiritiladi. Kunlik norma Mifflin-St Jeor
  formulasi bilan hisoblanadi yoki qo'lda kiritiladi.
- **Kechki xulosa.** Foydalanuvchi vaqti bilan soat 21:00 da kun natijasi rasm bilan keladi. Saqlanmagan
  qoralamalarni shu yerning o'zida «Yedim» qilish mumkin. Xulosani profildan o'chirib qo'yish mumkin.

### Admin uchun

- **Kirish ruxsati.** Yangi foydalanuvchi adminga so'rov yuboradi. Admin «Ruxsat berish» yoki
  «Rad etish» tugmasini bosadi.
- **🤖 Provayder / 🧠 Model.** AI provayderi va modeli tanlanadi. Yangi model avval nomzod bo'ladi:
  rasm yuborib sinaladi, keyin tasdiqlanadi.
- **👥 Odamlar.** Umumiy ko'rinish rasmi, har bir odamning kartasi, rolni o'zgartirish, taqiqlash va kunlik
  AI limitini belgilash.
- **📈 Statistika.** AI so'rovlari soni va narxi: bugun, shu oy, jami va foydalanuvchilar bo'yicha.

### Bot buyruqlari

| Buyruq           | Menyu tugmasi | Vazifasi                                    |
|------------------|---------------|---------------------------------------------|
| `/start`         | —             | Boshlash, yangi foydalanuvchi uchun so'rov  |
| `/bugun`         | 📊 Bugun      | Bugungi kun kartasi                         |
| `/hafta`         | —             | Haftalik hisobot                            |
| `/tarix`         | 📅 Tarix      | Kunlar bo'yicha tarix                       |
| `/vazn [72.5]`   | ⚖️ Vazn       | Vaznni ko'rish yoki yozish                  |
| `/profil`        | 👤 Profil     | Profil va kunlik norma                      |
| `/yordam`        | —             | Yordam (`/help` ham ishlaydi)               |
| —                | ⚙️ Admin      | Admin menyusi (faqat adminlarga)            |

## Texnologiyalar

- Java 17, Spring Boot 4.2 (Web MVC, Data JPA, Security, Scheduling)
- PostgreSQL 18 va Liquibase migratsiyalari
- Redis: albom rasmlarini yig'ish, kunlik AI limiti hisoblagichi va model katalogi keshi uchun
- Cloudflare R2 (S3-mos): rasmlarni saqlash uchun (AWS SDK v2)
- Telegram: webhook orqali, `telegrambots` 10.4
- AI: OpenAI, OpenRouter, Anthropic, Gemini. Model narxlari har kuni OpenRouter'dan olinadi.
- Kartalar Java2D bilan xotirada PNG qilib chiziladi, izohlar Telegram HTML formatida.

## Ishga tushirish (dev)

Kerak bo'ladi: JDK 17, Docker, tashqaridan kiriladigan HTTPS manzil (tunnel, masalan ngrok yoki
cloudflared) va BotFather'dan olingan test bot tokeni.

1. Muhit faylini yarating va to'ldiring:

   ```bash
   cp .env.example .env
   ```

2. PostgreSQL va Redis'ni ko'taring:

   ```bash
   docker compose up -d
   ```

   Rasmlar Docker'da emas, Cloudflare R2'da saqlanadi. `.env` dagi `R2_*` qiymatlari majburiy: biri
   bo'sh bo'lsa ilova ishga tushmaydi. Bucket R2'da oldindan yaratilgan va yopiq bo'lishi kerak, ilova
   uni o'zi yaratmaydi.

3. Tunnelni 8080 portga oching va uning HTTPS manzilini `.env` dagi `APP_BASE_URL` ga yozing.

4. Ilovani ishga tushiring (IntelliJ'dan yoki terminaldan):

   ```bash
   ./mvnw spring-boot:run
   ```

   Ilova ishga tushganda webhook'ni o'zi ro'yxatdan o'tkazadi: `APP_BASE_URL/telegram/webhook`.
   `APP_BASE_URL` bo'sh bo'lsa, webhook o'rnatilmaydi va bot xabar olmaydi.

5. Botga `/start` yozing. `ADMIN_TELEGRAM_IDS` ro'yxatidagi foydalanuvchi darhol admin bo'ladi.
   Admin → 🤖 Provayder orqali AI modelini tanlang. Model tanlanmaguncha bot «AI hali sozlanmagan» deydi.

## Muhit o'zgaruvchilari

Hammasi `.env` faylidan o'qiladi (namunasi: [.env.example](.env.example)). `.env` git'ga qo'shilmaydi.

| O'zgaruvchi                 | Vazifasi                                                          |
|-----------------------------|-------------------------------------------------------------------|
| `TELEGRAM_BOT_TOKEN`        | Bot tokeni (BotFather)                                            |
| `TELEGRAM_WEBHOOK_SECRET`   | Webhook so'rovlarini tekshiruvchi maxfiy qator                    |
| `APP_BASE_URL`              | Botga tashqaridan kiriladigan HTTPS manzil                        |
| `ADMIN_TELEGRAM_IDS`        | Adminlarning Telegram ID'lari, vergul bilan                       |
| `GOOGLE_CLIENT_ID`          | Google OAuth client ID (Google orqali kirish); bo'sh — o'chiq     |
| `FIREBASE_SERVICE_ACCOUNT`  | Push bildirishnoma kaliti (JSON fayl, base64, maxfiy); bo'sh — o'chiq |
| `SMTP_*`                    | Email tasdiqlash xati: `HOST`, `PORT` (587, STARTTLS), `USERNAME`, `PASSWORD`, `FROM` |
| `MAIL_TEMPLATE`             | Tasdiqlash xati ko'rinishi: `card` (standart) yoki `banner` |
| `WEB_APP_URL`               | Sayt manzili: botdagi tugmalar                                    |
| `OPENAI_API_KEY`            | OpenAI kaliti                                                     |
| `ANTHROPIC_API_KEY`         | Anthropic kaliti                                                  |
| `GEMINI_API_KEY`            | Gemini kaliti                                                     |
| `OPENROUTER_API_KEY`        | OpenRouter kaliti (model narxlari ham shu yerdan olinadi)         |
| `AI_DAILY_LIMIT_PER_USER`   | Bitta foydalanuvchiga kunlik AI so'rovlar limiti (standart: 50)   |
| `POSTGRES_*`                | Baza: `HOST`, `PORT` (5433), `DB`, `USER`, `PASSWORD`             |
| `REDIS_*`                   | Redis: `HOST`, `PORT` (6380), `PASSWORD`, `DATABASE` (1)          |
| `R2_*`                      | Rasmlar (Cloudflare R2): `ACCOUNT_ID`, `ACCESS_KEY_ID`, `SECRET_ACCESS_KEY`, `BUCKET` |

AI kalitlaridan faqat ishlatiladigan provayderniki kerak. Admin kunlik AI limitiga bog'lanmaydi.
`R2_*` qiymatlarida standart yo'q va hammasi majburiy.

Qolgan sozlamalar [application.yaml](src/main/resources/application.yaml) da: albomdagi rasmlar soni,
aniqlashtirish turlari, qoralamaning yashash vaqti, faollik va maqsad koeffitsiyentlari.

## Fon vazifalari

| Vazifa                | Qachon                         | Nima qiladi                                         |
|-----------------------|--------------------------------|-----------------------------------------------------|
| `EveningSummaryJob`   | har daqiqada                   | Vaqti kelgan foydalanuvchiga kechki xulosa yuboradi |
| `DraftExpiryJob`      | har 30 daqiqada                | 24 soatdan eski qoralamalarni bekor qiladi          |
| `PriceSyncJob`        | har kuni 03:00 (Toshkent)      | Model narxlarini OpenRouter'dan yangilaydi          |
| `UpdateCleanupJob`    | har kuni 04:30                 | 7 kundan eski qayta ishlangan update'larni o'chiradi |

Vaqtlar `lifelog.jobs.*.cron` sozlamasi bilan o'zgartiriladi.

## Loyiha tuzilishi

```
src/main/java/org/platform/life_log/
├── controller/          Telegram webhook (/telegram/webhook)
├── component/           Webhook'ni ro'yxatdan o'tkazish
├── config/              Sozlamalar, xavfsizlik, R2
├── entity/ repository/  JPA entity'lar va repozitoriylar
├── service/
│   ├── ai/              AI adapterlar, prompt, javobni tahlil qilish, narxlar
│   ├── meal/ profile/   Kaloriya va kunlik norma hisobi
│   ├── scheduling/      Fon vazifalari
│   ├── storage/         Rasmlarni saqlash (Cloudflare R2)
│   └── telegram/        Dispatcher, handler'lar, klaviaturalar, kartalar (mapper)
└── utils/               Umumiy yordamchilar
src/main/resources/
├── db/changelog/        Liquibase migratsiyalari
├── prompts/             AI tizim prompti
├── provider-logos/      Provayder rasmlari (o'z README'si bor)
└── messages_uz.properties  Bot matnlari
```

Bot matnlari [messages_uz.properties](src/main/resources/messages_uz.properties) da. Bu faylda
apostrof ikki marta yoziladi (`''`), chunki matnlar MessageFormat orqali o'tadi.

## Testlar

```bash
./mvnw test
```

Integratsion testlar PostgreSQL'ni Testcontainers bilan ko'taradi, shuning uchun Docker ishlab turishi kerak.

## Hujjatlar

- [Kod uslubi](docs/superpowers/code-style.md)
- [Dizayn spetsifikatsiyasi](docs/superpowers/specs/2026-12-05-calorie-bot-design.md)
- [Amalga oshirish rejasi](docs/superpowers/plans/2026-12-06-lifelogai-calorie-bot.md)

Loglar `logs/` papkasiga yoziladi: `all.log` (hammasi) va `error.log` (faqat xatolar). Loglarda token,
kalit yoki shaxsiy ma'lumot bo'lmaydi.
