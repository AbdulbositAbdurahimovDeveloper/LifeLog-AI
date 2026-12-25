# Web uchun REST API va auth — amalga oshirish rejasi

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Botdagi hamma funksiyani `/api/v1` REST API sifatida ochish: Telegram Login Widget + email/parol auth, JWT + aylanuvchi refresh token, admin API, frontend uchun API hujjati.

**Architecture:** Bot ham, web ham bitta umumiy servis qatlamini ishlatadi. Telegramga bog'langan uchta ovqat servisidagi Telegramga aloqasiz mantiq `MealAiService` ga ko'chiriladi (Telegram xatti-harakati o'zgarmaydi), web controller'lar shu yadro va mavjud servislarni chaqiradi. `/api/**` uchun alohida stateless `SecurityFilterChain`.

**Tech Stack:** Spring Boot 4.2, Java 17, Spring Security (+ jjwt 0.13.0 HS256, MapStruct 1.5.5, springdoc 3.1.1 — debtly bilan bir xil), Postgres + Liquibase (YAML), Redis, Jackson 3 (`tools.jackson.*`), Maven (`./mvnw`).

**Spec:** `docs/superpowers/specs/2026-12-17-web-api-auth-design.md`

**Branch:** `feat/web-api` — `feat/public-access-plans` dan chiqariladi (tariflar va token limiti o'sha yerda; hali `main` ga merge qilinmagan).

## Global Constraints

- **Kod yozish qoidasi [egasi]:** har implementer ishni `ponytail` skill'i bilan boshlaydi; **bir xil kod ikki joyda bo'lmaydi** (mavjudini chaqiring, ko'chiring); tuzilishi aniq, maqsadli, o'qishga qulay. `docs/superpowers/code-style.md` bo'yicha: qatlamli paketlar, `service/contract/` + `Impl`, har fayl sarlavhasida `Created by: Abdulbosit`.
- **Telegram xatti-harakati o'zgarmaydi** [egasi]: bot javoblari, tugmalar, holatlar avvalgidek. Ichki chaqiruv yo'li o'zgarishi mumkin, tashqi xulq — yo'q.
- **Yangi test repoga qo'shilmaydi** (egasi qoidasi). Tekshiruv: `./mvnw -q test`, vaqtincha (commit qilinmaydigan) xarakteristika testi (Task 1), `curl` ssenariylari. Imzosi o'zgargani sabab sinadigan **mavjud** testlar moslanadi.
- **Debtly uslubi [egasi]** (`/home/abdulbosit/IdeaProjects/startups/crm/app.debtly`, undan kod nusxalanmaydi, faqat tuzilma va yozish usuli):
  - Xato: servis/repository `ErrorMessageException(code, HttpStatus, args...)` tashlaydi; controller'da `try/catch` yo'q; bitta `handler/GlobalExceptionHandler` (`@RestControllerAdvice`) hammasini `ResponseDTO.error(ErrorDTO)` ga o'raydi. Xabar matni `messages_uz.properties` da (`api.error.<CODE>`), `Msg` orqali.
  - Repository: yangi repository'lar `MyJpaRepository<T, ID>` dan extend qiladi; "topilmasa 404" — `findByIdOrElseThrow(id)`, `findById(...).orElseThrow(...)` va repository ichida `default` metod yozilmaydi.
  - Controller: `controller/api/`, faqat HTTP qatlami; har metod `ResponseEntity<ResponseDTO<?>>`, `ResponseEntity.ok(ResponseDTO.success(...))`; `@Valid @RequestBody`; har endpoint'da `@Operation(summary, description)`, har `@RequestParam` da `@Parameter(description, example)`; admin endpoint tavsifida "Admin only.". Controller faqat `service/contract` interfeyslariga bog'lanadi, repository'ga emas.
  - DTO: har modulga bitta `payload/api/<Nom>DTO` klass, request/response uning ichida `public static class` (Lombok `@Getter @Setter @NoArgsConstructor`); builder faqat DTO'da. Entity'da builder yo'q.
  - Mapper: entity → DTO faqat MapStruct (`mapper/<Nom>Mapper`, `@Mapper(componentModel = "spring")`, `toDTO`/`toEntity`); mapper ichida `default` metod yo'q, `@Mapping(expression/constant/@Context)` ishlatiladi.
  - Paging: controller `Pageable` olmaydi — `@RequestParam(defaultValue = "0") @Min(0) int page`, `@RequestParam(defaultValue = "10") @Min(5) @Max(100) int size`; `Pageable` servis ichida; servis `PageDTO<T>` qaytaradi.
- JWT (jjwt, debtly kabi): access HS256, **15 daqiqa**, `sub = userId`, claim `type=access`, rol/tarif tokenda yo'q (har so'rovda bazadan). Refresh — **30 kun**, JWT emas, opaque; bazada SHA-256 hash, har ishlatilganda aylanadi, qayta ishlatilsa butun `family_id` bekor (debtly'dan ongli farq: aylantirish va qayta-ishlatishni aniqlash shu tarzda mumkin).
- Parol: BCrypt kuch **12**, uzunlik **8–72**. Email kichik harfga keltiriladi, noyob.
- Telegram widget: `hash` doimiy vaqtda solishtiriladi, `auth_date` ≤ **10 daqiqa**, bir `hash` ikki marta ishlatilmaydi (Redis `lifelog:tg-login:{hash}`, TTL 10 daq).
- `BLOCKED` → **403** `ACCOUNT_BLOCKED` (401 emas). `/api/v1/admin/**` faqat `ROLE_ADMIN`.
- Cheklovlar (Redis, `lifelog.web.rate-limit.*`): login — email+IP 5/15 daq va IP 30/15 daq; register — IP 5/soat; AI endpointlar — odam 10/daq; boshqa API — odam 120/min. Oshsa 429 + `Retry-After`.
- CORS faqat `lifelog.web.cors-allowed-origins` ro'yxatiga; `*` yo'q; cookie ishlatilmaydi.
- Rasm yuklash: JPEG/PNG, har biri ≤ 10 MB, soni ≤ tarifdagi `maxPhotosPerMessage` (oshsa 400, jimgina kesilmaydi); dekodlanmasa 400.
- Xato formati: debtly konverti `{success:false, error:{status, code, message, path, fieldErrors[]}}` (`ErrorDTO` ga `code` qo'shiladi — frontend uchun mashinaga o'qiladigan kod, spec §7.5). Stack trace, ichki sinf nomi, parol/token/kalit javobda va logda yo'q.
- `lifelog.web.jwt-secret` — kamida 32 bayt, muhit o'zgaruvchisi; bo'sh bo'lsa ilova ishga tushmaydi.
- Mavjud webhook zanjiri (`/telegram/webhook`) va `denyAll` o'zgarmaydi.

## Review Focus

1. Refaktordan keyin Telegram ovqat oqimlari (matn/rasm, savolga javob, gramm, nom, qo'shish, tasdiq) **bir xil** matn/tugma/holat beradi (Task 1 xarakteristika testi).
2. Web-faqat akkaunt (`telegramId == null`): eslatma/kechki xulosa job'lari, admin odamlar ro'yxati/kartasi, `isEnvAdmin`, model katalogi qulamaydi.
3. Ishlatilgan refresh token qayta kelsa oila bekor; taqiqlangan odamning hali amal qiluvchi access tokeni 403 beradi.
4. Begona ovqat id'si 404 (mavjudligi oshkor bo'lmaydi); limit tugasa 429 + `AI_LIMIT_USER`/`AI_LIMIT_POOL`; ruxsatdan ko'p rasm 400.
5. Telegram widget: noto'g'ri hash, eski `auth_date`, qayta ishlatilgan hash — 401; bog'lashda band Telegram ID — 409; `A@x.com` va `a@x.com` bir email.

## Tegiladigan fayllar (umumiy xarita)

Yo'llar `src/main/java/org/platform/life_log/` ga nisbatan; resurslar `src/main/resources/`.

- **Yangi (umumiy asos):** `exception/ErrorMessageException`, `exception/{NotFoodException,InvalidAnswerException,RateLimitedException}`, `handler/GlobalExceptionHandler`, `payload/response/{ResponseDTO,PageDTO}`, `payload/errors/{ErrorDTO,FieldErrorDTO}`, `repository/{MyJpaRepository,MyJpaRepositoryImpl}`, `utils/ProfileLimits`.
- **Yangi (ovqat yadrosi):** `service/contract/MealAiService`, `service/MealAiServiceImpl`.
- **Yangi (web):** `entity/RefreshToken`, `repository/RefreshTokenRepository`, `db/changelog/changes/20261217_01.web_auth.yml`; `config/security/ApiSecurityConfig`, `filter/JwtFilter`, `service/{contract/JwtService,JwtServiceImpl}`, `service/auth/{TelegramLoginVerifier,RateLimiter}`, `service/contract/{AuthService,RefreshTokenService,MealApiService,ProfileApiService,AdminApiService}` + `Impl`; `controller/api/*`; `payload/api/{AuthDTO,UserDTO,MealDTO,ProfileDTO,AdminDTO}`; `mapper/{AuthMapper,UserMapper,MealMapper,AdminMapper}`; `docs/api-documentation/controller/*.md`.
- **O'zgaradi (xulq o'zgarmasdan):** `MealIntakeServiceImpl`, `MealAnswerServiceImpl`, `MealEditServiceImpl`, `MealCardRenderer`, `ProfileStateHandler`, `utils/NumberInput`, `AttachmentService(Impl)`, `AttachmentStorage` + `R2AttachmentStorage`, `AppUser`, `UserServiceImpl`, `AppUserRepository`, `EveningSummaryJob`, `ModelCatalogServiceImpl`, `PersonCardRenderer`/`PeopleImageRenderer`, `LifeLogAiApplication` (`repositoryBaseClass`), `AppProp`, `application.yaml`, `pom.xml`, `messages_uz.properties`, `docs/superpowers/code-style.md` (yangi paketlar: `handler/`, `filter/`, `mapper/`, `payload/response|errors|api/`).

---

### Task 1: Xavfsizlik to'ri — vaqtincha xarakteristika testi (commit qilinmaydi)

Refaktor (Task 2–5) Telegram ovqat servislariga tegadi, ularni qoplaydigan test yo'q. Hozirgi xulqni qayd etamiz.

**Files:**
- Create (vaqtincha, **commit yo'q**): `src/test/java/org/platform/life_log/service/TmpTelegramMealGoldenTest.java`
- Create: `<scratchpad>/golden-before.txt`

**Interfaces:**
- Consumes: `AbstractIntegrationTest`, `FakeTelegramApi` (`sent`, `edited`, `answered`), `UpdateSink` (namuna: `AccessFlowTest`), AI chaqiruvi uchun `AiClient` ni `@MockitoBean` bilan almashtirish yoki `MockServerSupport` (qaysi biri mavjud sozlamaga mos — [Builder]).
- Produces: `golden-before.txt` — har ssenariydagi `sent/edited/answered` matnlari va tugma `callbackData`lari, DB holati (`meal.status`, item soni, `question_index`, `clarification_round`).

- [ ] **Step 1:** Admin tomonidan tasdiqlangan, profili to'ldirilgan odam bilan AI javoblari belgilangan (kanonik JSON) quyidagi ssenariylarni `router.handle(...)` orqali yuradigan test yozing: (a) matnli ovqat → karta; (b) bir xabarda ikki ovqat vaqti ("nonushtaga … , kechki ovqatga …") → ikki karta; (c) rasmli ovqat (1 rasm); (d) ovqat emas matn → `meal.not_food`; (e) savol: tugma bilan javob (variant), gramm savoliga yozma javob, noto'g'ri raqam (holat saqlanadi), aniqlashtirish savoli → AI qayta tahlil, maksimal raunddan keyin AI chaqirilmasdan keyingi savol, eskirgan savol indeksi → `meal.stale`; (f) tahrir: gramm, nom (AI), taom qo'shish (AI), nom bo'sh/uzun, taom o'chirish, ovqat turi; (g) tasdiq, bekor qilish; (h) limit tugagan → `ai.limit_reached`.
- [ ] **Step 2:** Test natijasini (`sent`, `edited`, `answered`, tugma `callbackData`, DB holati) deterministik matn qilib `golden-before.txt` ga yozing.
- [ ] **Step 3: Tekshirish.** Run: `./mvnw -q test -Dtest=TmpTelegramMealGoldenTest` → o'tadi va `golden-before.txt` bor. Ikki marta ishga tushirganda fayl bir xil (deterministik).
- [ ] Commit **yo'q**. Test fayl `git status` da ko'rinadi; Task 5 oxirida o'chiriladi.

---

### Task 2: Bir xil kodni birlashtirish — gramm tekshiruvi va profil chegaralari

**Files:**
- Modify: `utils/NumberInput.java`, `service/MealAnswerServiceImpl.java`, `service/MealEditServiceImpl.java`, `service/telegram/handler/state/ProfileStateHandler.java`
- Create: `utils/ProfileLimits.java`

**Interfaces:**
- Produces:
  ```java
  // NumberInput ichida:
  public static final int MIN_GRAMS = 1, MAX_GRAMS = 5000;
  public static Optional<BigDecimal> grams(String raw); // parse + [MIN_GRAMS, MAX_GRAMS] oralig'i, aks holda empty
  // ProfileLimits:
  public static final int MIN_AGE = 5, MAX_AGE = 100, MIN_HEIGHT = 100, MAX_HEIGHT = 250,
          MIN_WEIGHT = 25, MAX_WEIGHT = 300, MIN_TARGET = 800, MAX_TARGET = 6000, MAX_ZONE_LENGTH = 64;
  public static String zone(String raw) throws DateTimeException; // trim + uzunlik + ZoneId.of(...).getId()
  ```

- [ ] **Step 1:** `NumberInput.grams` va `ProfileLimits` yuqoridagi signaturalar bilan (qiymatlar hozirgi konstantalardan nusxa — o'zgarmaydi).
- [ ] **Step 2:** `MealAnswerServiceImpl` va `MealEditServiceImpl` dagi `MIN_GRAMS/MAX_GRAMS` va ikki nusxadagi gramm parse/oraliq kodi `NumberInput.grams` ga almashtiriladi (xulq bir xil: `value.isEmpty() || oraliqdan tashqari → input.invalid_number`).
- [ ] **Step 3:** `ProfileStateHandler` o'zining `MIN_*/MAX_*` konstantalari va vaqt zonasi tekshiruvi o'rniga `ProfileLimits` dan foydalanadi.
- [ ] **Step 4: Tekshirish.** Run: `./mvnw -q test` → yashil. Run: `./mvnw -q test -Dtest=TmpTelegramMealGoldenTest`, natijani `golden-after.txt` ga yozing; `diff golden-before.txt golden-after.txt` → bo'sh.
- [ ] **Step 5: Commit** — `refactor: single grams parser and profile limits shared by Telegram handlers`.

---

### Task 3: `MealAiService` — ovqat qoralamalari (intake) yadrosi

**Files:**
- Create: `service/contract/MealAiService.java`, `service/MealAiServiceImpl.java`
- Modify: `service/MealIntakeServiceImpl.java`

**Interfaces:**
- Consumes: `FoodAnalyzer`, `MealService.createDraft`, `AttachmentService.linkToMeal`, `AiUsageService.linkToMeal`, `ImageShrinker`, `AppProp`, `Clock`, `MealTypeResolver`.
- Produces:
  ```java
  public interface MealAiService {
      /** photos bo'sh bo'lsa matnli kirish. Ovqat emas bo'lsa bo'sh ro'yxat. Bir nechta ovqat vaqti aytilgan matn → bir nechta ovqat. */
      List<Meal> draft(AppUser u, List<StoredPhoto> photos, String text);
  }
  ```
  (qolgan metodlar Task 4–5 da shu interfeysga qo'shiladi.)

- [ ] **Step 1:** `MealIntakeServiceImpl.analyzeAndRender` ning Telegramsiz qismi (AI tahlili, `isFood` tekshiruvi, `LABEL` kirish turi, `byClock`/`byMealType` bo'lish, `createDraft`, `linkToMeal`, `linkUsage`) va `ImageInput` yasash (`ImageShrinker` bilan) `MealAiServiceImpl.draft` ga **ko'chiriladi** (nusxa emas — eski joydan o'chiriladi).
- [ ] **Step 2:** `MealIntakeServiceImpl` faqat: byudjet tekshiruvi → saqlash (`storeTelegramPhoto`) → `mealAi.draft(...)` → bo'sh bo'lsa `meal.not_food`, aks holda kartalarni chizish va `setBotMessageId`. Xato → `showError` avvalgidek.
- [ ] **Step 3: Tekshirish.** Run: `./mvnw -q test` → yashil. `TmpTelegramMealGoldenTest` → `golden-after.txt`; `diff golden-before.txt golden-after.txt` → bo'sh.
- [ ] **Step 4: Commit** — `refactor(meal): move draft creation into shared MealAiService`.

---

### Task 4: `MealAiService` — savollar va javob

**Files:**
- Modify: `service/contract/MealAiService.java`, `service/MealAiServiceImpl.java`, `service/MealAnswerServiceImpl.java`, `service/telegram/mapper/MealCardRenderer.java`
- Create: `exception/InvalidAnswerException.java`

**Interfaces:**
- Produces (interfeysga qo'shiladi):
  ```java
  Optional<AiQuestion> currentQuestion(Meal meal);          // MealCardRenderer.currentQuestion mantig'i
  static int questionKey(Meal meal);                        // clarificationRound * 100 + questionIndex
  Optional<AiQuestion> activeQuestion(Meal meal, int key);  // DRAFT/SAVED, key mos, savolning taomi bor
  boolean needsAi(Meal meal, AiQuestion q);                 // GRAMS emas va raundlar tugamagan
  Meal answer(AppUser u, Meal meal, AiQuestion q, String answer); // InvalidAnswerException (noto'g'ri gramm)
  ```
  `answer`: GRAMS → `NumberInput.grams` → `mealService.applyGrams(u, id, itemIndex+1, grams, false)` → `advanceQuestion`; aks holda raund tugagan bo'lsa `advanceQuestion`, bo'lmasa `FoodAnalyzer` (`AiPurpose.CLARIFY`, kontekst `AnalysisContext(meal.getAiRawResponse(), q.text() + ": " + answer)`, `attachmentService.imagesForMeal`) → `usable` bo'lsa `replaceItems`, aks holda `advanceQuestion`.

- [ ] **Step 1:** Yuqoridagi metodlar `MealAiServiceImpl` ga; mantiq `MealAnswerServiceImpl.active/answer/clarify` va `MealCardRenderer.currentQuestion` dan **ko'chiriladi**.
- [ ] **Step 2:** `MealCardRenderer` `currentQuestion` va `round*100+index` kodlashni `MealAiService` orqali oladi (o'zining nusxasi o'chadi). `MealAnswerServiceImpl`: UI (xabarni tahrirlash, `close(analyzing)` — faqat `needsAi` true bo'lsa, `recovery`, `userStateService`) qoladi; tekshiruv va javobni qo'llash `activeQuestion`/`answer` ga o'tadi; `typed` dagi gramm oldindan tekshiruvi `NumberInput.grams` bilan (holat saqlanadi, avvalgidek).
- [ ] **Step 3: Tekshirish.** `./mvnw -q test` yashil; golden diff bo'sh (aniqlashtirish, maksimal raund, eskirgan savol, noto'g'ri raqam ssenariylari).
- [ ] **Step 4: Commit** — `refactor(meal): move question and answer logic into shared MealAiService`.

---

### Task 5: `MealAiService` — nom o'zgartirish va taom qo'shish; vaqtincha testni o'chirish

**Files:**
- Modify: `service/contract/MealAiService.java`, `service/MealAiServiceImpl.java`, `service/MealEditServiceImpl.java`
- Create: `exception/NotFoodException.java`
- Delete: `src/test/java/org/platform/life_log/service/TmpTelegramMealGoldenTest.java`

**Interfaces:**
- Produces:
  ```java
  Meal renameItem(AppUser u, long mealId, int pos, String name); // AI: name + ", 100 g", AiPurpose.RENAME; NotFoodException
  Meal addItems(AppUser u, long mealId, String text);            // AI: AiPurpose.ANALYZE; NotFoodException
  ```
  Ikkalasi ham natija `!isFood || items.isEmpty()` bo'lsa `NotFoodException`, aks holda `mealService.renameItem/addItems`.

- [ ] **Step 1:** `MealEditServiceImpl.analyzeThen` ning AI qismi `MealAiServiceImpl` ga ko'chiriladi; `analyzeThen` Telegram UI (`meal.analyzing`, `recovery`, `NotFoodException` → `meal.not_food`) uchun qoladi va `mealAi.renameItem/addItems` ni chaqiradi. Nom uzunligi (`MAX_NAME_LENGTH`) tekshiruvi `MealEditServiceImpl` da qoladi (UI qoidasi), web uchun DTO `@Size` bilan.
- [ ] **Step 2: Tekshirish.** `./mvnw -q test` yashil; golden diff bo'sh (nom, qo'shish, "ovqat emas" ssenariylari).
- [ ] **Step 3:** `TmpTelegramMealGoldenTest.java` ni o'chiring; `git status` da test fayli qolmagan.
- [ ] **Step 4: Commit** — `refactor(meal): move rename and add-items AI logic into shared MealAiService`.

---

### Task 6: Umumiy asos — xato, javob konverti, `MyJpaRepository`, MapStruct (debtly uslubi)

**Files:**
- Create: `exception/ErrorMessageException.java`, `exception/NotFoodException.java`, `exception/InvalidAnswerException.java`, `exception/RateLimitedException.java`, `handler/GlobalExceptionHandler.java`, `payload/response/{ResponseDTO,PageDTO}.java`, `payload/errors/{ErrorDTO,FieldErrorDTO}.java`, `repository/{MyJpaRepository,MyJpaRepositoryImpl}.java`
- Modify: `LifeLogAiApplication.java` (`@EnableJpaRepositories(repositoryBaseClass = MyJpaRepositoryImpl.class)`), `pom.xml` (mapstruct + `lombok-mapstruct-binding` + processor path, jjwt, springdoc 3.1.1 — debtly pom'idagi bilan bir xil versiyalar), `src/main/resources/messages_uz.properties`, `docs/superpowers/code-style.md`

**Interfaces:**
- Produces:
  ```java
  public class ErrorMessageException extends RuntimeException {      // code: "EMAIL_TAKEN"; xabar kaliti: "api.error." + code
      public ErrorMessageException(String code, HttpStatus status, Object... args);
      String getCode(); HttpStatus getStatus(); Object[] getArgs();
  }
  public class ResponseDTO<T> { static <T> ResponseDTO<T> success(T data); static <T> ResponseDTO<T> error(ErrorDTO e); }
  public class ErrorDTO { int status; String code; String message; String path; List<FieldErrorDTO> fieldErrors; }
  public record PageDTO<T>(List<T> content, int page, int size, long totalElements, int totalPages) { public PageDTO(List<T> content, Page<?> page); }
  public interface MyJpaRepository<T, ID> extends JpaRepository<T, ID> {
      T findByIdOrElseThrow(ID id);                 // topilmasa ErrorMessageException("ENTITY_NOT_FOUND", NOT_FOUND, entityName, id)
      T findByIdOrElseThrow(ID id, String code);    // topilmasa ErrorMessageException(code, NOT_FOUND, id)
  }
  ```
  `GlobalExceptionHandler` — `@RestControllerAdvice(basePackages = "org.platform.life_log.controller.api")` (Telegram webhook controller'iga tegmaydi). Debtly'dagi handlerlar to'plami: `ErrorMessageException`, `AuthenticationException`→401, `AccessDeniedException`→403, `MethodArgumentNotValidException`/`BindException`/`ConstraintViolationException`/`HandlerMethodValidationException` → 400 `VALIDATION_FAILED` + `fieldErrors`, `MethodArgumentTypeMismatchException`, `MissingServletRequestParameterException`, `HttpMessageNotReadableException` → 400, `HttpMediaTypeNotSupportedException` 415, `HttpRequestMethodNotSupportedException` 405, `NoResourceFoundException` 404, `DataIntegrityViolationException` 409, `IllegalArgumentException` → 400 (xabar faqat logda), `MaxUploadSizeExceededException` 413, `Exception` → 500 (faqat log). Shuningdek mavjud domen xatolari: `DailyLimitExceededException` → 429 `AI_LIMIT_USER`/`AI_LIMIT_POOL`, `AiNotConfiguredException` 503 `AI_NOT_CONFIGURED`, `AiUnavailableException`/`AiHttpException` 502 `AI_UNAVAILABLE`, `MealNotFoundException` 404 `MEAL_NOT_FOUND`, `MealNotActiveException` 409 `MEAL_NOT_ACTIVE`, `IllegalRoleChangeException` 409, `StorageException` 502 `STORAGE_ERROR`, `NotFoodException` 422 `NOT_FOOD`, `InvalidAnswerException` 400, `RateLimitedException` 429 `RATE_LIMITED` (+ `Retry-After` sarlavhasi). Har handler `code` va `Msg.t("api.error." + code, args)` dan olingan xabar bilan javob beradi.

- [ ] **Step 1:** Yuqoridagi klasslar. `MyJpaRepositoryImpl` — `SimpleJpaRepository` dan; debtly'dagi `findAll()` ni 100 ga cheklash **ko'chirilmaydi** (mavjud repository'lar xulqi o'zgarmasligi uchun). Mavjud repository'lar `JpaRepository` da qoladi (ularga tegilmaydi); faqat yangilari `MyJpaRepository` dan.
- [ ] **Step 2:** `pom.xml`: MapStruct (`mapstruct` + `mapstruct-processor` + `lombok-mapstruct-binding` annotationProcessorPaths, Lombok tartibi debtly pom'idagidek), `jjwt-api/impl/jackson` 0.13.0, springdoc 3.1.1.
- [ ] **Step 3:** `messages_uz.properties` ga `api.error.*` kalitlari (har kod uchun bitta uzbekcha xabar; `{0}` bor xabarlarda apostrof `''`). Kodlar: `ENTITY_NOT_FOUND, VALIDATION_FAILED, INVALID_CREDENTIALS, UNAUTHORIZED, ACCOUNT_BLOCKED, FORBIDDEN, NOT_FOUND, CONFLICT, EMAIL_TAKEN, TELEGRAM_ALREADY_REGISTERED, INVALID_TELEGRAM_LOGIN, AI_LIMIT_USER, AI_LIMIT_POOL, AI_NOT_CONFIGURED, AI_UNAVAILABLE, NOT_FOOD, MEAL_NOT_FOUND, MEAL_NOT_ACTIVE, INVALID_ANSWER, RATE_LIMITED, STORAGE_ERROR, PAYLOAD_TOO_LARGE, REQUEST_INVALID, INTERNAL_ERROR`.
- [ ] **Step 4:** `code-style.md` ga yangi paketlar (`handler/`, `filter/`, `mapper/`, `payload/response|errors|api/`, `controller/api/`) qo'shiladi.
- [ ] **Step 5: Tekshirish.** Run: `./mvnw -q -DskipTests compile` → exit 0 (MapStruct+Lombok birga ishlaydi). Run: `./mvnw -q test` → yashil (mavjud repository'lar `repositoryBaseClass` bilan ham ishlaydi, `WebhookControllerTest` buzilmagan).
- [ ] **Step 6: Commit** — `feat(api): shared error handling, response envelope and MyJpaRepository base`.

---

### Task 7: Akkaunt sxemasi va `telegramId` null-xavfsizligi

**Files:**
- Create: `db/changelog/changes/20261217_01.web_auth.yml`, `entity/RefreshToken.java`, `repository/RefreshTokenRepository.java`
- Modify: `db/changelog/db.changelog-master.yml`, `entity/AppUser.java`, `repository/AppUserRepository.java`, `service/UserServiceImpl.java`, `service/scheduling/EveningSummaryJob.java`, `service/ModelCatalogServiceImpl.java`, `service/telegram/mapper/PersonCardRenderer.java`, `service/telegram/mapper/PeopleImageRenderer.java` (+ `grep telegramId` audit natijasidagi boshqa joylar)

**Interfaces:**
- Produces:
  - `AppUser`: `telegramId` ixtiyoriy (noyob qoladi); yangi `String email` (noyob, kichik harf), `String passwordHash`, `boolean emailVerified` (default false).
  - `AppUserRepository`: `Optional<AppUser> findByEmail(String email)`; mavjud `findByTelegramId` o'zgarmaydi.
  - `RefreshToken extends AbsLongEntity`: `AppUser user`, `UUID familyId`, `String tokenHash` (noyob), `Instant expiresAt`, `Instant usedAt`, `Instant revokedAt`.
  - `RefreshTokenRepository extends MyJpaRepository<RefreshToken, Long>`: `Optional<RefreshToken> findByTokenHash(String)`; `@Modifying` `revokeFamily(UUID familyId, Instant at)`; `@Modifying` `revokeAllOfUser(Long userId, Instant at)`.

- [ ] **Step 1:** Liquibase (loyihaning mavjud YAML formati): `app_user.telegram_id` dan NOT NULL olib tashlanadi (noyoblik qoladi); `email` varchar(254) noyob (kichik harfga keltirish ilovada), `password_hash` varchar(100), `email_verified` boolean default false not null; `refresh_token` jadvali (FK `user_id` → `app_user` ON DELETE CASCADE, `token_hash` noyob, `family_id` uuid + indeks). Master'ga include.
- [ ] **Step 2: Null-xavfsizlik auditi.** Run: `grep -rn "getTelegramId\|telegramId" src/main` — har bir joyni ko'rib, Telegram ID'siz odamda qulamasligini ta'minlang. Majburiy: `UserServiceImpl.isEnvAdmin` (`telegramId == null` → false; `List.of().contains(null)` NPE tashlaydi), `EveningSummaryJob`/`findReminderCandidates` (`telegramId IS NOT NULL`), `ModelCatalogServiceImpl` Redis kaliti `admin.getId()` bo'yicha, `PersonCardRenderer`/`PeopleImageRenderer` `telegramId` null bo'lsa "—" ko'rsatadi, `AdminNotifier` va qolgan topilmalar.
- [ ] **Step 3: Tekshirish.** `./mvnw -q test` → yashil (Hibernate `validate` yangi sxemani tasdiqlaydi; Docker kerak). Telegram ID'siz odam bilan qo'lda tekshiruv Task 13 curl ssenariysida.
- [ ] **Step 4: Commit** — `feat(auth): optional telegram id, email credentials and refresh tokens schema`.

---

### Task 8: JWT, xavfsizlik zanjiri, cheklovlar

**Files:**
- Create: `config/security/ApiSecurityConfig.java`, `filter/JwtFilter.java`, `service/contract/JwtService.java`, `service/JwtServiceImpl.java`, `service/auth/RateLimiter.java`
- Modify: `config/properties/AppProp.java` (`Web`: `jwtSecret`, `accessTtl=15m`, `refreshTtl=30d`, `corsAllowedOrigins`, `swaggerEnabled`, `rateLimit.*`), `application.yaml` (`lifelog.web.*` muhit o'zgaruvchilaridan: `WEB_JWT_SECRET`, `WEB_ALLOWED_ORIGINS`, `WEB_SWAGGER_ENABLED`; `server.forward-headers-strategy: framework`; springdoc yo'llari `/api/docs`, `/api/swagger-ui.html`, `springdoc.*.enabled` = `WEB_SWAGGER_ENABLED`)

**Interfaces:**
- Produces:
  ```java
  public interface JwtService { String accessToken(AppUser u); long userId(String accessToken); } // JwtAuthenticationException/ErrorMessageException("UNAUTHORIZED") yaroqsiz yoki eskirgan bo'lsa
  public class RateLimiter { public void hit(String key, int max, Duration window); }              // oshsa RateLimitedException(retryAfterSeconds)
  @Retention(RUNTIME) @Target(METHOD) public @interface AiCall {}                                  // AI chaqiradigan endpoint belgisi (odam bo'yicha 10/daq)
  ```
  `JwtFilter` (`OncePerRequestFilter`, `@Component` **emas** — faqat `ApiSecurityConfig` ichida zanjirga qo'shiladi, shunda webhook zanjiriga ulanmaydi): Bearer bo'lsa tokenni tekshiradi, odamni `userId` bo'yicha bazadan yuklaydi, `BLOCKED` → `ACCOUNT_BLOCKED` 403, authority `ROLE_USER`/`ROLE_ADMIN`, `Authentication` ga `AppUser` qo'yadi; xato bo'lsa request atributiga yozadi (debtly kabi), qaror entry point'da.
  `ApiSecurityConfig`: `@Order(1)` `securityMatcher("/api/**")`, stateless, CSRF o'chiq, CORS (`CorsConfigurationSource`, faqat ro'yxat), `/api/v1/auth/{register,login,telegram,refresh}` ochiq, swagger yo'llari faqat `swaggerEnabled` bo'lsa ochiq, `/api/v1/admin/**` `ADMIN`, qolgani autentifikatsiyali; `authenticationEntryPoint` va `accessDeniedHandler` debtly'dagi kabi xato konvertini yozadi — lekin `basePackages` bilan cheklangan advice filtr xatolarini ushlamagani uchun ular `ErrorDTO`ni to'g'ridan-to'g'ri `ObjectMapper` bilan yozadi (bitta private `write(response, status, code)`); `HandlerInterceptor` (`WebMvcConfigurer`) odam bo'yicha umumiy (120/daq) va `@AiCall` (10/daq) cheklovlari; javob sarlavhalari (`nosniff`, `Referrer-Policy`, auth javoblarida `Cache-Control: no-store`).

- [ ] **Step 1:** `JwtServiceImpl` (jjwt HS256, `jwt-secret` bo'sh yoki < 32 bayt bo'lsa ishga tushishda xato), `RateLimiter` (Redis `INCR` + `EXPIRE`).
- [ ] **Step 2:** `JwtFilter`, `ApiSecurityConfig`, interceptor.
- [ ] **Step 3: Tekshirish.** `./mvnw -q test` → yashil (ayniqsa `WebhookControllerTest`). Ilovani ishga tushiring (`./mvnw spring-boot:run`, `.env` dagi local Postgres/Redis bilan): `curl -i localhost:8080/api/v1/me` → `401` + `{"success":false,"error":{"status":401,"code":"UNAUTHORIZED",...}}`; `curl -i -X POST localhost:8080/telegram/webhook` → avvalgidek `401` (secret yo'q); begona `Origin` bilan `OPTIONS` → `Access-Control-Allow-Origin` yo'q; `WEB_SWAGGER_ENABLED=true` bilan `/api/docs` ochiladi (springdoc Boot 4.2 bilan mosligi shu yerda tasdiqlanadi; mos kelmasa springdoc dependency'si olib tashlanadi, `@Operation` yozilmaydi — ledgerga qaror yoziladi).
- [ ] **Step 4: Commit** — `feat(api): stateless JWT security chain, CORS, rate limits`.

---

### Task 9: Auth servislari va controller

**Files:**
- Create: `service/contract/AuthService.java`, `service/AuthServiceImpl.java`, `service/contract/RefreshTokenService.java`, `service/RefreshTokenServiceImpl.java`, `service/auth/TelegramLoginVerifier.java`, `controller/api/AuthController.java`, `controller/api/MeController.java`, `payload/api/{AuthDTO,UserDTO}.java`, `mapper/{AuthMapper,UserMapper}.java`
- Modify: `service/contract/UserService.java` + `UserServiceImpl.java` (Telegram bilan topish/yaratish — mavjud `upsertFromTelegram` mantig'i qayta ishlatiladi, widget ma'lumotidan kerakli obyekt yasaladi; yangi nusxa yozilmaydi)

**Interfaces:**
- Produces:
  ```java
  // AuthDTO ichida: RegisterDTO{email,password,firstName?}, LoginDTO{email,password}, TelegramLoginDTO{id,firstName,lastName,username,photoUrl,authDate,hash},
  //   RefreshDTO{refreshToken}, CredentialsDTO{email,password}, PasswordDTO{currentPassword,newPassword}, TokenDTO{accessToken,refreshToken,expiresIn}
  // UserDTO ichida: MeDTO{id,role,email,telegramLinked,firstName,plan,planExpiresAt,dailyTokenLimit,usedToday}
  public interface AuthService {
      AuthDTO.TokenDTO register(AuthDTO.RegisterDTO d, String ip);          // EMAIL_TAKEN 409
      AuthDTO.TokenDTO login(AuthDTO.LoginDTO d, String ip);                // INVALID_CREDENTIALS 401; BLOCKED 403
      AuthDTO.TokenDTO loginTelegram(AuthDTO.TelegramLoginDTO d, String ip);// INVALID_TELEGRAM_LOGIN 401
      AuthDTO.TokenDTO refresh(AuthDTO.RefreshDTO d);                       // qayta ishlatilsa oila bekor + 401
      void logout(AuthDTO.RefreshDTO d);
      void logoutAll(AppUser u);
      void linkTelegram(AppUser u, AuthDTO.TelegramLoginDTO d);             // band bo'lsa TELEGRAM_ALREADY_REGISTERED 409
      void setCredentials(AppUser u, AuthDTO.CredentialsDTO d);             // email band yoki odamda allaqachon bor → 409
      void changePassword(AppUser u, AuthDTO.PasswordDTO d);                // hamma refresh tokenlar bekor
  }
  public class TelegramLoginVerifier { public long verify(AuthDTO.TelegramLoginDTO d); }  // telegramId
  ```
  Endpointlar: `POST /api/v1/auth/{register,login,telegram,refresh,logout,logout-all,link-telegram}`, `POST /api/v1/me/{credentials,password}`, `GET /api/v1/me` → `UserDTO.MeDTO` (`PlanService`, `DailyLimitService.usedToday`). Parol: `@Size(min = 8, max = 72)`, email `@Email`.

- [ ] **Step 1:** `TelegramLoginVerifier` (spec §7.3: `data_check_string` — maydonlar `auth_date, first_name, id, last_name, photo_url, username` nomlari bilan, null bo'lmaganlari, alifbo tartibida; `HMAC_SHA256(SHA256(botToken))`; `MessageDigest.isEqual`; `auth_date` ≤ 10 daq; Redis `lifelog:tg-login:{hash}` qayta-ishlatish belgisi).
- [ ] **Step 2:** `RefreshTokenService` (tasodifiy 32 bayt, bazada SHA-256; aylantirish; qayta ishlatishni aniqlash → `revokeFamily`) va `AuthServiceImpl` (register: email kichik harf, `PlanService.free()`, `Role.USER`, `telegramId = null`, parol `PasswordEncoder` BCrypt-12; login: bir xil xato matni email yo'q yoki parol noto'g'ri bo'lsa; `RateLimiter`: register IP bo'yicha, login email+IP va IP, telegram IP). Xatolar `ErrorMessageException` bilan.
- [ ] **Step 3:** MapStruct mapperlar (`AuthMapper.toEntity(RegisterDTO, @Context PasswordEncoder)`, `UserMapper.toDTO(...)`), controller'lar debtly misoliga mos (`@Operation`, `ResponseEntity<ResponseDTO<?>>`).
- [ ] **Step 4: Tekshirish.** `./mvnw -q test` yashil. `curl` bilan: register (200, tokenlar) → xuddi shu email katta harfda (409 `EMAIL_TAKEN`) → login noto'g'ri parol (401 `INVALID_CREDENTIALS`) → `GET /api/v1/me` Bearer bilan (200) → `refresh` (yangi juftlik) → eski refresh qayta (401) va yangi juftlikdagi refresh ham bekor ekanini ko'ring → `link-telegram` noto'g'ri hash (401). To'g'ri Telegram imzosini bot tokeni bilan `openssl dgst -sha256 -hmac` skripti orqali yasab: 200, qayta yuborganda 401.
- [ ] **Step 5: Commit** — `feat(auth): register, login, telegram login, refresh rotation, account linking`.

---

### Task 10: Ovqat API

**Files:**
- Create: `controller/api/MealController.java`, `service/contract/MealApiService.java`, `service/MealApiServiceImpl.java`, `payload/api/MealDTO.java`, `mapper/MealMapper.java`
- Modify: `service/contract/AttachmentService.java` + `AttachmentServiceImpl.java` (`storeUpload`), `service/storage/contract/AttachmentStorage.java` + `R2AttachmentStorage.java` (presigned URL)

**Interfaces:**
- Consumes: `MealAiService` (Task 3–5), `MealService`, `AttachmentService`, `DailyLimitService.requireBudget`, `PlanService.maxPhotosPerMessage`, `NutritionCalculator`.
- Produces:
  ```java
  // AttachmentService:
  StoredPhoto storeUpload(AppUser u, byte[] image);   // JPEG'ga o'tkazadi, R2 ga yozadi, Attachment qatori (telegramFileId = null)
  // AttachmentStorage:
  String presignedGetUrl(String key, Duration ttl);
  // MealApiService (har metod AppUser oladi, MealDTO.* qaytaradi; begona/yo'q ovqat → MEAL_NOT_FOUND 404):
  List<MealDTO.ResponseDTO> create(AppUser u, List<MultipartFile> photos, String text);
  MealDTO.ResponseDTO get(AppUser u, long id);
  MealDTO.ResponseDTO answer(AppUser u, long id, MealDTO.AnswerDTO d);
  MealDTO.ResponseDTO skipQuestion(AppUser u, long id, int questionKey);
  MealDTO.ResponseDTO patchItem(AppUser u, long id, int pos, MealDTO.ItemPatchDTO d);
  MealDTO.ResponseDTO addItems(AppUser u, long id, MealDTO.AddItemDTO d);
  MealDTO.ResponseDTO deleteItem(AppUser u, long id, int pos);
  MealDTO.ResponseDTO setMealType(AppUser u, long id, MealDTO.MealTypeDTO d);
  MealDTO.ResponseDTO confirm(AppUser u, long id);  MealDTO.ResponseDTO cancel(AppUser u, long id);
  List<MealDTO.PhotoDTO> photos(AppUser u, long id);   // [{url, expiresAt}], muddat 10 daq
  ```
  Endpointlar (spec §7.6): `POST /meals` (`multipart` `photos` + `caption`, yoki JSON `{text}`; `@AiCall`), `GET /meals/{id}`, `POST /meals/{id}/answers` (`{questionKey, optionIndex | text}`, `@AiCall`; eskirgan kalit → 409 `MEAL_NOT_ACTIVE`), `POST /meals/{id}/questions/{key}/skip`, `PATCH /meals/{id}/items/{pos}` (`{grams}` yoki `{name}`; nom → `@AiCall`), `POST /meals/{id}/items` (`{text}`, `@AiCall`), `DELETE /meals/{id}/items/{pos}`, `PATCH /meals/{id}` (`{mealType}`), `POST /meals/{id}/{confirm|cancel}`, `GET /meals/{id}/photos`.
  `MealDTO.ResponseDTO`: `id, status, mealType, eatenAt, localDate, inputType, items[{position,name,grams,gramsSource,kcal,protein,fat,carbs,confidence}], totals, currentQuestion{key,itemIndex,type,text,options}|null, photoCount`. `MealMapper.toDTO(Meal, @Context MealAiService)` — `currentQuestion` `@Mapping(expression)` orqali.

- [ ] **Step 1:** `storeUpload` (rasmni `ImageIO` bilan dekodlash; dekodlanmasa 400 `REQUEST_INVALID`; JPEG'ga yozish; `storeTelegramPhoto` bilan umumiy qismi — `Attachment` yaratish/`keyOf`/`storage.put` — bitta private metodga chiqariladi, nusxa yo'q) va `presignedGetUrl` (`S3Presigner`, R2 endpoint).
- [ ] **Step 2:** `MealApiServiceImpl`: `create` tartibi: `requireBudget` → fayl sonini `PlanService.maxPhotosPerMessage` bilan solishtirish (oshsa 400) → turi/hajmi (JPEG/PNG, ≤ 10 MB) → `storeUpload` → `mealAi.draft` → bo'sh bo'lsa `NotFoodException`. Ownership tekshiruvi bitta private `owned(u, id)` da (`MealRepository` orqali; begona → `MEAL_NOT_FOUND`).
- [ ] **Step 3: Tekshirish.** `./mvnw -q test` yashil. `curl`: matnli ovqat → 200 va `meals[0].items`; savol bo'lsa `answers` bilan javob → `MealDTO` yangilanadi; gramm o'zgartirish; taom qo'shish; `confirm`; boshqa odam tokeni bilan shu `id` → 404; ikki rasm FREE tarifida → 400; `photos` dagi URL bilan rasm yuklab olinadi; bot orqali yozilgan ovqat web'da `GET /meals/{id}` da ko'rinadi; limitni tugatib → 429 `AI_LIMIT_USER`.
- [ ] **Step 4: Commit** — `feat(api): meal endpoints on top of shared MealAiService`.

---

### Task 11: Kunlar, vazn, profil va limit API

**Files:**
- Create: `controller/api/{DayController,WeightController,ProfileController}.java`, `service/contract/ProfileApiService.java`, `service/ProfileApiServiceImpl.java`, `payload/api/ProfileDTO.java`

**Interfaces:**
- Consumes: `DailySummaryService` (`day`, `week`, `previousDayWithMeals`, `nextDayWithMeals`, `today`), `WeightService` (`log`, `history`), `ProfileService`, `ProfileLimits`, `PlanService`, `DailyLimitService`.
- Produces: `GET /days/{date|today}` → `{summary, previousDate, nextDate}`; `GET /days/week?end=` → `List<DaySummary>`; `POST /weight {kg}` → `WeightProgress` (25–300 oralig'i `WeightService.log` dan); `GET /weight?days=90` → `List<WeightPoint>`. `DayController` va `WeightController` mavjud servislarni **to'g'ridan-to'g'ri** chaqiradi (orkestratsiya yo'q, javob mavjud record'lar — yangi servis qatlami yozilmaydi). `ProfileApiService`: `ProfileDTO.ResponseDTO get(AppUser)`, `ProfileDTO.ResponseDTO update(AppUser, ProfileDTO.UpdateDTO)` (faqat berilgan maydonlar; `@Min/@Max` — `ProfileLimits`; vaqt zonasi `ProfileLimits.zone`; eslatma vaqti `H:mm`; `reminderEnabled`; `uiLanguage`; qo'lda norma `setManualTarget` → javobda `belowFloor`; `manualTarget: null` → `clearManualTarget`), `ProfileDTO.LimitsDTO limits(AppUser)` → `{plan, planExpiresAt, dailyTokenLimit, usedToday}`. Endpointlar: `GET/PATCH /me/profile`, `GET /me/limits`.

- [ ] **Step 1:** Servis va controller'lar; javoblarda ichki/maxfiy maydon yo'qligi tekshiriladi.
- [ ] **Step 2: Tekshirish.** `./mvnw -q test` yashil. `curl`: profilni to'ldirish (yosh 4 → 400 `VALIDATION_FAILED`), `GET /days/today`, vazn qo'shish (24 → 400), `GET /me/limits` — `usedToday` ovqat qo'shilgandan keyin oshgan.
- [ ] **Step 3: Commit** — `feat(api): days, weight, profile and limits endpoints`.

---

### Task 12: Admin API

**Files:**
- Create: `controller/api/{AdminUserController,AdminStatsController,AdminAiController}.java`, `service/contract/AdminApiService.java`, `service/AdminApiServiceImpl.java`, `payload/api/AdminDTO.java`, `mapper/AdminMapper.java`

**Interfaces:**
- Consumes: `UserService` (`list`, `counts`, `changeRole`, `setDailyLimit`), `PlanService.assign`, `StatsService`, `AppSettingService`, `DailyLimitService.poolUsedToday`, `AiSettingsService`, `ModelCatalogService`, `PriceService`.
- Produces (spec §7.6 admin; hammasi tavsifida "Admin only."): `GET /admin/users?page&size&search&role` → `PageDTO<AdminDTO.UserDTO>` (debtly paging qoidasi), `GET /admin/users/{id}`, `PATCH /admin/users/{id}/role`, `PUT /admin/users/{id}/limit`, `PUT /admin/users/{id}/plan`, `GET /admin/stats`, `GET /admin/people-counts`, `GET/PUT /admin/settings/free-pool`, `GET /admin/ai`, `GET /admin/ai/providers`, `GET /admin/ai/providers/{p}/models?query&page`, `PUT /admin/ai/candidate`, `POST /admin/ai/test-mode/{start|stop}`, `POST /admin/ai/activate`, `DELETE /admin/ai/candidate`, `PUT /admin/ai/prices`.

- [ ] **Step 1:** Telegram handlerlari (`PeopleFlow`, `PeopleCallbackHandler`, `StatsHandler`, `ModelAdminFlow`, `ModelAdminCallbackHandler`, `ModelAdminStateHandler`) qaysi servis chaqiruvlarini, qanday tekshiruv bilan qilishini o'qing — web ham **xuddi shu** servis chaqiruvlari va tekshiruvlarni ishlatadi (tekshiruv servisda bo'lsa servisdan; faqat handlerda bo'lsa — Task 2 usulida umumiy joyga chiqarib ikkalasi ishlatadi). Mavjud domen xatolari (`IllegalRoleChangeException` va h.k.) `GlobalExceptionHandler` orqali javobga aylanadi.
- [ ] **Step 2: Tekshirish.** `./mvnw -q test` yashil. `curl`: oddiy odam tokeni bilan `/admin/**` → 403; admin bilan odamlar ro'yxati; rolni o'zgartirish (env-admin va oxirgi admin → 409); limit qo'yish; FREE umumiy chegarani o'zgartirish va `GET` da yangi qiymat; botdagi admin menyusida ham o'sha qiymat.
- [ ] **Step 3: Commit** — `feat(api): admin endpoints for users, plans, stats, free pool and AI models`.

---

### Task 13: API hujjati va yakuniy tekshiruv

**Files:**
- Create: `docs/api-documentation/controller/{AuthController,MeController,MealController,DayController,WeightController,ProfileController,AdminUserController,AdminStatsController,AdminAiController}.md`
- Modify: `docs/superpowers/specs/2026-12-17-web-api-auth-design.md` (Holat qatori)

- [ ] **Step 1:** Har controller uchun hujjat, debtly formatida (`docs/api-documentation/controller/<Controller>.md`: tepada `create - <sana>` qatori, jadval: metod/yo'l/vazifa, umumiy javob formati, har endpoint: ruxsat, so'rov, javob misoli, xato kodlari). Qo'shimcha umumiy bo'lim (`AuthController.md` ichida): access eskirsa → refresh → qayta urinish; refresh 401 → qayta login; Telegram widget maydonlari; CORS/`.env` sozlamalari; `Retry-After`.
- [ ] **Step 2: Yakuniy ssenariy** (`curl`, spec §8): register → login → `GET /me` → refresh (eski qayta ishlatilsa 401) → profil → rasm yuborish → savolga javob → tahrir → confirm → `GET /days/today` → vazn → limit tugaganda 429 → taqiqlangan odam tokeni 403 → noto'g'ri CORS origin rad → noto'g'ri Telegram imzosi 401 → botdagi odam bilan bir xil akkaunt (bot orqali yozilgan ovqat web'da ko'rinadi, web'da yozilgani botdagi `/today` da ko'rinadi) → Telegram ID'siz akkaunt bor holatda admin "Odamlar" va kechki xulosa job'i xatosiz.
- [ ] **Step 3:** `./mvnw -q clean test` yashil. Spec'ning Holat qatorini "amalga oshirilgan" ga o'zgartiring.
- [ ] **Step 4: Commit** — `docs: web API contract`.
