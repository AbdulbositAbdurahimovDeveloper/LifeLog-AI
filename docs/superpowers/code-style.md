# LifeLogAI — kod uslubi

Manba: egasining `debtly` loyihasi. Undan **hech qanday kod ko'chirilmaydi** — faqat paket tuzilmasi va kod yozish uslubi olinadi.

Bu hujjat plandagi har bir vazifa uchun majburiy. Plan bilan farq qilsa:
- xatti-harakat, interfeys va metod nomlari, testlar — **plandan**;
- fayl joylashuvi va yozish uslubi — **shu hujjatdan**.

## 1. Ishni boshlash

- Har bir implementer va reviewer subagent ishni `ponytail` skill'ini chaqirishdan boshlaydi (`/ponytail`, standart `full` darajasi).
- Ponytail — vazifani eng kam kod bilan to'liq bajarish. U ortiqcha narsani olib tashlaydi: keraksiz abstraksiya, ishlatilmaydigan metod, "keyin kerak bo'lar" kod.
- Ponytail plandagi testlarni, qoidalarni yoki shu hujjatdagi tuzilmani qisqartirishga ruxsat bermaydi.

## 2. Paket tuzilmasi

Base package `org.platform.life_log`. Qatlamli tuzilma (feature paketlari yo'q):

```
config/                              AppConfig
config/properties/                   AppProp — barcha `lifelog.*` sozlamalar bitta klassda; R2Prop — `r2.*` (record)
config/security/                     SecurityConfig
config/storage/                      R2Config
controller/                          TelegramWebhookController
controller/api/                      web REST controller'lar (/api/v1)
filter/                              JwtFilter
handler/                             GlobalExceptionHandler (faqat controller/api)
mapper/                              MapStruct entity -> DTO
component/                           ishga tushganda bir marta ishlaydiganlar (WebhookRegistrar)
entity/                              JPA entity'lar
entity/base/                         umumiy ota klass (AbsLongEntity)
enums/                               barcha enum'lar
event/                               Spring event record'lari
exception/                           barcha exception'lar
listener/                            @EventListener / @TransactionalEventListener
payload/telegram/                    BotContext, RenderedCard (Telegram DTO'lari — telegrambots kutubxonasidan)
payload/ai/                          AI kontrakt record'lari
payload/ai/food/                     ovqat tahlili record'lari
payload/records/                     qolgan ichki record'lar (natija, sahifa, xulosa)
payload/api/                         web DTO'lar (modulga bitta XDTO, ichida static klasslar)
payload/response/                    ResponseDTO, PageDTO
payload/errors/                      ErrorDTO, FieldErrorDTO
repository/                          barcha repository'lar
service/contract/                    biznes servis interfeyslari (XService)
service/                             ularning implementatsiyasi (XServiceImpl)
service/ai/                          AiClient
service/ai/contract/                 AiAdapter
service/ai/adapter/                  provayder adapterlari
service/ai/food/                     FoodAnalyzer, PromptFactory, AnalysisParser
service/ai/pricing/                  OpenRouterIdMapper, CostCalculator
service/storage/contract/            AttachmentStorage
service/storage/                     uning implementatsiyalari
service/meal/                        NutritionCalculator, MealTypeResolver
service/profile/                     NormCalculator
service/scheduling/                  barcha @Scheduled job'lar
service/telegram/api/                TelegramApi, TelegramApiImpl (ichida telegrambots TelegramClient)
service/telegram/dispatcher/         UpdateDispatcher, UpdateSink, UpdateRouter
service/telegram/handler/contract/   MessageHandler, CallbackHandler, StateHandler, AccessGate
service/telegram/handler/command/    buyruq va menyu tugmasi handler'lari
service/telegram/handler/message/    oddiy xabar handler'lari (rasm, matn), AccessGateImpl
service/telegram/handler/callback/   inline tugma handler'lari
service/telegram/handler/state/      kutilayotgan javob (holat) handler'lari
service/telegram/keyboard/           Keyboards
service/telegram/mapper/             xabar va karta matnini yig'uvchilar (Renderer, Formatter, TodayLine)
service/telegram/sender/             AdminNotifier
service/telegram/session/            MediaGroupBuffer
service/telegram/util/               CallbackData
utils/                               Msg, NumberInput
```

Umumiy qoidalar:
- Nomi `...Service` bilan tugaydigan har bir klass ikki fayl bo'ladi:
  - interfeys `service/contract/XService.java` — plandagi "Produces" metodlari shu yerda;
  - `service/XServiceImpl.java` (`implements XService`).
  
  Boshqa klasslar uni faqat interfeys orqali oladi. Testda `new XServiceImpl(...)` yoki Spring bean.
- Plandagi `XProperties` alohida fayl emas. U `AppProp` ichidagi `public static class X` bo'ladi va `appProp.getX()` orqali olinadi. Prefiks `lifelog`. YAML kalitlari va test property'lari plandagidek qoladi (masalan `lifelog.telegram.admin-ids`).
- Testlar asosiy klass bilan bir xil paketda (`src/test/java/org/platform/life_log/...`). `support/` test ildizida qoladi. Bir nechta klassni birga tekshiradigan flow testlar (`*FlowTest`, `AccessFlowTest`) `service/telegram/`da.

### Plandagi yo'llar → haqiqiy joy

Plandagi `Files:` bloklari feature ko'rinishida yozilgan. Klass nomlari o'zgarmaydi, joyi shu ro'yxat bo'yicha:

- **Task 1:**
  - `config/TelegramProperties` → `config/properties/AppProp` (ichida `Telegram`);
  - `config/AppConfig` → shu joyda;
  - `db.changelog-master.yaml` → `db/changelog/db.changelog-master.yml`.
- **Task 2:** yo'llar planning o'zida to'g'ri yozilgan. Telegram DTO va tugma klasslari `telegrambots` kutubxonasidan olinadi, o'zimiz yaratmaymiz.
- **Task 3:**
  - `TelegramWebhookController` → `controller/`;
  - `ProcessedUpdateRepository` → `repository/`;
  - `UpdateDispatcher`, `UpdateSink` → `service/telegram/dispatcher/`;
  - `WebhookRegistrar` → `component/`;
  - `UpdateCleanupJob` → `service/scheduling/`;
  - `SecurityConfig` → `config/security/`;
  - `001-telegram-update.sql` → `20261206_01.create_telegram_update_table.yml`.
- **Task 4:**
  - `AppUser` → `entity/`;
  - `Role`, `UserState` → `enums/`;
  - `AppUserRepository` → `repository/`;
  - `UserService`, `UserStateService` → contract + Impl;
  - `UpsertResult` → `payload/records/`;
  - `UserApprovedEvent` → `event/`;
  - `IllegalRoleChangeException` → `exception/`;
  - `002-app-user.sql` → `20261206_02.create_app_user_table.yml`.
- **Task 5:**
  - `BotContext` → `payload/telegram/`;
  - `MessageHandler`, `CallbackHandler`, `StateHandler`, `AccessGate` → `service/telegram/handler/contract/`;
  - `UpdateRouter` → `service/telegram/dispatcher/`;
  - `CallbackData` → `service/telegram/util/`;
  - `Msg`, `NumberInput` → `utils/`;
  - `Keyboards` → `service/telegram/keyboard/`.
- **Task 6:**
  - `AccessGateImpl` → `service/telegram/handler/message/`;
  - `StartHandler`, `HelpHandler` → `service/telegram/handler/command/`;
  - `AccessCallbackHandler` → `service/telegram/handler/callback/`;
  - `AdminNotifier` → `service/telegram/sender/`.
- **Task 7:**
  - `AiProvider` → `enums/`;
  - `ImageInput`, `AiTurn`, `AiCall`, `AiCompletion`, `ModelInfo` → `payload/ai/`;
  - `AiHttpException` → `exception/`;
  - `AiAdapter` → `service/ai/contract/`;
  - `AiClient` → `service/ai/`;
  - `OpenAiCompatibleAdapter` → `service/ai/adapter/`;
  - `config/AiProperties` → `AppProp.Ai`.
- **Task 8, 9:** adapterlar → `service/ai/adapter/`.
- **Task 10:**
  - `AiSettings`, `AiSettingsChange` → `entity/`;
  - ularning repository'lari → `repository/`;
  - `AiSettingsService` → contract + Impl;
  - `ModelSelection`, `AiSettingsView` → `payload/records/`;
  - `003-ai-settings.sql` → `20261206_03.create_ai_settings_tables.yml`.
- **Task 11:**
  - `ModelPrice`, `AiUsageLog` → `entity/`;
  - `ModelPriceRepository`, `AiUsageLogRepository` → `repository/`;
  - `Price`, `UsageRecord` → `payload/records/`;
  - `PriceService`, `AiUsageService` → contract + Impl;
  - `OpenRouterIdMapper`, `CostCalculator` → `service/ai/pricing/`;
  - `PriceSyncJob` → `service/scheduling/`;
  - `AiPurpose` → `enums/`;
  - `004-ai-pricing-usage.sql` → `20261206_04.create_ai_price_and_usage_tables.yml`.
- **Task 12:**
  - `Per100g`, `FoodItemEstimate`, `AiQuestion`, `AnalysisResult`, `AnalysisRequest`, `AnalysisContext`, `AnalysisOutcome` → `payload/ai/food/`;
  - `GramsSource`, `InputKind`, `QuestionType` → `enums/`;
  - `AnalysisParser`, `PromptFactory`, `FoodAnalyzer` → `service/ai/food/`;
  - `AnalysisParseException`, `AiNotConfiguredException`, `DailyLimitExceededException`, `AiUnavailableException` → `exception/`;
  - `DailyLimitService` → contract + Impl;
  - `prompts/*` resurslari o'zgarmaydi.
- **Task 13:**
  - `Meal`, `MealItem`, `FoodReference` → `entity/`;
  - `MealStatus`, `MealType`, `MealInputType`, `FoodSource` → `enums/`;
  - `MealRepository`, `FoodReferenceRepository` → `repository/`;
  - `NutritionCalculator`, `MealTypeResolver` → `service/meal/`;
  - `MealTotals` → `payload/records/`;
  - `005-meal.sql` → `20261206_05.create_meal_tables.yml`.
- **Task 14:**
  - `MealService`, `FoodReferenceService` → contract + Impl;
  - `MealNotFoundException`, `MealNotActiveException` → `exception/`;
  - `DraftExpiryJob` → `service/scheduling/`;
  - `config/MealProperties` → `AppProp.Meal`.
- **Task 15:**
  - `Attachment` → `entity/`;
  - `AttachmentKind` → `enums/`;
  - `AttachmentRepository` → `repository/`;
  - `AttachmentStorage` → `service/storage/contract/`;
  - `R2AttachmentStorage` → `service/storage/` (avval `S3AttachmentStorage` va `UnconfiguredAttachmentStorage`);
  - `AttachmentService` → contract + Impl;
  - `StoredPhoto` → `payload/records/`;
  - `config/S3Properties` → `config/properties/R2Prop` (`r2.*`);
  - `config/S3Config` → `config/storage/R2Config`;
  - `StorageException` → `exception/`;
  - `006-attachment.sql` → `20261206_06.create_attachment_tables.yml`.
- **Task 16:**
  - `MealIntakeHandler` → `service/telegram/handler/message/`;
  - `MealIntakeService` → contract + Impl;
  - `MediaGroupBuffer` → `service/telegram/session/`;
  - `MealCardRenderer`, `TodayLine` → `service/telegram/mapper/`;
  - `RenderedCard` → `payload/telegram/`.
- **Task 17, 18:**
  - `*CallbackHandler` → `service/telegram/handler/callback/`;
  - `*StateHandler` → `service/telegram/handler/state/`.
- **Task 19:**
  - `UserProfile` → `entity/`;
  - `Sex`, `ActivityLevel`, `Goal` → `enums/`;
  - `UserProfileRepository` → `repository/`;
  - `NormCalculator` → `service/profile/`;
  - `ProfileService` → contract + Impl;
  - `ManualTargetResult` → `payload/records/`;
  - `config/NormProperties` → `AppProp.Norm`;
  - `OnboardingListener` → `listener/`;
  - `ProfileCallbackHandler` → `handler/callback/`;
  - `ProfileStateHandler` → `handler/state/`;
  - `ProfileHandler` → `handler/command/`;
  - `007-user-profile.sql` → `20261206_07.create_user_profile_table.yml`.
- **Task 20:**
  - `DailySummaryService` → contract + Impl;
  - `DaySummary`, `MealRow` → `payload/records/`;
  - `ReportFormatter` → `service/telegram/mapper/`;
  - `TodayHandler`, `WeekHandler`, `HistoryHandler` → `handler/command/`.
- **Task 21:**
  - `WeightLog` → `entity/`;
  - `WeightLogRepository` → `repository/`;
  - `WeightService` → contract + Impl;
  - `WeightProgress` → `payload/records/`;
  - `WeightHandler` → `handler/command/`;
  - `WeightStateHandler` → `handler/state/`;
  - `008-weight-log.sql` → `20261206_08.create_weight_log_table.yml`.
- **Task 22:** `EveningSummaryJob` → `service/scheduling/`.
- **Task 23:**
  - `AdminMenuHandler` → `handler/command/`;
  - `ModelCatalogService` → contract + Impl;
  - `CatalogPage` → `payload/records/`;
  - `ModelAdminCallbackHandler` → `handler/callback/`;
  - `ModelAdminStateHandler` → `handler/state/`.
- **Task 24:**
  - `StatsService` → contract + Impl;
  - `UsageSummary` → `payload/records/`;
  - `StatsFormatter` → `service/telegram/mapper/`;
  - `StatsHandler` → `handler/command/`.
- **Task 25:**
  - `PeopleCallbackHandler` → `handler/callback/`;
  - `PeopleStateHandler` → `handler/state/`;
  - `PersonCardRenderer` → `service/telegram/mapper/`.

(`handler/...` = `service/telegram/handler/...`.)

## 3. Klass yozish uslubi

- **Sarlavha.** Har bir klass, interfeys, record va enum boshida yaratilgan vaqt (`M/d/yy HH:mm`):
  ```java
  /**
   * Created by: Abdulbosit
   * DateTime: 12/6/26 14:30
   */
  ```
- **Spring bean'lar:**
  - `@Service` / `@Component` / `@Configuration`;
  - `@RequiredArgsConstructor` + `private final` maydonlar; maydonga `@Autowired` yozilmaydi;
  - log kerak bo'lsa `@Slf4j`.
- **Entity'lar:**
  - `@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Entity @Table(name = "...", indexes = {...}) @FieldNameConstants`;
  - `@Data` ishlatilmaydi; `@ToString` faqat lazy bog'lanishi yo'q entity'da;
  - bog'lanishlar `fetch = FetchType.LAZY`, `@JoinColumn(name = "..._id")`;
  - enum ustunlar `@Enumerated(EnumType.STRING)`.
- **Ota klass.** `entity/base/AbsLongEntity` (`@MappedSuperclass`): `id` (IDENTITY), `createdAt` (`@CreationTimestamp`), `updatedAt` (`@UpdateTimestamp`).
  - Shu uch ustuni bor jadvallar undan meros oladi.
  - O'z kalitli jadvallar (`telegram_update` kabi) meros olmaydi.
  - Vaqt turi `Instant` va `timestamptz`.
- **Ma'lumot tashuvchilar** (DTO, natija, event) — Java `record`.
- **`AppProp`:**
  - `@Getter @Setter @Configuration @ConfigurationProperties(prefix = "lifelog")`;
  - ichki klasslar `@Getter @Setter public static class`;
  - standart qiymatlar maydonda yoziladi.
- **Repository:**
  - `interface XRepository extends MyJpaRepository<X, Long>`;
  - murakkab so'rov `@Query` + Java text block (`"""`), har bir shart alohida qatorda;
  - parametrlar `@Param` (`org.springframework.data.repository.query.Param`);
  - "topilmasa xato" uchun `findByIdOrElseThrow(id)` (404 `ENTITY_NOT_FOUND`) yoki `findByIdOrElseThrow(id, "KOD")`; `findById(...).orElseThrow(...)` yozilmaydi.
- **Servis implementatsiyasi:**
  - yozuvchi metodlar `@Transactional`;
  - yordamchi metodlar `private` va klass oxirida.
- **Formatlash:**
  - 4 bo'shliq;
  - argumentlar 3 tadan ko'p yoki qator 120 belgidan uzun bo'lsa, har argument alohida qatorda;
  - stream zanjiri har `.` alohida qatorda.
- **Konstantalar.** Callback prefiksi, Redis kaliti va shu kabilar `private static final` bo'ladi, kodda takror yozilmaydi.
- **Log:**
  - matn inglizcha, `key={}` ko'rinishida: `log.info("Meal confirmed. mealId={}, userId={}", mealId, userId)`;
  - maxfiy qiymat, rasm baytlari va AI so'rov/javobi to'liq logga yozilmaydi.
- **Izoh** kam bo'ladi. Kerak bo'lsa o'zbekcha va "nima uchun"ni tushuntiradi.
- **Enum'lar.** Har qiymat alohida qatorda. Ma'nosi aniq bo'lmasa, yonida qisqa o'zbekcha izoh.

## 4. Telegram qatlami

- `MessageHandler` metodlari:
  - `boolean supports(BotContext ctx)`;
  - `void handle(BotContext ctx)`;
  - `default int order() { return 100; }`.
  
  Router mos kelganlar ichidan eng kichik `order()`ni tanlaydi. Ovqat kiritish handleri `Integer.MAX_VALUE` qaytaradi.
- `CallbackHandler` plandagidek `prefix()` bo'yicha ishlaydi. Prefiks klassda `private static final String PREFIX`.
- Handler faqat oqimni boshqaradi:
  - xabar va karta matni `service/telegram/mapper/`da yig'iladi;
  - klaviaturalar `Keyboards`da.
- Telegram'ga har qanday chaqiruv faqat `TelegramApi` orqali.
- Telegram turlari (`Update`, `Message`, `User`, `PhotoSize`...) va tugmalar `telegrambots` kutubxonasidan olinadi. Tugmalar uning builder'lari bilan quriladi: `InlineKeyboardMarkup.builder().keyboardRow(new InlineKeyboardRow(...))`, `InlineKeyboardButton.builder().text(...).callbackData(...)`, menyu uchun `ReplyKeyboardMarkup` + `KeyboardRow`.

## 5. Scheduler

- Cron sozlamadan olinadi, plandagi qiymat standart bo'ladi: `@Scheduled(cron = "${lifelog.jobs.x.cron:0 30 4 * * *}", zone = "${lifelog.jobs.x.zone:Asia/Tashkent}")`.
- Job metodi:
  - boshlanish vaqtini oladi;
  - ishni `try/catch` ichida bajaradi;
  - natija va davomiylikni logga yozadi;
  - istisnoni tashqariga chiqarmaydi.

## 6. Liquibase

- Har bir o'zgarish alohida YAML fayl: `db/changelog/changes/YYYYMMDD_NN.<fe'l>_<nima>.yml`. Nomlar §2 ro'yxatida.
- `db/changelog/db.changelog-master.yml` har bir faylni `- include: file: 'db/changelog/changes/...'` bilan aniq ro'yxatda qo'shadi, `includeAll` yo'q. Yangi changelog yaratgan vazifa master'ni ham o'zgartiradi.
- `changeSet`:
  - `id`: `YYYYMMDD-NN-<fe'l>-<nima>`;
  - `author: Abdulbosit`;
  - `rollback` majburiy.
- Postgres'ga xos qismlar (partial index, `jsonb`, maxsus cheklov) `- sql:` ichida, `dbms: postgresql` bilan.
- Nomlar: `pk_<jadval>`, `fk_<jadval>_<bog'langan>`, `idx_<jadval>_<ustunlar>`, `uk_<jadval>_<ustunlar>`.

## 7. Matnlar

- Foydalanuvchiga ko'rinadigan matn faqat `messages_uz.properties`da bo'ladi.
- Kalitlar nuqta bilan guruhlanadi (`meal.card.title`, `access.wait`).
- Kodda matn `Msg.t(key, args)` orqali olinadi.

## 8. Testlar

- JUnit 5 + AssertJ (`assertThat`). Test va metod nomlari plandagidek.
- Unit test Spring'siz yoziladi (`new ...Impl(...)`, kerak bo'lsa Mockito).
- Integratsiya testi `AbstractIntegrationTest`dan meros oladi.

## 9. Debtly'dan olinmaydiganlar

- Debtly'dagi eski `telegrambots-spring-boot-starter` 6.9.7.1 (Jackson 2) va bot klassi orqali `execute` — bizda `telegrambots` 10.4.0 (`telegrambots-meta` + `telegrambots-client`), `TelegramClient` faqat `TelegramApiImpl` ichida.
- MapStruct, `ResponseDTO`, `GlobalExceptionHandler`, OpenAPI — REST API yo'q, kerak emas.
- `BaseAuditEntity`dagi reflection bilan `oldState` yig'ish.
- `io.lettuce...Param` importi (debtly'dagi xato) — o'rniga Spring Data `@Param`.
- `new Locale(...)` — o'rniga `Locale.of(...)`.
- `throw new RuntimeException(e)` — o'rniga plandagi aniq exception'lar.
- `temp`, `stroge` paket nomlari — o'rniga `contract`, `storage`.
- `LocalDateTime` + `TIMESTAMP` — bizda `Instant` + `timestamptz`, chunki foydalanuvchilarning vaqt zonasi har xil.
