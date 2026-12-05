# LifeLogAI kaloriya boti — amalga oshirish rejasi

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Yaqinlar uchun Telegram bot: ovqat rasmi yoki matnidan AI yordamida kaloriya, oqsil/yog'/uglevod va ishonch foizini chiqaradi, kunlik normaga solishtiradi. Admin AI model va odamlarni Telegram ichidan boshqaradi.

**Architecture:** Bitta Spring Boot (MVC) ilova. Telegram update'lari webhook orqali keladi, takrorlari tashlanadi va har bir foydalanuvchi uchun ketma-ket ishlanadi. Kod qatlamli paketlarda (egasining debtly loyihasi uslubida, `docs/superpowers/code-style.md`). Telegram'ga `telegrambots` kutubxonasi orqali, AI provayderlarga `WebClient` orqali murojaat qilinadi. Kaloriya va jamilar har doim dastur tomonidan hisoblanadi.

**Tech Stack:**
- Java 17, Spring Boot 4.2.0 (webmvc, data-jpa, liquibase, security, webclient, data-redis), Jackson 3.1.8
- PostgreSQL 18, Redis 7.4 (mavjud), AWS SDK for Java v2 2.46.7 (S3), telegrambots 10.4.0 (OkHttp 5.5.1)
- JUnit 5, AssertJ, Mockito, Testcontainers 2.0.5, mockwebserver3 5.5.1

**Spec:** `docs/superpowers/specs/2026-12-05-calorie-bot-design.md` — har bir vazifa uchun spec ham o'qiladi; § havolalari shu hujjatga.

## Global Constraints

- Base package `org.platform.life_log`; Spring Boot 4.2.0; Java 17 (virtual thread yo'q).
- **Telegram turlari** `telegrambots` kutubxonasiniki (Task 2 jadvali). Plandagi nomlar: `TgUser` → `User`, `InlineKeyboard` → `InlineKeyboardMarkup`, `InlineButton` → `InlineKeyboardButton`, menyu `ReplyKeyboard` → `ReplyKeyboardMarkup`, `ReplyMarkup` → `ReplyKeyboard`. `Update`, `Message`, `CallbackQuery`, `PhotoSize` nomi o'zgarmaydi.
- **Kod uslubi va fayl joylashuvi** `docs/superpowers/code-style.md`da — har bir vazifa uchun majburiy. `Files:` bloklaridagi yo'llar feature ko'rinishida yozilgan, haqiqiy joy o'sha hujjatning §2 ro'yxatida. Har bir implementer va reviewer subagent ishni `/ponytail` bilan boshlaydi.
- Telegram faqat **webhook**: `POST /telegram/webhook`, sarlavha `X-Telegram-Bot-Api-Secret-Token` tekshiriladi.
- Telegram — `telegrambots` 10.4.0 (`telegrambots-meta` + `telegrambots-client`), kod unga faqat `TelegramApi` orqali murojaat qiladi. Webhook qabul qilish — o'zimizning controller. AI provayderlar va OpenRouter — Spring `WebClient` (`spring-boot-starter-webclient`, Task 7'da qo'shiladi). Ilova Spring MVC'da qoladi.
- Postgres 18: dev'da `localhost:5433`. Redis: mavjud `localhost:6379`, `REDIS_DATABASE=1`, barcha kalitlar `lifelog:` prefiksi bilan.
- Rasmlar S3 API orqali saqlanadi: dev'da Docker'dagi MinIO (`S3_ENDPOINT=http://localhost:9000`), keyin Amazon S3 faqat `.env` bilan. Bucket yopiq. Kalit: `users/{userId}/{yyyy}/{MM}/{attachmentId}.{ext}`. Rasmlar hech qachon o'chirilmaydi.
- Maxfiy qiymatlar faqat env / `.env`'dan (`spring.config.import: optional:file:.env[.properties]`). Ular hech qachon logga, chatga yoki xatolik matniga chiqmaydi.
- Foydalanuvchiga ko'rinadigan barcha matnlar `src/main/resources/messages_uz.properties`da (lotin yozuvi), kodda qotirilmaydi. UI'da "ishonch" so'zi ishlatiladi, "aniqlik" emas.
- Rollar `BLOCKED`, `USER`, `ADMIN`. `ADMIN_TELEGRAM_IDS`dagi ID'lar har doim `ADMIN`, ularni bot orqali o'zgartirib bo'lmaydi.
- `callback_data` ≤ 64 bayt.
- Hisob: `kkal = per100 × gramm / 100`; ko'rsatiladigan ishonch = `identification × portion / 100`; foydalanuvchi grammi → `portion = 100`.
- Limitlar: albomda ≤ 5 rasm, yig'ish ~2 s; AI aniqlashtirish ≤ 2 bosqich; `DRAFT` 24 soatda `CANCELLED` bo'ladi; kunlik AI limiti 50 (adminlarga cheklovsiz, shaxsiy limit ustun).
- Norma: Mifflin–St Jeor; faollik 1.2 / 1.375 / 1.55 / 1.725 / 1.9; maqsad LOSE ×0.80, MAINTAIN ×1.00, GAIN ×1.15; ozish pastki chegarasi ayol 1200 / erkak 1500; 18+. Hammasi `application.yaml`da.
- Vaqt zonasi standarti `Asia/Tashkent`; kechki xulosa standarti 21:00.
- Ovqatlar jismonan o'chirilmaydi (`CANCELLED` / `DELETED` — yashirish).
- AI: timeout 60 s; 5xx yoki timeout bo'lsa 1 marta qayta urinish; buzuq JSON bo'lsa 1 marta "tuzat" so'rovi.
- Narxlar har kuni 03:00 (Asia/Tashkent) da OpenRouter `GET /api/v1/models`dan yangilanadi; har bir so'rov xarajati o'sha paytdagi narx bilan saqlanadi.
- Ish doirasidan tashqari: deploy, veb admin, mini app, ovoz, to'lov.

## Plan qarorlari (spec'da ochiq qolgan joylar)

- **Foydalanuvchi bo'yicha ketma-ketlik:** Redis qulfi o'rniga ichki "striped" executor (8 ta bitta-ipli executor, `floorMod(telegramUserId, 8)`). U tartibni ham kafolatlaydi va ilova bitta nusxada ishlaydi. Redis albom yig'ish, limit, kesh va throttle uchun ishlatiladi.
- **Norma** eng yaqin 10 ga yaxlitlanadi.
- **Qabul qilinadigan qiymatlar:** yosh 5–100, bo'y 100–250 sm, vazn 25–300 kg, qo'lda norma 800–6000 kkal, gramm 1–5000, shaxsiy AI limiti 0–1000.
- **Ovqat turi vaqt oraliqlari** (foydalanuvchi vaqti bo'yicha): 05:00–10:59 `BREAKFAST`, 11:00–15:59 `LUNCH`, 16:00–21:59 `DINNER`, qolgani `SNACK`.
- **`telegram_update` tozalash:** 7 kundan eskilari har kuni o'chiriladi.
- **Qo'shimcha ustunlar:**
  - `app_user.ai_test_mode`, `app_user.daily_ai_limit`, `app_user.last_reminder_date`;
  - `meal.question_index`, `meal.test_run`;
  - audit uchun `ai_settings_change` jadvali.
- **Albom:** 5 tadan ortiq rasm kelsa, birinchi 5 tasi olinadi.
- **Rasm o'lchami:** Telegram `PhotoSize`lari ichidan uzun tomoni ≤ 1600 bo'lgan eng kattasi tanlanadi; bunday bo'lmasa — eng kichigi.

## Review Focus

1. **Takroriy webhook yetkazilishi yoki tugmaning ikki marta bosilishi** ([✅ Yedim]). Kutilgan natija: ovqat bir marta saqlanadi, jami ikki marta qo'shilmaydi. Testlar: Task 3, Task 17.
2. **Eskirgan yoki begona tugma** (bekor qilingan ovqat, boshqa odamning `mealId`'si, oldingi savol indeksi). Kutilgan natija: hech narsa o'zgarmaydi, "endi faol emas" degan qisqa xabar chiqadi. Testlar: Task 14, Task 17.
3. **AI'ning buzuq yoki g'alati javobi** (JSON emas, ishonch > 100, gramm 0 yoki 99999, kkal/100 g > 900). Kutilgan natija: qiymatlar cheklanadi yoki tashlanadi, bir marta tuzatish so'raladi, bo'lmasa muloyim xato chiqadi. Test: Task 12.
4. **Yarim tun va vaqt zonasi.** Toshkentda 00:30 da yeyilgan ovqat shu kunga yoziladi, xulosa kuniga bir marta foydalanuvchi vaqtida keladi. Testlar: Task 14, Task 22.
5. **Erkin yozilgan raqamlar** ("72,5", " 300 g ", "300гр"). Kutilgan natija: to'g'ri o'qiladi; noto'g'ri bo'lsa qayta so'raladi va holat saqlanadi. Testlar: Task 5, Task 17.

## Test konventsiyalari (barcha vazifalar uchun)

- Integratsiya testlari `support/AbstractIntegrationTest`dan meros oladi (Task 1): Postgres 18 va Redis 7.4 Testcontainers'da, `@ServiceConnection` bilan.
- `support/FakeTelegramApi` (Task 5) — `@Primary` test bean. Yuborilgan barcha chaqiruvlarni yozib boradi, `message_id`ni 1000 dan oshirib qaytaradi.
- `support/FakeAttachmentStorage` (Task 15) — xotirada saqlaydi.
- AI chaqiruvlari testlarda `@MockitoBean AiClient` yoki `@MockitoBean FoodAnalyzer` bilan almashtiriladi. Haqiqiy tarmoqqa hech qachon chiqilmaydi.
- Test telegram ID'lari: admin `1` (`lifelog.telegram.admin-ids=1`), oddiy foydalanuvchilar `100+`.
- Ishga tushirish: `./mvnw test -Dtest=<Klass>`, muvaffaqiyat belgisi — `BUILD SUCCESS` va `Failures: 0, Errors: 0`. Docker ishlab turishi kerak.

---

# Bosqich 1 — Asos

### Task 1: Sozlamalar va test infratuzilmasi

**Files:**
- Modify: `pom.xml`, `src/main/resources/application.yaml`, `src/main/java/org/platform/life_log/LifeLogAiApplication.java`
- Create: `src/main/java/org/platform/life_log/config/properties/AppProp.java`, `config/AppConfig.java`, `entity/base/AbsLongEntity.java`
- Create: `src/main/resources/db/changelog/db.changelog-master.yml`
- Create: `src/test/java/org/platform/life_log/support/AbstractIntegrationTest.java`
- Modify: `src/test/java/org/platform/life_log/LifeLogAiApplicationTests.java`

**Interfaces:**
- Produces:
  - `AppProp` (`@ConfigurationProperties(prefix = "lifelog")`), hozircha ichida `Telegram` (`botToken`, `webhookSecret`, `baseUrl`, `apiUrl`, `List<Long> adminIds`), `apiUrl` standarti `https://api.telegram.org`. Keyingi vazifalardagi `XProperties` shu klassga ichki klass bo'lib qo'shiladi (`code-style.md` §2). Planda `TelegramProperties` deb yozilgan joylar = `appProp.getTelegram()`.
  - `AppConfig`: `@Bean Clock clock()` (`Clock.systemUTC()`), `@EnableScheduling`.
  - `AbsLongEntity` — `code-style.md` §3 bo'yicha.
  - `abstract class AbstractIntegrationTest`: `@SpringBootTest(properties = {"lifelog.telegram.base-url=", "lifelog.telegram.webhook-secret=test-secret", "lifelog.telegram.bot-token=test-token", "lifelog.telegram.admin-ids=1"})`.

`pom.xml`ga qo'shiladi:
- main: `spring-boot-starter-data-redis`;
- test: `spring-boot-testcontainers`, `org.testcontainers:testcontainers-junit-jupiter`, `org.testcontainers:testcontainers-postgresql` (versiyalari Boot BOM'dan).

`application.yaml` (aynan shu kalitlar):

```yaml
spring:
  application.name: LifeLogAi
  config.import: optional:file:.env[.properties]
  datasource:
    url: jdbc:postgresql://${POSTGRES_HOST:localhost}:${POSTGRES_PORT:5433}/${POSTGRES_DB:lifelog}
    username: ${POSTGRES_USER:lifelog}
    password: ${POSTGRES_PASSWORD:}
  jpa: { open-in-view: false, hibernate.ddl-auto: validate }
  liquibase.change-log: classpath:db/changelog/db.changelog-master.yml
  data.redis: { host: "${REDIS_HOST:localhost}", port: "${REDIS_PORT:6379}", password: "${REDIS_PASSWORD:}", database: "${REDIS_DATABASE:1}" }
  messages: { basename: messages, fallback-to-system-locale: false }
lifelog:
  telegram:
    bot-token: ${TELEGRAM_BOT_TOKEN:}
    webhook-secret: ${TELEGRAM_WEBHOOK_SECRET:}
    base-url: ${APP_BASE_URL:}
    admin-ids: ${ADMIN_TELEGRAM_IDS:}
```

Changelog master hozircha bo'sh `databaseChangeLog: []`. Har bir keyingi changelog YAML fayl bo'lib, master'ga aniq `include` bilan qo'shiladi (`code-style.md` §6). Plandagi `00N-….sql` nomlari §2 ro'yxatidagi `.yml` nomlariga mos keladi; ulardagi jadval va ustun tavsifi o'zgarmaydi.

- [ ] **Step 1: Failing test** — `LifeLogAiApplicationTests extends AbstractIntegrationTest`:

```java
@Test void infrastructureIsReachable() {
  assertThat(jdbc.queryForObject("select current_setting('server_version_num')::int", Integer.class)).isGreaterThanOrEqualTo(180000);
  redis.opsForValue().set("lifelog:test", "ok");
  assertThat(redis.opsForValue().get("lifelog:test")).isEqualTo("ok");
  assertThat(clock).isNotNull();
}
```

- [ ] **Step 2:** `./mvnw test -Dtest=LifeLogAiApplicationTests` → kompilyatsiya xatosi (`AbstractIntegrationTest` yo'q).
- [ ] **Step 3:** Yuqoridagi fayllarni yarating. Testda konteynerlar: `PostgreSQLContainer("postgres:18-alpine")` (`org.testcontainers.postgresql`) va `GenericContainer("redis:7.4-alpine").withExposedPorts(6379)` (`@ServiceConnection(name = "redis")`).
- [ ] **Step 4:** Shu test → `BUILD SUCCESS`.
- [ ] **Step 5: Commit** (loyiha skeleti ham shu commit'ga kiradi):

```bash
git add .gitattributes .gitignore .mvn mvnw mvnw.cmd pom.xml src docker-compose.yml .env.example
git commit -m "build: project configuration and integration test infrastructure"
```

### Task 2: Telegram API klienti (telegrambots 10.4.0)

**Files:**
- Modify: `pom.xml`:
  - `org.telegram:telegrambots-meta:10.4.0`, `org.telegram:telegrambots-client:10.4.0`;
  - `<dependencyManagement>`ga `com.squareup.okhttp3:okhttp-bom:5.5.1` (`import`). Bu telegrambots-client'ning OkHttp 4.12'sini testdagi mockwebserver3 bilan bir xil 5.5.1 ga tenglashtiradi;
  - test: `com.squareup.okhttp3:mockwebserver3:5.5.1`.
- Create: `service/telegram/api/TelegramApi.java`, `service/telegram/api/TelegramApiImpl.java`, `exception/TelegramCallException.java`, `config/TelegramConfig.java`
- Test: `service/telegram/api/TelegramApiImplTest.java`, `support/MockServerSupport.java`

**Interfaces:**
- Produces:

```java
public interface TelegramApi {
  long sendMessage(long chatId, String text, ReplyKeyboard markup);                   // markup nullable; message_id qaytaradi
  void editMessageText(long chatId, long messageId, String text, InlineKeyboardMarkup markup);
  void answerCallbackQuery(String callbackQueryId, String text);                      // text nullable
  long sendPhoto(long chatId, String fileId, String caption, InlineKeyboardMarkup markup);
  byte[] downloadFile(String fileId);                                                  // GetFile + downloadFileAsStream
  void setWebhook(String url, String secretToken, List<String> allowedUpdates);
}
public class TelegramCallException extends RuntimeException {}   // unchecked; xabar: metod nomi + Telegram xato kodi va tavsifi
@Bean TelegramClient telegramClient(AppProp appProp)             // OkHttpTelegramClient(okHttpClient, botToken, telegramUrl)
```

**Telegram turlari kutubxonaniki.** O'zimizning DTO va tugma klasslarimiz yo'q. Keyingi vazifalardagi nomlar quyidagicha (`org.telegram.telegrambots.meta.api.objects.` qisqartirilgan):

| Plandagi nom | Kutubxona klassi |
|---|---|
| `Update` | `Update` |
| `Message` | `message.Message` |
| `CallbackQuery` | `CallbackQuery`. `getMessage()` → `MaybeInaccessibleMessage` (`getChatId()`, `getMessageId()`) |
| `TgUser` | `User` |
| `PhotoSize` | `photo.PhotoSize` |
| `ReplyMarkup` | `replykeyboard.ReplyKeyboard` (interfeys) |
| `InlineKeyboard` | `replykeyboard.InlineKeyboardMarkup` |
| `InlineButton` | `replykeyboard.buttons.InlineKeyboardButton` (qator — `InlineKeyboardRow`) |
| `ReplyKeyboard` (bizning menyu) | `replykeyboard.ReplyKeyboardMarkup` (qator — `KeyboardRow`) |

Qoidalar:
- `TelegramClient` faqat `TelegramApiImpl` ichida ishlatiladi. Qolgan kod Telegram'ga faqat `TelegramApi` orqali yuboradi, testlarda esa `FakeTelegramApi` turadi.
- `TelegramUrl` (schema, host, port) `appProp.getTelegram().getApiUrl()`dan olinadi. Standart `https://api.telegram.org`, testda MockWebServer manzili.
- `OkHttpClient` timeout'lari 30 s.
- `parse_mode` ishlatilmaydi.
- Kutubxonaning checked `TelegramApiException`i `TelegramCallException`ga o'raladi. Xabarda token ham, URL ham bo'lmaydi.

- [ ] **Step 1: Failing tests.** Haqiqiy `OkHttpTelegramClient` MockWebServer'ga ulanadi, shuning uchun kutubxona va OkHttp 5 mosligi ham tekshiriladi:

```java
@Test void sendMessage_postsJson_andReturnsMessageId() {
  server.enqueueJson(200, "{\"ok\":true,\"result\":{\"message_id\":7,\"date\":0,\"chat\":{\"id\":42,\"type\":\"private\"}}}");
  var kb = InlineKeyboardMarkup.builder()
      .keyboardRow(new InlineKeyboardRow(InlineKeyboardButton.builder().text("Ha").callbackData("m:y:1").build()))
      .build();
  long id = api.sendMessage(42, "salom", kb);
  var req = server.takeJson();
  assertThat(server.lastPath()).isEqualToIgnoringCase("/bottest-token/sendMessage");
  assertThat(req.get("chat_id").asString()).isEqualTo("42");
  assertThat(req.at("/reply_markup/inline_keyboard/0/0/callback_data").asString()).isEqualTo("m:y:1");
  assertThat(id).isEqualTo(7);
}
@Test void downloadFile_callsGetFile_thenFetchesBytes()        // ikkinchi so'rov yo'li "/file/bottest-token/photos/a.jpg", baytlar mos
@Test void okFalse_throwsTelegramCallException_withoutToken() // {"ok":false,"error_code":400,"description":"Bad Request"} → xabarda "test-token" yo'q
```

- [ ] **Step 2:** `./mvnw test -Dtest=TelegramApiImplTest` → kompilyatsiya xatosi.
- [ ] **Step 3:** Fayllarni yozing. `MockServerSupport` mockwebserver3 ustida `enqueueJson(int, String)`, `takeJson(): JsonNode`, `lastPath()`, `url(): String` yordamchilarini beradi. Keyin `./mvnw dependency:tree -Dincludes=com.squareup.okhttp3` → faqat 5.5.1. Boshqa versiya chiqsa, `<okhttp.version>5.5.1</okhttp.version>` property'si qo'shiladi.
- [ ] **Step 4:** Test → `BUILD SUCCESS`.
- [ ] **Step 5:** `git commit -m "feat(telegram): Bot API client on telegrambots"`

### Task 3: Webhook qabul qilish, takrorlarni tashlash, ketma-ket ishlash

**Files:**
- Create: `telegram/webhook/{TelegramWebhookController,ProcessedUpdateRepository,UpdateDispatcher,UpdateSink,WebhookRegistrar,UpdateCleanupJob}.java`
- Create: `config/SecurityConfig.java`
- Create: `db/changelog/changes/001-telegram-update.sql` — `telegram_update(update_id bigint primary key, received_at timestamptz not null)`
- Test: `telegram/webhook/WebhookControllerTest.java` (integration), `UpdateDispatcherTest.java` (unit)

**Interfaces:**
- Consumes: `Update`, `TelegramApi.setWebhook`, `TelegramProperties`.
- Produces:
  - `interface UpdateSink { void handle(Update update); }` — Task 5'dagi `UpdateRouter` amalga oshiradi. Bean bo'lmasa, dispatcher logga yozib tashlab yuboradi (`ObjectProvider`).
  - `UpdateDispatcher.dispatch(Update update)` va `UpdateDispatcher.submitForUser(long telegramUserId, Runnable task)` — 8 ta stripe.
  - `ProcessedUpdateRepository.markIfNew(long updateId): boolean` (`INSERT … ON CONFLICT DO NOTHING`), `deleteOlderThan(Instant): int`.

Qoidalar:
- Secret `MessageDigest.isEqual` bilan solishtiriladi. Yo'q yoki noto'g'ri → 401, dispatch yo'q.
- Body `String` sifatida olinadi va Boot'ning `JsonMapper` bean'i bilan kutubxonaning `Update`iga o'qiladi. O'qilmasa → 400. Aks holda darhol 200.
- Security: `POST /telegram/webhook` → `permitAll`, CSRF faqat shu yo'l uchun o'chiriladi, qolgan hamma narsa `denyAll`.
- `WebhookRegistrar` `ApplicationReadyEvent`da, agar `baseUrl` bo'sh bo'lmasa, `setWebhook(baseUrl + "/telegram/webhook", secret, List.of("message", "callback_query"))` chaqiradi.
- `UpdateCleanupJob`: `@Scheduled(cron = "0 30 4 * * *", zone = "Asia/Tashkent")`, 7 kundan eski yozuvlarni o'chiradi.

- [ ] **Step 1: Failing tests:**

```java
@Test void wrongSecret_returns401_andNothingDispatched()
@Test void validUpdate_returns200_andSinkCalledOnce()            // verify(sink, timeout(2000).times(1)).handle(any())
@Test void albumUpdate_isParsedIntoLibraryUpdate()               // ArgumentCaptor<Update>: media_group_id "g1", photo.size()==2, from.id==100; noma'lum maydonlar xato bermaydi
@Test void sameUpdateIdTwice_sinkCalledOnce()
@Test void otherPaths_areRejected()                              // GET "/" → 401 yoki 403
// UpdateDispatcherTest
@Test void tasksOfSameUser_runInSubmissionOrder()                // bitta user'ga 50 ta vazifa → ro'yxat 0..49 tartibda
```

- [ ] **Step 2:** `./mvnw test -Dtest='WebhookControllerTest,UpdateDispatcherTest'` → FAIL.
- [ ] **Step 3:** Fayllarni yozing (testda `@MockitoBean UpdateSink sink`).
- [ ] **Step 4:** Test → `BUILD SUCCESS`.
- [ ] **Step 5:** `git commit -m "feat(telegram): secure webhook with dedupe and per-user ordering"`

### Task 4: Foydalanuvchi va suhbat holati

**Files:**
- Create: `user/{AppUser,Role,UserState,AppUserRepository,UserService,UpsertResult,UserApprovedEvent,IllegalRoleChangeException,UserStateService}.java`
- Create: `db/changelog/changes/002-app-user.sql`
- Test: `user/UserServiceTest.java`, `user/UserStateServiceTest.java` (integration)

**Interfaces:**
- Consumes: `User` (telegrambots), `TelegramProperties.adminIds`.
- Produces:

```java
enum Role { BLOCKED, USER, ADMIN }
enum UserState { IDLE, PROFILE_AGE, PROFILE_HEIGHT, PROFILE_WEIGHT, PROFILE_MANUAL_TARGET, PROFILE_TIMEZONE,
  PROFILE_REMINDER_TIME, MEAL_ANSWER, MEAL_EDIT_GRAMS, MEAL_EDIT_NAME, MEAL_ADD_ITEM, WEIGHT_INPUT,
  ADMIN_MODEL_SEARCH, ADMIN_PRICE_INPUT, ADMIN_USER_LIMIT }
record UpsertResult(AppUser user, boolean created) {}
record UserApprovedEvent(long userId) {}
// UserService
UpsertResult upsertFromTelegram(User tg);        // yangi → BLOCKED, access_requested_at=now; env admin → har doim ADMIN
boolean isEnvAdmin(AppUser u);
List<AppUser> admins();
AppUser approve(long userId, AppUser admin);     // BLOCKED → USER, decided_by/at, UserApprovedEvent
AppUser reject(long userId, AppUser admin);      // BLOCKED qoladi, decided_by/at
AppUser changeRole(long userId, Role role, AppUser admin);  // IllegalRoleChangeException("env_admin" | "last_admin")
void touch(AppUser u);                           // last_seen_at
Page<AppUser> list(int page, int size);          // created_at desc
void setDailyLimit(long userId, Integer limit);  // null = umumiy limit
// UserStateService
void set(AppUser u, UserState s, Map<String, Object> payload);
void clear(AppUser u);
Map<String, Object> payload(AppUser u);
```

`app_user` ustunlari spec §9 bo'yicha, ustiga:
- `ai_test_mode boolean default false`, `daily_ai_limit int null`, `last_reminder_date date null`;
- `reminder_time time default '21:00'`, `reminder_enabled boolean default true`;
- `timezone varchar default 'Asia/Tashkent'`, `ui_language varchar default 'uz'`;
- `state varchar default 'IDLE'`, `state_payload jsonb`.

- [ ] **Step 1: Failing tests:**

```java
@Test void upsert_newUser_isBlocked_andCreated()
@Test void upsert_envAdmin_isAdmin_evenIfStoredAsUser()
@Test void upsert_existing_updatesNames_keepsRole()
@Test void approve_setsUser_andPublishesEvent()                 // @RecordApplicationEvents
@Test void changeRole_envAdmin_throwsEnvAdmin()
@Test void changeRole_lastAdminToUser_throwsLastAdmin()
@Test void state_setAndRead_payloadRoundTrip()                  // {"mealId":5,"q":1} → shu xarita
```

- [ ] **Step 2:** `./mvnw test -Dtest='UserServiceTest,UserStateServiceTest'` → FAIL.
- [ ] **Step 3:** Fayllarni yozing (`state_payload` uchun `@JdbcTypeCode(SqlTypes.JSON)`).
- [ ] **Step 4:** Test → `BUILD SUCCESS`.
- [ ] **Step 5:** `git commit -m "feat(user): users, roles and conversation state"`

### Task 5: Router, callback kodlash, matnlar, klaviaturalar

**Files:**
- Create: `telegram/bot/{BotContext,MessageHandler,CallbackHandler,StateHandler,AccessGate,UpdateRouter,CallbackData,Msg,Keyboards,NumberInput}.java`
- Create: `src/main/resources/messages_uz.properties`
- Test: `telegram/bot/{CallbackDataTest,NumberInputTest,UpdateRouterTest}.java`, `support/FakeTelegramApi.java`

**Interfaces:**
- Consumes: `UpdateSink`, `UserService`, `UserStateService`, `TelegramApi`.
- Produces:

```java
record BotContext(AppUser user, long chatId, Update update) {
  Message message(); CallbackQuery callback(); String text(); boolean isAdmin(); boolean isCommand(String cmd);
}
interface MessageHandler  { boolean supports(BotContext ctx); void handle(BotContext ctx); default int order() { return 100; } }   // eng kichik order() tanlanadi
interface CallbackHandler { String prefix(); String handle(BotContext ctx, CallbackData data); }  // toast matni, nullable
interface StateHandler    { Set<UserState> states(); void handle(BotContext ctx); }
interface AccessGate      { void handleBlocked(BotContext ctx); }                              // Task 6
record CallbackData(String prefix, List<String> args) {
  static CallbackData of(String prefix, Object... args); static CallbackData parse(String raw); String encode();
  String arg(int i); long longArg(int i); int intArg(int i);
}
class Msg { String t(String key, Object... args); }   // Locale "uz", MessageFormat
class Keyboards { ReplyKeyboardMarkup mainMenu(AppUser u); ReplyKeyboardMarkup adminMenu(); boolean isMenuLabel(String text); }   // resizeKeyboard(true), isPersistent(true)
final class NumberInput { static OptionalDouble parse(String raw); }
```

**`UpdateRouter implements UpdateSink`** — algoritm (aynan shu tartibda):
1. Yuboruvchi — `callback.from` yoki `message.from`. Bo'lmasa, update tashlanadi.
2. `upsertFromTelegram`, so'ng `touch`.
3. Foydalanuvchi `BLOCKED` bo'lsa: callback uchun faqat `answerCallbackQuery(id, null)` chaqiriladi; xabar `AccessGate.handleBlocked` ga beriladi. Shu bilan tugaydi.
4. Callback → `prefix` bo'yicha handler; noma'lum prefiks → toast `null`. Har doim aynan bir marta `answerCallbackQuery` chaqiriladi.
5. Xabar `/` bilan boshlansa yoki menyu yorlig'i bo'lsa → holat tozalanadi, birinchi mos `MessageHandler` ishlaydi.
6. Holat `IDLE` emas va matn bor → shu holatning `StateHandler`i ishlaydi. Holat `IDLE` emas, lekin rasm keldi → holat tozalanadi va 7-qadamga o'tiladi.
7. Birinchi mos `MessageHandler` (ovqat kiritish handleri eng oxirida, `order()` = `Integer.MAX_VALUE`).
8. Istalgan istisno → logga yoziladi va `error.generic` xabari yuboriladi.

Qo'shimcha qoidalar:
- `CallbackData` formati: `prefix:arg1:arg2`. Argumentda `:` bo'lishi mumkin emas. `encode()` UTF-8 uzunligi 64 baytdan oshsa → `IllegalArgumentException`.
- `NumberInput` bo'shliqlarni kesadi, vergulni nuqta deb o'qiydi, oxiridagi `g|gr|gramm|kg|kkal|гр|г|кг` (katta-kichik harfga qaramay) va bo'shliqlarni olib tashlaydi. Bo'sh, manfiy yoki raqam bo'lmasa → `empty`.
- Menyu kalitlari:
  - `menu.today=📊 Bugun`, `menu.history=📅 Tarix`, `menu.weight=⚖️ Vazn`, `menu.profile=👤 Profil`, `menu.admin=⚙️ Admin`;
  - asosiy menyu qatorlari: `[Bugun, Tarix]`, `[Vazn, Profil]`, adminga qo'shimcha `[Admin]`;
  - admin menyu kalitlari: `admin.menu.provider=🤖 Provayder`, `admin.menu.model=🧠 Model`, `admin.menu.people=👥 Odamlar`, `admin.menu.stats=📈 Statistika`, `admin.menu.back=⬅️ Asosiy menyu`.

- [ ] **Step 1: Failing tests:**

```java
@Test void callbackData_roundTrip()            // CallbackData.of("m","y",5).encode()=="m:y:5"; parse → prefix "m", longArg(1)==5
@Test void callbackData_over64Bytes_throws()
@Test void numberInput_cases() {
  assertThat(NumberInput.parse("300")).hasValue(300); assertThat(NumberInput.parse("72,5")).hasValue(72.5);
  assertThat(NumberInput.parse(" 300 g ")).hasValue(300); assertThat(NumberInput.parse("300гр")).hasValue(300);
  assertThat(NumberInput.parse("abc")).isEmpty(); assertThat(NumberInput.parse("-5")).isEmpty();
}
// UpdateRouterTest (integration, test handler'lar @TestConfiguration'da)
@Test void blockedUser_onlyAccessGateCalled()
@Test void callback_routedByPrefix_andAnsweredExactlyOnce()
@Test void command_clearsState_beforeHandling()
@Test void text_withState_goesToStateHandler()
@Test void photo_withState_clearsState_andReachesMessageHandler()
@Test void handlerException_sendsGenericError()
```

- [ ] **Step 2:** `./mvnw test -Dtest='CallbackDataTest,NumberInputTest,UpdateRouterTest'` → FAIL.
- [ ] **Step 3:** Fayllarni va `FakeTelegramApi`ni (`@Primary`, chaqiruvlarni ro'yxatda saqlaydi) yozing.
- [ ] **Step 4:** Test → `BUILD SUCCESS`.
- [ ] **Step 5:** `git commit -m "feat(bot): update router, callback codec, messages and keyboards"`

### Task 6: Kirish, rollar, /start va /yordam

**Files:**
- Create: `user/bot/{AccessGateImpl,StartHandler,AccessCallbackHandler,HelpHandler}.java`, `admin/AdminNotifier.java`
- Modify: `messages_uz.properties`
- Test: `user/bot/AccessFlowTest.java` (integration)

**Interfaces:**
- Consumes: `UserService`, `Msg`, `Keyboards`, `TelegramApi`, `StringRedisTemplate`.
- Produces:
  - `AdminNotifier.notifyAdmins(String text, InlineKeyboardMarkup kb)`;
  - `AdminNotifier.notifyAiErrorThrottled(String errorCode)` — Redis kaliti `lifelog:notify:ai-error`, `SET NX EX 600`.

Qoidalar:
- **Yangi odam `/start`.** Odamga `access.wait` yuboriladi. Barcha adminlarga `access.request` (`{0}` ism familiya, `{1}` @username yoki "—", `{2}` telegram id) + `[✅ Ruxsat berish]` `aa:y:{userId}` + `[❌ Rad etish]` `aa:n:{userId}`.
- **Kutayotgan yoki rad etilgan odam qayta `/start` bossa.** Faqat `access.wait` chiqadi (throttle bilan), adminlarga xabar ketmaydi.
- **`BLOCKED` odamning boshqa xabarlari.** `access.wait` soatiga ko'pi bilan bir marta (`lifelog:blocked-notice:{telegramId}`, `EX 3600`).
- **Ruxsat berildi.** Odamga `access.granted` va asosiy menyu ketadi. Admin xabari `access.approved_by` (`{0}` admin ismi) ga tahrirlanadi.
- **Rad etildi.** Admin xabari `access.rejected_by` ga tahrirlanadi.
- **Qaror allaqachon qilingan bo'lsa** — toast `access.already_decided`.
- **Ruxsatli odam `/start`.** `start.welcome` va asosiy menyu (adminga Admin tugmasi bilan).
- **`/yordam` va `/help`.** `help.text` quyidagilarni aytadi: rasm, matn yoki tarkib jadvali yuborish mumkin; ishonch — AI bahosi, aniq o'lchov emas; rasmlar saqlanadi; buyruqlar ro'yxati.

- [ ] **Step 1: Failing tests:**

```java
@Test void newUser_start_notifiesEveryAdmin_withApproveRejectButtons()
@Test void repeatedStart_doesNotNotifyAdminsAgain()
@Test void blockedText_twiceWithinHour_noticeSentOnce()
@Test void approve_grantsUser_andEditsAdminMessage()
@Test void approveTwice_secondTapGetsAlreadyDecidedToast()
@Test void envAdmin_start_getsWelcome_withAdminMenuButton()
```

- [ ] **Step 2:** `./mvnw test -Dtest=AccessFlowTest` → FAIL.
- [ ] **Step 3:** Handler'larni va matnlarni yozing.
- [ ] **Step 4:** Test → `BUILD SUCCESS`.
- [ ] **Step 5:** `git commit -m "feat(access): start, admin approval and help"`

---

# Bosqich 2 — AI qatlami

### Task 7: AI kontrakti va OpenAI-mos adapter (OpenAI + OpenRouter)

**Files:**
- Create: `ai/{AiProvider,ImageInput,AiTurn,AiCall,AiCompletion,ModelInfo,AiHttpException,AiAdapter,AiClient}.java`, `config/AiProperties.java`
- Create: `ai/adapter/OpenAiCompatibleAdapter.java`
- Modify: `application.yaml` (`lifelog.ai.*` → `OPENAI_API_KEY`, `ANTHROPIC_API_KEY`, `GEMINI_API_KEY`, `OPENROUTER_API_KEY`, `AI_DAILY_LIMIT_PER_USER`)
- Modify: `pom.xml` — `spring-boot-starter-webclient` (loyihadagi birinchi `WebClient`). Testlar Task 2'dagi `support/MockServerSupport`dan foydalanadi.
- Test: `ai/adapter/OpenAiCompatibleAdapterTest.java`, `ai/AiClientTest.java`

**Interfaces:**
- Produces:

```java
enum AiProvider { OPENAI, OPENROUTER, ANTHROPIC, GEMINI }
record ImageInput(byte[] bytes, String mimeType) {}
record AiTurn(Speaker speaker, String text, List<ImageInput> images) { enum Speaker { USER, ASSISTANT } }
record AiCall(String model, String systemPrompt, List<AiTurn> turns, boolean jsonOutput) {}
record AiCompletion(String text, int inputTokens, int outputTokens, BigDecimal reportedCostUsd, long latencyMs) {}  // cost nullable
record ModelInfo(String id, String name, Boolean supportsImages, BigDecimal inputPricePerM, BigDecimal outputPricePerM) {} // nullable maydonlar
class AiHttpException extends RuntimeException { int status(); String code(); boolean retryable(); }
interface AiAdapter { Set<AiProvider> providers(); AiCompletion complete(AiProvider p, AiCall call); List<ModelInfo> listModels(AiProvider p); }
class AiClient {
  AiCompletion complete(AiProvider p, AiCall call);   // retryable bo'lsa aynan 1 marta qayta urinadi
  List<ModelInfo> listModels(AiProvider p);
  Set<AiProvider> availableProviders();               // kaliti bo'sh emaslar, tartib: OPENROUTER, OPENAI, ANTHROPIC, GEMINI
}
record AiProperties(String openaiKey, String anthropicKey, String geminiKey, String openrouterKey,
                    int dailyLimitPerUser /*50*/, Duration timeout /*60s*/, Map<String, String> baseUrls) {}
```

Standart `baseUrls`: `openai=https://api.openai.com/v1`, `openrouter=https://openrouter.ai/api/v1`, `anthropic=https://api.anthropic.com/v1`, `gemini=https://generativelanguage.googleapis.com/v1beta`.

`AiHttpException.retryable()` faqat status ≥ 500, timeout yoki ulanish xatosida `true`. Xabarda API kalit bo'lmaydi.

**OpenAI-mos adapter:**
- `POST {base}/chat/completions`, sarlavha `Authorization: Bearer {key}`. OpenRouter `listModels`da kalit bo'sh bo'lsa, sarlavha umuman qo'shilmaydi.
- Body: `model`; `messages` — `system`, so'ng har bir turn (`USER` → `user`, `ASSISTANT` → `assistant`), `content` massiv: `{"type":"text"}` va har bir rasm uchun `{"type":"image_url","image_url":{"url":"data:{mime};base64,…"}}`.
- `jsonOutput` bo'lsa `response_format: {"type":"json_object"}`; OpenRouter uchun qo'shimcha `"usage": {"include": true}`.
- Javob: `choices[0].message.content`, `usage.prompt_tokens` / `completion_tokens`, `usage.cost` (bo'lsa).
- `listModels`:
  - OpenRouter: `GET {base}/models`; faqat `architecture.input_modalities` ichida `image` borlari; narx = `pricing.prompt` / `pricing.completion` × 1 000 000.
  - OpenAI: `GET {base}/models`; `id` ichida `embedding`, `tts`, `whisper`, `dall-e`, `moderation`, `audio`, `realtime`, `transcribe`, `image` bo'lganlar tashlanadi; `supportsImages = null`.

- [ ] **Step 1: Failing tests:**

```java
@Test void complete_sendsBearer_systemTurn_imageAsDataUrl_jsonFormat()   // messages[0].role=="system"; messages[1].content[1].image_url.url startsWith "data:image/jpeg;base64,"
@Test void openRouter_includesUsageFlag_andReadsReportedCost()          // usage.cost 0.0012 → reportedCostUsd 0.0012
@Test void assistantTurn_sentAsAssistantRole()
@Test void listModels_openRouter_keepsImageModels_convertsPricePerMillion()  // "0.0000025" → 2.5
@Test void listModels_openAi_dropsNonChatModels()                       // [gpt-4o, text-embedding-3-small, whisper-1] → [gpt-4o]
@Test void http500_retryable_http401_notRetryable_noKeyInMessage()
// AiClientTest (soxta adapter bilan)
@Test void complete_retriesOnceOnRetryable()                            // 1-chi chaqiruv 503, 2-chisi OK → 2 chaqiruv
@Test void complete_noRetryOn4xx()
@Test void availableProviders_onlyThoseWithKeys()
```

- [ ] **Step 2:** `./mvnw test -Dtest='OpenAiCompatibleAdapterTest,AiClientTest'` → FAIL.
- [ ] **Step 3:** Fayllarni yozing.
- [ ] **Step 4:** Test → `BUILD SUCCESS`.
- [ ] **Step 5:** `git commit -m "feat(ai): provider contract and OpenAI/OpenRouter adapter"`

### Task 8: Anthropic adapter

**Files:**
- Create: `ai/adapter/AnthropicAdapter.java`
- Test: `ai/adapter/AnthropicAdapterTest.java`

**Interfaces:**
- Consumes: Task 7 kontrakti.
- Produces: `AiAdapter` (`providers() = {ANTHROPIC}`).

So'rov va javob:
- `POST {base}/messages`, sarlavhalar `x-api-key: {key}`, `anthropic-version: 2023-06-01`.
- Body: `model`, `max_tokens: 2048`, `system`, `messages` (rol `user` / `assistant`). Content: har bir rasm uchun `{"type":"image","source":{"type":"base64","media_type":…,"data":…}}`, so'ng `{"type":"text"}`. `jsonOutput` e'tiborsiz qoldiriladi (JSON prompt orqali so'raladi).
- Javob: `content[]` ichidagi `type=="text"` bloklar birlashtiriladi; `usage.input_tokens` / `output_tokens`.
- `listModels`: `GET {base}/models` → `id`, `display_name`, `supportsImages = null`.

- [ ] **Step 1: Failing tests:**

```java
@Test void complete_sendsHeaders_systemField_base64ImageBlock()
@Test void complete_joinsTextBlocks_readsUsage()
@Test void listModels_mapsDisplayName()
@Test void status529_isRetryable()
```

- [ ] **Step 2:** `./mvnw test -Dtest=AnthropicAdapterTest` → FAIL.
- [ ] **Step 3:** Adapterni yozing.
- [ ] **Step 4:** Test → `BUILD SUCCESS`.
- [ ] **Step 5:** `git commit -m "feat(ai): Anthropic adapter"`

### Task 9: Gemini adapter

**Files:**
- Create: `ai/adapter/GeminiAdapter.java`
- Test: `ai/adapter/GeminiAdapterTest.java`

**Interfaces:**
- Consumes: Task 7 kontrakti.
- Produces: `AiAdapter` (`providers() = {GEMINI}`).

So'rov va javob:
- `POST {base}/models/{model}:generateContent`, sarlavha `x-goog-api-key: {key}`.
- Body: `systemInstruction.parts[0].text`; `contents[]` (rol `user` / `model`); har bir rasm `{"inline_data":{"mime_type":…,"data":…}}`, so'ng `{"text":…}`; `jsonOutput` bo'lsa `generationConfig.responseMimeType = "application/json"`.
- Javob: `candidates[0].content.parts[].text` birlashtiriladi; `usageMetadata.promptTokenCount` / `candidatesTokenCount`.
- `listModels`: `GET {base}/models?pageSize=1000`. Faqat `supportedGenerationMethods` ichida `generateContent` borlari olinadi, `models/` prefiksi kesiladi, `supportsImages = null`.

- [ ] **Step 1: Failing tests:**

```java
@Test void complete_sendsKeyHeader_inlineData_jsonMimeType()
@Test void assistantTurn_hasRoleModel()
@Test void complete_readsUsageMetadata()
@Test void listModels_stripsPrefix_keepsGenerateContentOnly()
```

- [ ] **Step 2:** `./mvnw test -Dtest=GeminiAdapterTest` → FAIL.
- [ ] **Step 3:** Adapterni yozing.
- [ ] **Step 4:** Test → `BUILD SUCCESS`.
- [ ] **Step 5:** `git commit -m "feat(ai): Gemini adapter"`

### Task 10: AI sozlamalari — faol va nomzod model, sinov rejimi

**Files:**
- Create: `ai/settings/{AiSettings,AiSettingsRepository,AiSettingsChange,AiSettingsChangeRepository,AiSettingsService,ModelSelection,AiSettingsView}.java`
- Create: `db/changelog/changes/003-ai-settings.sql`:
  - `ai_settings` — bitta qator `id=1`, insert bilan birga: `active_provider`, `active_model`, `candidate_provider`, `candidate_model`, `candidate_test_ok`, `updated_by`, `updated_at`;
  - `ai_settings_change` — `id`, `changed_by`, `old_provider`, `old_model`, `new_provider`, `new_model`, `changed_at`.
- Test: `ai/settings/AiSettingsServiceTest.java` (integration)

**Interfaces:**
- Consumes: `AppUser.aiTestMode`, `AiProvider`.
- Produces:

```java
record ModelSelection(AiProvider provider, String model, boolean candidate) {}
record AiSettingsView(ModelSelection active, ModelSelection candidate, boolean candidateTestOk) {}  // nullable maydonlar
Optional<ModelSelection> selectFor(AppUser user);   // admin sinov rejimida va nomzod bor → nomzod; aks holda faol
void setCandidate(AiProvider p, String model, AppUser admin);   // candidate_test_ok=false
void startTestMode(AppUser admin);                  // nomzod bo'lmasa IllegalStateException
void stopTestMode(AppUser admin);
void markCandidateTested(ModelSelection used);      // used nomzodga teng bo'lsa → test_ok=true
ModelSelection activate(AppUser admin);             // test_ok bo'lmasa IllegalStateException; change yozadi; nomzodni tozalaydi; barcha adminlarning ai_test_mode=false
void cancelCandidate(AppUser admin);                // nomzod tozalanadi + sinov rejimi o'chadi
AiSettingsView view();
```

- [ ] **Step 1: Failing tests:**

```java
@Test void selectFor_noActive_isEmpty()
@Test void selectFor_adminInTestMode_getsCandidate_othersGetActive()
@Test void activate_beforeSuccessfulTest_throws()
@Test void tested_thenActivate_movesCandidateToActive_logsChange_turnsOffTestMode()
@Test void setCandidate_resetsTestOk()
@Test void cancelCandidate_turnsOffTestMode()
```

- [ ] **Step 2:** `./mvnw test -Dtest=AiSettingsServiceTest` → FAIL.
- [ ] **Step 3:** Fayllarni yozing.
- [ ] **Step 4:** Test → `BUILD SUCCESS`.
- [ ] **Step 5:** `git commit -m "feat(ai): active/candidate model settings with test mode"`

### Task 11: Narxlar va AI xarajatlari

**Files:**
- Create: `ai/pricing/{ModelPrice,ModelPriceRepository,Price,PriceService,OpenRouterIdMapper,CostCalculator,PriceSyncJob}.java`
- Create: `ai/usage/{AiUsageLog,AiUsageLogRepository,AiPurpose,UsageRecord,AiUsageService}.java`
- Create: `db/changelog/changes/004-ai-pricing-usage.sql`:
  - `ai_model_price` — `provider`, `model`, `input_per_m numeric(14,6)`, `output_per_m numeric(14,6)`, `source`, `effective_from date`, `checked_at timestamptz`, unique `(provider, model, effective_from)`;
  - `ai_usage_log` — spec §8.4 + `cost_usd numeric(14,8) null`.
- Test: `ai/pricing/{OpenRouterIdMapperTest,CostCalculatorTest,PriceServiceTest}.java`, `ai/usage/AiUsageServiceTest.java`

**Interfaces:**
- Consumes: `AiClient.listModels(OPENROUTER)`, `ModelInfo`, `ModelSelection`, `AiCompletion`, `Clock`.
- Produces:

```java
record Price(BigDecimal inputPerM, BigDecimal outputPerM, String source) {}
Optional<String> OpenRouterIdMapper.map(AiProvider p, String model);
BigDecimal CostCalculator.cost(Price price, int inputTokens, int outputTokens);      // scale 8, HALF_UP
Optional<Price> PriceService.priceFor(AiProvider p, String model, LocalDate date);   // o'z qatori ≤ date eng oxirgisi; bo'lmasa (p≠OPENROUTER) OpenRouter'dagi mos qator
void PriceService.saveManual(AiProvider p, String model, BigDecimal in, BigDecimal out, LocalDate from); // source ADMIN
int PriceService.syncFromOpenRouter(List<ModelInfo> catalog, LocalDate today);       // faqat narx o'zgarganda qator qo'shadi; checked_at yangilanadi
enum AiPurpose { ANALYZE, CLARIFY, RENAME, TEST }
record UsageRecord(AppUser user, ModelSelection model, AiPurpose purpose, AiCompletion completion, boolean success, String errorCode, Long mealId) {}
void AiUsageService.record(UsageRecord r);   // xarajat: reportedCostUsd → bo'lmasa priceFor(today) → bo'lmasa null
```

`OpenRouterIdMapper`:
- `OPENAI` → `openai/{model}`;
- `GEMINI` → `google/{model}`;
- `OPENROUTER` → o'zgarishsiz;
- `ANTHROPIC` → oxiridagi `-\d{8}` sana kesiladi, so'ng oxirgi `-(\d+)-(\d+)$` → `-$1.$2`, oldiga `anthropic/` qo'shiladi.

`PriceSyncJob`: `@Scheduled(cron = "0 0 3 * * *", zone = "Asia/Tashkent")`, istisnolarni ushlab logga yozadi.

- [ ] **Step 1: Failing tests:**

```java
@Test void mapper() {
  assertThat(map(ANTHROPIC, "claude-sonnet-4-5-20250929")).hasValue("anthropic/claude-sonnet-4.5");
  assertThat(map(OPENAI, "gpt-4o")).hasValue("openai/gpt-4o");
  assertThat(map(GEMINI, "gemini-2.5-flash")).hasValue("google/gemini-2.5-flash");
}
@Test void cost() { assertThat(CostCalculator.cost(new Price(bd("2.5"), bd("10"), "X"), 1000, 500)).isEqualByComparingTo("0.0075"); }
@Test void sync_insertsOnlyWhenChanged_keepsHistory()   // 1-kun 2 qator; 2-kun o'sha narx → 0; o'zgargan narx → yangi effective_from, eskisi qoladi
@Test void priceFor_directFallsBackToMappedOpenRouter_manualWins_latestOnOrBeforeDate()
@Test void usage_prefersReportedCost_elsePrice_elseNull()
```

- [ ] **Step 2:** `./mvnw test -Dtest='OpenRouterIdMapperTest,CostCalculatorTest,PriceServiceTest,AiUsageServiceTest'` → FAIL.
- [ ] **Step 3:** Fayllarni yozing.
- [ ] **Step 4:** Test → `BUILD SUCCESS`.
- [ ] **Step 5:** `git commit -m "feat(ai): price history, daily OpenRouter sync and usage cost"`

### Task 12: FoodAnalyzer — tahlil, validatsiya, kunlik limit

**Files:**
- Create: `ai/food/{Per100g,GramsSource,InputKind,FoodItemEstimate,QuestionType,AiQuestion,AnalysisResult,AnalysisRequest,AnalysisContext,AnalysisOutcome,AnalysisParser,AnalysisParseException,PromptFactory,FoodAnalyzer,AiNotConfiguredException,DailyLimitExceededException,AiUnavailableException}.java`
- Create: `ai/usage/DailyLimitService.java`
- Create: `src/main/resources/prompts/food-analysis-system.txt`, `prompts/fix-json.txt`
- Test: `ai/food/{AnalysisParserTest,FoodAnalyzerTest}.java`, `ai/usage/DailyLimitServiceTest.java`

**Interfaces:**
- Consumes: `AiClient`, `AiSettingsService`, `AiUsageService`, `AdminNotifier`, `AiProperties`.
- Produces:

```java
record Per100g(BigDecimal kcal, BigDecimal protein, BigDecimal fat, BigDecimal carbs) {}
enum GramsSource { ESTIMATED, LABEL, USER }   enum InputKind { DISH, PACKAGED, LABEL }   enum QuestionType { GRAMS, CHOICE, TEXT }
record FoodItemEstimate(String name, String canonicalName, BigDecimal grams, GramsSource gramsSource, Per100g per100g,
                        int identificationConfidence, int portionConfidence) {}
record AiQuestion(int itemIndex, QuestionType type, String text, List<String> options) {}
record AnalysisResult(boolean isFood, InputKind kind, List<FoodItemEstimate> items, List<AiQuestion> questions, String note, String rawJson) {}
record AnalysisContext(String previousJson, String userAnswer) {}
record AnalysisRequest(AppUser user, List<ImageInput> images, String text, AnalysisContext context, AiPurpose purpose, Long mealId) {}
record AnalysisOutcome(AnalysisResult result, ModelSelection model) {}
AnalysisResult AnalysisParser.parse(String raw);       // AnalysisParseException
AnalysisOutcome FoodAnalyzer.analyze(AnalysisRequest req);
boolean DailyLimitService.tryConsume(AppUser u);  int DailyLimitService.remaining(AppUser u);
```

**Parser qoidalari:**
- ` ``` ` belgilari kesiladi, eng tashqi `{…}` olinadi.
- Ishonch 0..100 oralig'iga cheklanadi.
- `grams ≤ 0 yoki > 5000`, yoki `kcal/100 g < 0 yoki > 900` bo'lgan taom tashlanadi.
- `itemIndex` noto'g'ri bo'lgan savol tashlanadi; variantlar ko'pi bilan 6 ta.
- `is_food=true` bo'lib, taom qolmasa → `AnalysisParseException`.
- JSON shakli — spec §8.3.

**Prompt talablari:**
- Nom, savol va izoh foydalanuvchi tilida (o'zbek, lotin).
- `canonical_name` inglizcha, kichik harf, birlik shaklda.
- Ishonch 0–100.
- Savol faqat kerak bo'lsa, ko'pi bilan 3 ta; `GRAMS` uchun 3 ta raqamli variant.
- Yorliq bo'lsa `kind=LABEL`, qiymatlar yorliqdan olinadi.
- Ovqat bo'lmasa `is_food=false`, `items=[]`.
- Faqat JSON qaytariladi.

**Kunlik limit:**
- Redis kaliti `lifelog:ai-limit:{userId}:{yyyyMMdd}` (foydalanuvchi vaqt zonasidagi sana): `INCR`, `EXPIRE 172800`.
- Adminlarga cheklov yo'q. Limit = `user.dailyAiLimit`, bo'lmasa `AiProperties.dailyLimitPerUser`.

**`analyze` qadamlari:**
1. `selectFor(user)`, bo'lmasa `AiNotConfiguredException`.
2. `tryConsume`, bo'lmasa `DailyLimitExceededException`.
3. Chaqiruv: system prompt + `USER` turn (rasmlar + matn). Kontekst bo'lsa, qo'shimcha `ASSISTANT` (previousJson) va `USER` (userAnswer) turnlari.
4. `AiHttpException` → usage (`success=false`) yoziladi + `notifyAiErrorThrottled` + `AiUnavailableException`.
5. Parse xatosi → `ASSISTANT` (javob) + `USER` (fix-json) bilan 1 marta qayta so'raladi. Yana xato bo'lsa → `AiUnavailableException`.
6. Har bir chaqiruv usage'ga yoziladi. `purpose` nomzod modelda `TEST`, aks holda so'rovdagi. Nomzod model bilan muvaffaqiyatli bo'lsa → `markCandidateTested`.

- [ ] **Step 1: Failing tests:**

```java
// AnalysisParserTest
@Test void stripsCodeFences() @Test void clampsConfidence() @Test void dropsItemGramsOver5000_orKcalOver900()
@Test void dropsQuestionWithBadIndex_trimsOptionsTo6() @Test void notFood_allowsEmptyItems() @Test void foodWithoutValidItems_throws()
// DailyLimitServiceTest
@Test void user_blockedAfter50_adminUnlimited_personalLimitOverrides()
// FoodAnalyzerTest (Mockito)
@Test void noActiveModel_throwsNotConfigured_noAiCall()
@Test void limitExceeded_throws_noAiCall()
@Test void invalidThenValidJson_secondCallHasFixTurns_twoUsageRecords()
@Test void twoInvalidJson_throwsUnavailable()
@Test void httpError_notifiesAdmins_throwsUnavailable()
@Test void candidateModel_marksTested_purposeTest()
```

- [ ] **Step 2:** `./mvnw test -Dtest='AnalysisParserTest,DailyLimitServiceTest,FoodAnalyzerTest'` → FAIL.
- [ ] **Step 3:** Fayllarni va promptlarni yozing.
- [ ] **Step 4:** Test → `BUILD SUCCESS`.
- [ ] **Step 5:** `git commit -m "feat(ai): food analyzer with validation, JSON repair and daily limit"`

---

# Bosqich 3 — Ovqat

### Task 13: Ovqat modeli va hisob-kitob

**Files:**
- Create: `meal/{Meal,MealItem,MealStatus,MealType,MealInputType,MealRepository,NutritionCalculator,MealTotals,MealTypeResolver}.java`
- Create: `meal/food/{FoodReference,FoodReferenceRepository,FoodSource}.java`
- Create: `db/changelog/changes/005-meal.sql` — `meal`, `meal_item`, `food_reference` (spec §9; qo'shimcha `meal.question_index int default 0`, `meal.test_run boolean default false`; indeks `meal(user_id, local_date, status)`)
- Test: `meal/{NutritionCalculatorTest,MealTypeResolverTest,MealRepositoryTest}.java`

**Interfaces:**
- Consumes: `Per100g`, `GramsSource`.
- Produces:

```java
enum MealStatus { DRAFT, SAVED, CANCELLED, DELETED }  enum MealType { BREAKFAST, LUNCH, DINNER, SNACK }  enum MealInputType { PHOTO, TEXT, LABEL }
enum FoodSource { AI, LABEL }
record MealTotals(int kcal, int protein, int fat, int carbs) {}
static BigDecimal NutritionCalculator.amount(BigDecimal per100, BigDecimal grams);   // per100*grams/100, kesilmaydi
static MealTotals NutritionCalculator.totals(List<MealItem> items);                  // yig'indi, oxirida HALF_UP butunga
static int NutritionCalculator.itemKcal(MealItem item);
static int NutritionCalculator.confidence(int identification, int portion);         // round(i*p/100.0)
static MealType MealTypeResolver.resolve(LocalTime localTime);
```

`Meal.items` — `@OneToMany(cascade = ALL, orphanRemoval = true) @OrderBy("position")`. `ai_raw_response` — jsonb (`String`).

- [ ] **Step 1: Failing tests:**

```java
@Test void kcal_300gAt160_is480()                 // itemKcal == 480
@Test void confidence() { assertThat(confidence(85, 45)).isEqualTo(38); assertThat(confidence(85, 100)).isEqualTo(85); }
@Test void totals_roundAtEnd()                    // 2 ta taom: 33.4 + 33.4 kkal → 67
@Test void mealType_windows()                     // 05:00,10:59→BREAKFAST; 11:00→LUNCH; 16:00→DINNER; 22:00,04:59→SNACK
@Test void meal_savedWithItems_cascade_andRawJsonRoundTrip()
```

- [ ] **Step 2:** `./mvnw test -Dtest='NutritionCalculatorTest,MealTypeResolverTest,MealRepositoryTest'` → FAIL.
- [ ] **Step 3:** Fayllarni yozing.
- [ ] **Step 4:** Test → `BUILD SUCCESS`.
- [ ] **Step 5:** `git commit -m "feat(meal): meal model and nutrition math"`

### Task 14: MealService, taomlar jadvali, qoralama muddati

**Files:**
- Create: `meal/{MealService,MealNotFoundException,MealNotActiveException,DraftExpiryJob}.java`, `meal/food/FoodReferenceService.java`, `config/MealProperties.java`
- Modify: `application.yaml` — `lifelog.meal: { max-photos: 5, album-wait: 2s, max-clarification-rounds: 2, draft-ttl: 24h }`
- Test: `meal/MealServiceTest.java`, `meal/food/FoodReferenceServiceTest.java` (integration)

**Interfaces:**
- Consumes: Task 13 modeli, `AnalysisOutcome`, `Clock`.
- Produces:

```java
Meal createDraft(AppUser u, MealInputType type, String caption, AnalysisOutcome outcome, Instant eatenAt);  // rasmlar Task 16'da linkToMeal bilan bog'lanadi
Meal get(AppUser u, long mealId);                                    // boshqa odamniki → MealNotFoundException
Meal applyGrams(AppUser u, long mealId, int position, BigDecimal grams, boolean correction); // USER, portion=100; correction → user_corrected
Meal advanceQuestion(AppUser u, long mealId);
Meal replaceItems(AppUser u, long mealId, AnalysisOutcome outcome);  // canonical_name mos USER grammlar saqlanadi; round++; question_index=0
Meal renameItem(AppUser u, long mealId, int position, AnalysisOutcome per100Source);  // 1-taomning nomi va 100 g qiymatlari; gramm saqlanadi; user_corrected
Meal addItems(AppUser u, long mealId, AnalysisOutcome outcome);
Meal removeItem(AppUser u, long mealId, int position);
Meal changeType(AppUser u, long mealId, MealType type);
Meal confirm(AppUser u, long mealId);       // DRAFT→SAVED; allaqachon SAVED → o'zgarishsiz qaytadi; boshqa holat → MealNotActiveException
Meal cancel(AppUser u, long mealId);        // DRAFT→CANCELLED
Meal softDelete(AppUser u, long mealId);    // SAVED→DELETED
int expireDrafts(Instant now);              // DRAFT va created_at < now − draftTtl → CANCELLED
int todayTotalKcal(AppUser u);              // SAVED, local_date = bugun (u.timezone)
// FoodReferenceService
Long recordAiEstimate(FoodItemEstimate e, String model, boolean fromLabel);  // spec §7.5 qoidalari; times_used++
void recordUserCorrection(String canonicalName);                            // user_corrected_count++, qiymatlar o'zgarmaydi
```

- `createDraft`: `local_date` va `meal_type` `eatenAt`ning foydalanuvchi zonasidagi vaqtidan olinadi. `test_run = outcome.model().candidate()`. Tahrirlash metodlari faqat `DRAFT` va `SAVED` holatda ishlaydi, aks holda `MealNotActiveException`.
- `DraftExpiryJob`: `@Scheduled(cron = "0 */30 * * * *")`.

- [ ] **Step 1: Failing tests:**

```java
@Test void createDraft_localDateInUserTz()        // eatenAt 2026-12-05T19:30Z, Asia/Tashkent → local_date 2026-12-06, SNACK
@Test void createDraft_recordsFoodReferences()
@Test void applyGrams_setsUserSource_portion100()
@Test void replaceItems_keepsUserGrams_incrementsRound_resetsQuestionIndex()
@Test void confirmTwice_idempotent_cancelledConfirm_throws()
@Test void otherUsersMeal_throwsNotFound()
@Test void softDelete_keepsRow_withStatusDeleted()
@Test void expireDrafts_onlyOlderThan24h()
// FoodReferenceServiceTest
@Test void aiDoesNotOverwriteTrusted() @Test void labelOverwritesAndTrusts()
@Test void userCorrection_incrementsCount_keepsValues() @Test void timesUsedIncrements()
```

- [ ] **Step 2:** `./mvnw test -Dtest='MealServiceTest,FoodReferenceServiceTest'` → FAIL.
- [ ] **Step 3:** Fayllarni yozing.
- [ ] **Step 4:** Test → `BUILD SUCCESS`.
- [ ] **Step 5:** `git commit -m "feat(meal): meal lifecycle, food reference collection, draft expiry"`

### Task 15: Rasm saqlash (S3 API: MinIO / Amazon S3)

**Files:**
- Create: `storage/{Attachment,AttachmentKind,AttachmentRepository,AttachmentStorage,S3AttachmentStorage,UnconfiguredAttachmentStorage,AttachmentService,StoredPhoto}.java`, `config/S3Properties.java`, `config/S3Config.java`
- Create: `db/changelog/changes/006-attachment.sql` — `attachment` (spec §9), `meal_attachment(meal_id, attachment_id, position, primary key(meal_id, attachment_id))`
- Modify: `pom.xml` — `software.amazon.awssdk:bom:2.46.7` (import) + `software.amazon.awssdk:s3`; `application.yaml` `lifelog.s3.*` ← `S3_REGION`, `S3_BUCKET`, `S3_ACCESS_KEY`, `S3_SECRET_KEY`, `S3_ENDPOINT`
- Test: `storage/AttachmentServiceTest.java`, `support/FakeAttachmentStorage.java`

**Interfaces:**
- Consumes: `TelegramApi.downloadFile`, `PhotoSize`, `Meal`.
- Produces:

```java
interface AttachmentStorage { void put(String key, byte[] bytes, String mimeType); byte[] get(String key); }
record StoredPhoto(Attachment attachment, byte[] bytes) {}
StoredPhoto AttachmentService.storeTelegramPhoto(AppUser u, List<PhotoSize> sizes, String mediaGroupId);
static PhotoSize AttachmentService.choose(List<PhotoSize> sizes);   // uzun tomoni ≤1600 eng kattasi, bo'lmasa eng kichigi
void AttachmentService.linkToMeal(Meal meal, List<Attachment> attachments);   // tartib saqlanadi
Optional<Attachment> AttachmentService.firstForMeal(long mealId);
```

- `S3Client`: `region`, `StaticCredentialsProvider`. `endpoint` bo'sh bo'lmasa (MinIO) `endpointOverride` + `forcePathStyle(true)`.
- `endpoint` to'ldirilgan bo'lsa, ishga tushganda (`ApplicationReadyEvent`) `headBucket` → `NoSuchBucketException` bo'lsa `createBucket`. Amazon'da (endpoint bo'sh) bucket yaratilmaydi.
- `bucket` bo'sh bo'lsa `UnconfiguredAttachmentStorage` ishlaydi (ishlatilganda `IllegalStateException("storage.not_configured")`).
- Mime `image/jpeg`, kengaytma `jpg`.

- [ ] **Step 1: Failing tests:**

```java
@Test void store_downloadsChosenSize_putsUnderUserMonthKey()   // kalit "users/{id}/2026/12/{attId}.jpg" ko'rinishida (Clock 2026-12-06)
@Test void choose_largestUpTo1600_elseSmallest()
@Test void linkToMeal_keepsOrder_firstForMeal()
```

- [ ] **Step 2:** `./mvnw test -Dtest=AttachmentServiceTest` → FAIL.
- [ ] **Step 3:** Fayllarni yozing.
- [ ] **Step 4:** Test → `BUILD SUCCESS`.
- [ ] **Step 5:** `git commit -m "feat(storage): S3 photo storage and attachments"`

### Task 16: Ovqat kiritish (rasm, albom, matn) va natija kartasi

**Files:**
- Create: `meal/bot/{MealIntakeHandler,MealIntakeService,MediaGroupBuffer,MealCardRenderer,RenderedCard,TodayLine}.java`
- Modify: `messages_uz.properties`
- Test: `meal/bot/{MealCardRendererTest,MealIntakeFlowTest}.java`

**Interfaces:**
- Consumes: `FoodAnalyzer`, `MealService`, `AttachmentService`, `UpdateDispatcher.submitForUser`, `MealProperties`, `TelegramApi`, `Msg`.
- Produces:

```java
record RenderedCard(String text, InlineKeyboardMarkup keyboard) {}
RenderedCard MealCardRenderer.render(Meal meal);
String TodayLine.render(AppUser u);                    // "Bugun: {kkal} kkal" (Task 19 normani qo'shadi)
void MealIntakeService.processPhotos(AppUser u, long chatId, List<List<PhotoSize>> photos, String caption);
void MealIntakeService.processText(AppUser u, long chatId, String text);
void MediaGroupBuffer.add(AppUser u, long chatId, String mediaGroupId, List<PhotoSize> sizes, String caption);
```

**Karta** (spec §7.3 namunasidagi kabi):
- Taom qatori: `meal.item_line={0}, {1}{2} g — {3} kkal (ishonch: {4}%)`. `{1}` gramm `ESTIMATED` bo'lsa `~`, aks holda bo'sh.
- Jami: `meal.totals=Jami: {0} kkal · Oqsil {1} g · Yog'' {2} g · Uglevod {3} g`.
- `test_run` bo'lsa: `meal.test_tag=🧪 nomzod: {0}/{1}`.
- Javob berilmagan birinchi savol (`question_index`; savollar `ai_raw_response`dan `AnalysisParser` bilan olinadi):
  - `GRAMS` → variant tugmalari `m:q:{mealId}:{qIdx}:{optIdx}` + `[Boshqa…]` `m:o:{mealId}:{qIdx}` + `[Bilmayman]` `m:x:{mealId}:{qIdx}`;
  - `CHOICE` → variantlar + `[Boshqa…]`;
  - `TEXT` → `[Javob yozish]` `m:o:…` + `[Bilmayman]`.
- Oxirgi qator: `[✅ Yedim]` `m:y:{mealId}`, `[✏️ To'g'rilash]` `e:m:{mealId}`, `[❌ Bekor qilish]` `m:n:{mealId}`.

**Oqim:**
1. `meal.analyzing` xabari yuboriladi (id `bot_message_id` sifatida saqlanadi).
2. Rasmlar saqlanadi.
3. `analyze`.
4. `is_food=false` → xabar `meal.not_food` ga tahrirlanadi. Aks holda `createDraft` (`kind=LABEL` → `MealInputType.LABEL`) → `attachmentService.linkToMeal(meal, rasmlar)` → xabar karta bilan tahrirlanadi.
- Xatolar: `DailyLimitExceededException` → `ai.limit_reached`; `AiNotConfiguredException` → `ai.not_configured`; `AiUnavailableException` → `ai.unavailable`.

**Albom:**
- Redis `RPUSH lifelog:mg:{mediaGroupId}` (JSON), `EXPIRE 60`.
- Ro'yxat uzunligi 1 bo'lsa → `TaskScheduler` bilan `albumWait`dan keyin flush rejalashtiriladi.
- Flush: `LRANGE` + `DEL` → birinchi 5 ta → `submitForUser(…, processPhotos)`.
- Albomsiz rasm darhol ishlanadi.

`MealIntakeHandler` (`order()` = `Integer.MAX_VALUE`): rasm yoki oddiy matn (buyruq yoki menyu emas), rol `USER`/`ADMIN`.

- [ ] **Step 1: Failing tests:**

```java
@Test void itemLine_estimatedHasTilde()           // "Palov, ~300 g — 480 kkal (ishonch: 38%)"
@Test void totalsLine() @Test void gramsQuestion_buttons_plusOtherAndDontKnow() @Test void noQuestions_onlyActionRow()
@Test void testRun_showsCandidateTag() @Test void allCallbackData_under64Bytes()
// MealIntakeFlowTest (@MockitoBean FoodAnalyzer)
@Test void photo_placeholderThenCard_draftCreated()
@Test void notFood_placeholderEdited_noMeal()
@Test void limitExceeded_showsLimitMessage()
@Test void text_createsTextDraft()
@Test void album3Photos_oneAnalysisWith3Images()  // Awaitility ≤5s
@Test void album7Photos_usesFirst5()
```

- [ ] **Step 2:** `./mvnw test -Dtest='MealCardRendererTest,MealIntakeFlowTest'` → FAIL.
- [ ] **Step 3:** Fayllarni yozing (test uchun `org.awaitility:awaitility` — Boot BOM'da bor).
- [ ] **Step 4:** Test → `BUILD SUCCESS`.
- [ ] **Step 5:** `git commit -m "feat(meal): photo/album/text intake and result card"`

### Task 17: Aniqlashtirish va tasdiqlash

**Files:**
- Create: `meal/bot/{MealCallbackHandler,MealAnswerStateHandler}.java`
- Test: `meal/bot/MealClarifyConfirmFlowTest.java`

**Interfaces:**
- Consumes: `MealService`, `FoodAnalyzer`, `MealCardRenderer`, `TodayLine`, `UserStateService`, `NumberInput`, `MealProperties.maxClarificationRounds`.
- Produces: `CallbackHandler` prefiksi `m`. Holat `MEAL_ANSWER`, payload `{mealId, q}`.

Qoidalar:
- `qIdx ≠ meal.question_index`, yoki ovqat `DRAFT` / `SAVED` emas → toast `meal.stale`, hech narsa o'zgarmaydi.
- **`GRAMS` javobi** (tugma yoki yozib): `applyGrams(correction=false)` → `advanceQuestion` → karta qayta chiziladi. AI chaqirilmaydi.
- **`CHOICE` / `TEXT` javobi:** `clarification_round < 2` bo'lsa `analyze(CLARIFY, context = {meal.ai_raw_response, "{savol}: {javob}"})` → `replaceItems`. Aks holda faqat `advanceQuestion`.
- **`m:x`** → `advanceQuestion`.
- **`m:o`** → holat `MEAL_ANSWER` + `meal.answer_prompt`. Noto'g'ri raqam → `input.invalid_number`, holat saqlanadi.
- **`m:y`** → `confirm` → karta `meal.saved` + `TodayLine` ga tahrirlanadi, tugmalar olinadi. Ikkinchi bosish natijani o'zgartirmaydi.
- **`m:n`** → `cancel` → `meal.cancelled`.

- [ ] **Step 1: Failing tests:**

```java
@Test void gramsOption_updatesCard_noAiCall()
@Test void otherThenTypedGrams_parsed_stateCleared()      // "350 g"
@Test void invalidNumber_reprompts_keepsState()
@Test void choiceAnswer_callsClarify_withPreviousJsonAndAnswer()
@Test void afterTwoRounds_choiceAdvances_withoutAiCall()
@Test void dontKnow_advancesQuestion()
@Test void confirmTwice_oneSavedMeal_todayTotalCountedOnce()
@Test void staleQuestionIndex_toastStale_noChange()
@Test void cancelledMeal_anyButton_toastStale()
```

- [ ] **Step 2:** `./mvnw test -Dtest=MealClarifyConfirmFlowTest` → FAIL.
- [ ] **Step 3:** Handler'larni yozing.
- [ ] **Step 4:** Test → `BUILD SUCCESS`.
- [ ] **Step 5:** `git commit -m "feat(meal): clarification answers, confirm and cancel"`

### Task 18: To'g'rilash menyusi

**Files:**
- Create: `meal/bot/{MealEditCallbackHandler,MealEditStateHandler}.java`
- Test: `meal/bot/MealEditFlowTest.java`

**Interfaces:**
- Consumes: `MealService`, `FoodAnalyzer` (`RENAME` — matn `"{nom}, 100 g"`), `FoodReferenceService.recordUserCorrection`, `MealCardRenderer`.
- Produces: `CallbackHandler` prefiksi `e`; holatlar `MEAL_EDIT_GRAMS`, `MEAL_EDIT_NAME`, `MEAL_ADD_ITEM`, payload `{mealId, pos}`.

Callback'lar:
- `e:m:{mealId}` — taomlar ro'yxati, `[➕ Taom qo'shish]` `e:a:{mealId}`, `[🍽 Ovqat turi]` `e:t:{mealId}`, `[⬅️ Orqaga]` `e:b:{mealId}`;
- `e:i:{mealId}:{pos}` — `[Gramm]` `e:g:…`, `[Nomi]` `e:r:…`, `[O'chirish]` `e:d:…`;
- `e:s:{mealId}:{TYPE}` — ovqat turini o'rnatish.

Qoidalar:
- Gramm → `applyGrams(correction=true)` + `recordUserCorrection`.
- Nom → `RENAME` tahlili → `renameItem` + `recordUserCorrection`.
- Qo'shish → matnli tahlil (`ANALYZE`) → `addItems`.
- `SAVED` ovqatni tahrirlash kunlik jamini o'zgartiradi. `CANCELLED` / `DELETED` → `meal.stale`.

- [ ] **Step 1: Failing tests:**

```java
@Test void editGrams_marksUserCorrected_recordsCorrection()
@Test void rename_usesRenameAnalysis_keepsGrams_updatesPer100()
@Test void removeItem() @Test void addItem_appendsAnalyzedItems() @Test void changeType()
@Test void editSavedMeal_changesTodayTotal() @Test void editCancelled_stale()
```

- [ ] **Step 2:** `./mvnw test -Dtest=MealEditFlowTest` → FAIL.
- [ ] **Step 3:** Handler'larni yozing.
- [ ] **Step 4:** Test → `BUILD SUCCESS`.
- [ ] **Step 5:** `git commit -m "feat(meal): edit menu (grams, name, items, meal type)"`

---

# Bosqich 4 — Profil va hisobotlar

### Task 19: Profil va kunlik norma

**Files:**
- Create: `profile/{UserProfile,Sex,ActivityLevel,Goal,UserProfileRepository,NormCalculator,ProfileService,ManualTargetResult}.java`, `config/NormProperties.java`
- Create: `profile/bot/{OnboardingListener,ProfileCallbackHandler,ProfileStateHandler,ProfileHandler}.java`
- Create: `db/changelog/changes/007-user-profile.sql` (spec §9 + `onboarding_completed boolean`)
- Modify: `application.yaml`, `meal/bot/TodayLine.java`, `messages_uz.properties`
- Test: `profile/{NormCalculatorTest,ProfileServiceTest}.java`, `profile/bot/OnboardingFlowTest.java`

**Interfaces:**
- Consumes: `UserApprovedEvent`, `UserStateService`, `NumberInput`, `Clock`.
- Produces:

```java
enum Sex { MALE, FEMALE }  enum ActivityLevel { SEDENTARY, LIGHT, MODERATE, ACTIVE, VERY_ACTIVE }  enum Goal { LOSE, MAINTAIN, GAIN }
OptionalInt NormCalculator.calculate(Sex s, int age, int heightCm, BigDecimal weightKg, ActivityLevel a, Goal g);
record ManualTargetResult(boolean belowFloor) {}
UserProfile ProfileService.getOrCreate(AppUser u);  int ProfileService.age(UserProfile p);
OptionalInt ProfileService.recalcTarget(AppUser u);                 // target_manual bo'lsa o'zgartirmaydi
ManualTargetResult ProfileService.setManualTarget(AppUser u, int kcal);
// + har bir maydon uchun setter: setSex, setAge (birth_year = joriy yil − yosh), setHeight, setWeight, setActivity, setGoal
```

`application.yaml`:

```yaml
lifelog.norm:
  min-age: 18
  activity-factors: { SEDENTARY: 1.2, LIGHT: 1.375, MODERATE: 1.55, ACTIVE: 1.725, VERY_ACTIVE: 1.9 }
  goal-factors: { LOSE: 0.80, MAINTAIN: 1.00, GAIN: 1.15 }
  lose-floor: { FEMALE: 1200, MALE: 1500 }
```

**Formula:**
- BMR: erkak `10w + 6.25h − 5a + 5`, ayol `10w + 6.25h − 5a − 161`.
- Norma = BMR × faollik × maqsad. `LOSE` bo'lsa `max(floor)`. Natija eng yaqin 10 ga yaxlitlanadi.
- `age < 18` → `empty`.

**Onboarding** (`UserApprovedEvent`dan keyin; `OnboardingListener` — `@TransactionalEventListener(phase = AFTER_COMMIT, fallbackExecution = true)`):
1. `p:sex:{MALE|FEMALE}`.
2. Yosh — holat `PROFILE_AGE`.
3. Bo'y — `PROFILE_HEIGHT`.
4. Vazn — `PROFILE_WEIGHT`.
5. `p:act:{LEVEL}`.
6. `p:goal:{GOAL}`. 18 yoshgacha bu qadam o'tkazib yuboriladi: `goal = null`, norma yo'q, `profile.under18`.
7. Norma kartasi: `[✅ Qabul]` `p:ok`, `[✏️ O'zim kiritaman]` `p:man` (→ `PROFILE_MANUAL_TARGET`).
- Har qadamda `[Keyinroq]` `p:later` → `onboarding_completed = true`, normasiz.
- Chegaradan tashqari qiymat → qayta so'raladi, holat saqlanadi (global qarorlardagi oraliqlar).

**Profil ko'rinishi** (`/profil`, menyu 👤):
- Barcha maydonlar, norma, vaqt zonasi va eslatma ko'rsatiladi.
- Tahrirlash `p:edit:{FIELD}`.
- Vaqt zonasi: `Asia/Tashkent`, `Europe/Moscow`, `Asia/Dubai`, `Europe/Istanbul`, `Asia/Seoul` tugmalari + `[Boshqa]` → `PROFILE_TIMEZONE` (`ZoneId.of` bilan tekshiriladi).
- Eslatma: `HH:MM` → `PROFILE_REMINDER_TIME`, yoki `[🔕 O'chirish]` `p:rem:off`.
- Vazn, bo'y, yosh, faollik yoki maqsad o'zgarsa → `recalcTarget`.
- Qo'lda norma pastki chegaradan past bo'lsa → `profile.target_below_floor` ogohlantirishi bilan qabul qilinadi.

`TodayLine`: norma bor bo'lsa `Bugun: {jami} / {norma} kkal`.

- [ ] **Step 1: Failing tests:**

```java
@Test void norm_cases() {
  assertThat(calc(MALE, 30, 180, "80", MODERATE, MAINTAIN)).hasValue(2760);
  assertThat(calc(MALE, 30, 180, "80", MODERATE, LOSE)).hasValue(2210);
  assertThat(calc(MALE, 30, 180, "80", MODERATE, GAIN)).hasValue(3170);
  assertThat(calc(FEMALE, 25, 160, "50", SEDENTARY, LOSE)).hasValue(1200);   // 1165 → chegara
  assertThat(calc(MALE, 16, 175, "60", LIGHT, MAINTAIN)).isEmpty();
}
@Test void recalc_skippedWhenManual() @Test void manualBelowFloor_acceptedWithWarningFlag()
// OnboardingFlowTest
@Test void approve_fullOnboarding_showsNorm2760_thenAccept()
@Test void under18_skipsGoal_noTarget() @Test void later_completesWithoutTarget()
@Test void outOfRangeAge_reprompts() @Test void invalidTimezone_reprompts() @Test void todayLine_showsTarget()
```

- [ ] **Step 2:** `./mvnw test -Dtest='NormCalculatorTest,ProfileServiceTest,OnboardingFlowTest'` → FAIL.
- [ ] **Step 3:** Fayllarni yozing.
- [ ] **Step 4:** Test → `BUILD SUCCESS`.
- [ ] **Step 5:** `git commit -m "feat(profile): onboarding, daily norm and profile editing"`

### Task 20: Bugun, Hafta, Tarix

**Files:**
- Create: `report/{DailySummaryService,DaySummary,MealRow,ReportFormatter,TodayHandler,WeekHandler,HistoryHandler}.java`
- Test: `report/{ReportFormatterTest,DailySummaryServiceTest,HistoryFlowTest}.java`

**Interfaces:**
- Consumes: `MealRepository`, `ProfileService`, `AttachmentService.firstForMeal`, `MealService.softDelete`, `TelegramApi.sendPhoto`.
- Produces:

```java
record MealRow(long mealId, MealType type, String title, int kcal) {}
record DaySummary(LocalDate date, Map<MealType, Integer> kcalByType, MealTotals totals, OptionalInt target, Goal goal, List<MealRow> meals) {}
DaySummary DailySummaryService.day(AppUser u, LocalDate date);          // faqat SAVED
List<DaySummary> DailySummaryService.week(AppUser u, LocalDate endInclusive);  // 7 kun
String ReportFormatter.day(DaySummary s);  String ReportFormatter.week(List<DaySummary> days);
```

**Qolgan qator:**
- `LOSE` / `MAINTAIN`: jami ≤ norma → `report.remaining` `{norma − jami}`, aks holda `report.over`.
- `GAIN`: jami < norma → `report.missing`, aks holda `report.reached`.
- Norma yo'q → bu qator chiqmaydi.

**Hafta chizig'i:** 10 katak, to'lgani = `min(10, round(jami / norma × 10))` ta `█`, qolgani `░`. Norma yo'q bo'lsa chiziq yo'q, faqat raqamlar.

**Tarix:**
- `h:d:{epochDay}` — kun ko'rinishi, ovqat tugmalari `h:v:{mealId}`, `[⬅️ Oldingi kun]`, `[Keyingi kun ➡️]` (bugun bo'lsa ko'rsatilmaydi).
- `h:v` → `sendPhoto(file_id, tafsilot)` + `[🗑 O'chirish]` `h:x:{mealId}` → `softDelete` → `history.deleted`.
- Matnli ovqatda rasm bo'lmasa → `sendMessage`.

Buyruqlar: `/bugun`, `/hafta`, `/tarix` va menyu tugmalari.

- [ ] **Step 1: Failing tests:**

```java
@Test void day_countsOnlySaved()
@Test void lose_remainingAndOver() @Test void gain_missingAndReached() @Test void noTarget_noRemainingLine()
@Test void weekBar_halfOfTarget_fiveFilled()
@Test void history_navigation_nextHiddenOnToday() @Test void detail_sendsPhotoByFileId() @Test void delete_marksDeleted_excludedFromDay()
```

- [ ] **Step 2:** `./mvnw test -Dtest='ReportFormatterTest,DailySummaryServiceTest,HistoryFlowTest'` → FAIL.
- [ ] **Step 3:** Fayllarni yozing.
- [ ] **Step 4:** Test → `BUILD SUCCESS`.
- [ ] **Step 5:** `git commit -m "feat(report): today, week and history views"`

### Task 21: Vazn

**Files:**
- Create: `weight/{WeightLog,WeightLogRepository,WeightService,WeightProgress,WeightHandler,WeightStateHandler}.java`
- Create: `db/changelog/changes/008-weight-log.sql`
- Test: `weight/{WeightServiceTest,WeightFlowTest}.java`

**Interfaces:**
- Consumes: `ProfileService.setWeight`, `ProfileService.recalcTarget`, `NumberInput`.
- Produces:

```java
record WeightProgress(BigDecimal current, BigDecimal changeSinceFirst, BigDecimal changeSince7Days, OptionalInt newTarget) {} // o'zgarishlar nullable
WeightProgress WeightService.log(AppUser u, BigDecimal kg);   // 25–300; profil vazni + norma yangilanadi
```

`changeSince7Days` — `now − 7 kun` yoki undan oldingi eng oxirgi yozuvga nisbatan; bunday yozuv bo'lmasa `null`. `/vazn 72,5` darhol yozadi. `/vazn` yoki menyu ⚖️ → oxirgi vazn + holat `WEIGHT_INPUT`.

- [ ] **Step 1: Failing tests:**

```java
@Test void log_updatesProfile_andRecalcsTarget() @Test void changes_sinceFirst_andSince7Days()
@Test void inlineArgument_parsed() @Test void outOfRange_reprompts()
```

- [ ] **Step 2:** `./mvnw test -Dtest='WeightServiceTest,WeightFlowTest'` → FAIL.
- [ ] **Step 3:** Fayllarni yozing.
- [ ] **Step 4:** Test → `BUILD SUCCESS`.
- [ ] **Step 5:** `git commit -m "feat(weight): weight log and progress"`

### Task 22: Kechki xulosa

**Files:**
- Create: `report/EveningSummaryJob.java`
- Test: `report/EveningSummaryJobTest.java`

**Interfaces:**
- Consumes: `DailySummaryService`, `ReportFormatter`, `MealRepository` (bugungi `DRAFT`lar), `AppUserRepository`, `Clock`.
- Produces: `void EveningSummaryJob.run()` — `@Scheduled(cron = "0 */5 * * * *")`.

Qoidalar:
- Rol `USER` / `ADMIN`, `reminder_enabled`, foydalanuvchining mahalliy vaqti ≥ `reminder_time` va `last_reminder_date ≠ bugun` bo'lsa → xabar yuboriladi va `last_reminder_date = bugun`.
- Xabar: `ReportFormatter.day` + saqlanmagan bugungi qoralamalar, har biri `[✅ Yedim]` `m:y:{mealId}` bilan.
- Bugun hech narsa bo'lmasa → `summary.empty`.

- [ ] **Step 1: Failing tests:**

```java
@Test void sendsOncePerDay_atOrAfterReminder_inUserTz()   // Clock: 16:00Z = 21:00 Toshkent → yuboriladi; 16:05Z → yana yuborilmaydi
@Test void disabled_notSent() @Test void blockedUsers_skipped()
@Test void listsTodaysDrafts_withConfirmButtons() @Test void emptyDay_sendsEmptyText()
```

- [ ] **Step 2:** `./mvnw test -Dtest=EveningSummaryJobTest` → FAIL.
- [ ] **Step 3:** Job'ni yozing.
- [ ] **Step 4:** Test → `BUILD SUCCESS`.
- [ ] **Step 5:** `git commit -m "feat(report): evening summary with unsaved drafts"`

---

# Bosqich 5 — Admin

### Task 23: Admin menyu va model boshqaruvi

**Files:**
- Create: `admin/{AdminMenuHandler,ModelCatalogService,CatalogPage,ModelAdminCallbackHandler,ModelAdminStateHandler}.java`
- Test: `admin/ModelAdminFlowTest.java`

**Interfaces:**
- Consumes: `AiClient.availableProviders` / `listModels`, `AiSettingsService`, `PriceService.priceFor` / `saveManual`, `Keyboards.adminMenu`, `NumberInput`.
- Produces:

```java
record CatalogPage(AiProvider provider, List<String> ids, int page, int totalPages, int firstIndex) {}
CatalogPage ModelCatalogService.load(AppUser admin, AiProvider p);   // supportsImages != FALSE, id bo'yicha tartiblangan; Redis lifelog:admin:{tgId}:catalog, TTL 1 soat
CatalogPage ModelCatalogService.page(AppUser admin, int page);       // sahifada 8 ta
CatalogPage ModelCatalogService.search(AppUser admin, String query); // contains, katta-kichik harfga qaramay; natija joriy ro'yxatga aylanadi
Optional<String> ModelCatalogService.select(AppUser admin, int index);
```

**Reply menyu:**
- `⚙️ Admin` → admin menyu; `⬅️ Asosiy menyu` → asosiy menyu.
- `🤖 Provayder` → `a:pv`; `🧠 Model` → status kartasi.

**Callback'lar (prefiks `a`):**
- `a:pp:{PROVIDER}` — katalog, 0-sahifa;
- `a:mp:{page}` — sahifa;
- `a:ms:{index}` — `setCandidate` → status kartasi;
- `a:mq` — qidiruv (`ADMIN_MODEL_SEARCH`);
- `a:mt` — sinov rejimi yoqiladi (`admin.test_mode_on`);
- `a:mx` — sinov rejimi o'chiriladi;
- `a:ma` — faollashtirish: narx bo'lmasa → holat `ADMIN_PRICE_INPUT` `{provider, model}`, matn `"2.5 10"` (kirish va chiqish, $/1M) → `saveManual` → `activate`;
- `a:mc` — nomzodni bekor qilish.

**Status kartasi:** faol model, nomzod, sinov holati.
- Tugmalar: `[📋 Ro'yxatdan tanlash]`, nomzod bo'lsa `[🧪 Sinab ko'r]` va `[❌ Bekor]`, `candidateTestOk` bo'lsa `[✅ Faollashtir]`.
- `a:*` callback'lar va admin holatlari faqat `ADMIN` uchun, boshqalarga → toast `admin.forbidden`.

- [ ] **Step 1: Failing tests:**

```java
@Test void nonAdmin_callback_forbidden()
@Test void providerList_onlyProvidersWithKeys()
@Test void catalog_8PerPage_withPrevNext() @Test void search_filtersList()
@Test void select_setsCandidate_testNotOk()
@Test void activate_withoutSuccessfulTest_refused()
@Test void activate_withoutPrice_asksPrice_thenActivates()
@Test void cancel_clearsCandidate_andTestMode()
```

- [ ] **Step 2:** `./mvnw test -Dtest=ModelAdminFlowTest` → FAIL.
- [ ] **Step 3:** Fayllarni yozing.
- [ ] **Step 4:** Test → `BUILD SUCCESS`.
- [ ] **Step 5:** `git commit -m "feat(admin): admin menu and safe model switching"`

### Task 24: Statistika

**Files:**
- Create: `admin/{StatsService,UsageSummary,StatsFormatter,StatsHandler}.java`
- Test: `admin/{StatsServiceTest,StatsFormatterTest}.java`

**Interfaces:**
- Consumes: `AiUsageLogRepository`, `AppUser.timezone` (adminning zonasi).
- Produces:

```java
record UsageSummary(long requests, long inputTokens, long outputTokens, BigDecimal costUsd) {}   // cost null = narx noma'lum
UsageSummary StatsService.forUser(long userId, LocalDate from, LocalDate to, ZoneId zone);
UsageSummary StatsService.overall(LocalDate from, LocalDate to, ZoneId zone);
Map<String, UsageSummary> StatsService.perModel(LocalDate from, LocalDate to, ZoneId zone);   // kalit "provider/model"
String StatsFormatter.format(...);   // bugun / shu oy / jami; foydalanuvchilar oylik xarajat bo'yicha kamayish tartibida; model bo'yicha
```

Xarajat `null` bo'lsa `—` ko'rsatiladi. Oxirida `admin.stats_fee_note` (OpenRouter karta komissiyasi 5.5% bunga kirmaydi). Kirish: `📈 Statistika`.

- [ ] **Step 1: Failing tests:**

```java
@Test void forUser_todayMonthTotal_inAdminTz() @Test void perModel_aggregates()
@Test void nullCost_shownAsDash() @Test void feeNote_present()
```

- [ ] **Step 2:** `./mvnw test -Dtest='StatsServiceTest,StatsFormatterTest'` → FAIL.
- [ ] **Step 3:** Fayllarni yozing.
- [ ] **Step 4:** Test → `BUILD SUCCESS`.
- [ ] **Step 5:** `git commit -m "feat(admin): AI usage and cost statistics"`

### Task 25: Odamlar

**Files:**
- Create: `admin/{PeopleCallbackHandler,PeopleStateHandler,PersonCardRenderer}.java`
- Test: `admin/PeopleFlowTest.java`

**Interfaces:**
- Consumes: `UserService.list` / `changeRole` / `setDailyLimit`, `ProfileService`, `StatsService.forUser`.
- Produces: `CallbackHandler` prefiksi `u`; holat `ADMIN_USER_LIMIT` `{userId}`.

Callback'lar:
- `u:l:{page}` — 8 tadan, eng yangisi birinchi;
- `u:v:{userId}` — karta: ism, @username, id, rol, qo'shilgan sana, oxirgi faollik, maqsad va norma, AI so'rovlari (bugun / oy);
- `u:r:{userId}:{U|A|B}` — rol;
- `u:lim:{userId}` — shaxsiy limit: `0–1000`, yoki `-` (umumiy limitga qaytarish).

Xatolar: `env_admin` → `admin.env_admin_locked`; `last_admin` → `admin.last_admin`. `BLOCKED → USER` onboarding'ni boshlaydi (`UserApprovedEvent`).

- [ ] **Step 1: Failing tests:**

```java
@Test void list_8PerPage_newestFirst() @Test void card_showsRoleProfileUsage()
@Test void envAdminRole_locked() @Test void lastAdmin_refused()
@Test void blockedToUser_startsOnboarding() @Test void limit_setAndReset()
```

- [ ] **Step 2:** `./mvnw test -Dtest=PeopleFlowTest` → FAIL.
- [ ] **Step 3:** Fayllarni yozing.
- [ ] **Step 4:** Test → `BUILD SUCCESS`.
- [ ] **Step 5:** `git commit -m "feat(admin): people list, roles and personal AI limits"`

---

### Yakuniy tekshiruv (commit yo'q)

- [ ] `./mvnw test` → barcha testlar o'tadi (`BUILD SUCCESS`).
- [ ] Egasi `.env`ni to'ldiradi: test bot tokeni, `ADMIN_TELEGRAM_IDS`, kamida bitta AI kaliti (`S3_*` MinIO uchun allaqachon to'ldirilgan; `docker compose up -d` bilan Postgres va MinIO ishlab turadi). Tunnel ishga tushiriladi (`cloudflared tunnel --url http://localhost:8080`), uning manzili `APP_BASE_URL`ga yoziladi.
- [ ] `./mvnw spring-boot:run` → logda `setWebhook` muvaffaqiyatli.
- [ ] Qo'lda tekshiriladi:
  1. Admin sifatida `/start`.
  2. Admin → Model: model tanlash → `🧪 Sinab ko'r` → rasm yuborish → `✅ Faollashtir`.
  3. Ikkinchi akkaunt `/start` → ruxsat berish → onboarding.
  4. Rasm → gramm javobi → `✅ Yedim` → `📊 Bugun`.
  5. Statistika.
