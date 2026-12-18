# Ommaga ochish, tariflar va token limiti — amalga oshirish rejasi

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Botni tasdiqlashsiz ommaga ochish; AI sarfini tarif asosidagi kunlik **token** limiti va FREE foydalanuvchilar uchun admin o'zgartiradigan umumiy kunlik chegara bilan cheklash; pullik obunaga tayyor `plan` modelini qo'yish.

**Architecture:** `plan` jadvali + `AppUser.plan`/`planExpiresAt` limitni belgilaydi; token hisobi Redis'da, yagona yozish nuqtasi `AiUsageServiceImpl.record`, yagona tekshiruv nuqtasi `FoodAnalyzer.analyze`. Telegram kodiga faqat §Tegiladigan fayllar'dagi joylarda tegiladi.

**Tech Stack:** Spring Boot 4.2, Java 17, Postgres + Liquibase (YAML), Redis (`StringRedisTemplate`), Lombok, Maven (`./mvnw`).

**Spec:** `docs/superpowers/specs/2026-12-15-public-access-plans-design.md`

## Global Constraints

- FREE: **10 000 token/kun**, 1 rasm/xabar. PRO: 200 000 token/kun, 5 rasm/xabar (hech kimga berilmaydi; egasi keyin o'zgartiradi).
- FREE umumiy kunlik chegara boshlang'ich qiymati **100 000** token — kodda emas, `app_setting` jadvalida (kalit `free_pool_daily_tokens`), admin Telegram menyusidan o'zgartiradi.
- Odam limiti kuni — odamning `timezone` i bo'yicha; umumiy chegara kuni — `Asia/Tashkent`. Redis kalitlari TTL 172800 s.
- Adminlar (`Role.ADMIN`) uchun limit yo'q va ular umumiy chegaraga hisoblanmaydi.
- `BLOCKED` faqat taqiqlangan odam; rad etilgan (qarori bor) `BLOCKED` o'zgarmaydi.
- Tarif muddati o'tgan bo'lsa samarali tarif `FREE` (o'qishda hisoblanadi, job yo'q).
- AI'ga yuboriladigan rasm uzun tomoni **1024 px** gacha (`lifelog.ai.image-max-side`); R2'dagi asl rasm o'zgarmaydi.
- To'lov, obuna sotish, web auth/API — bu rejada **yo'q**.
- Kod uslubi `docs/superpowers/code-style.md` (qatlamli paketlar, `contract/` + `Impl`, har fayl sarlavhasida `Created by: Abdulbosit`, matnlar `messages_uz.properties`'da). Foydalanuvchiga ko'rinadigan matn o'zbekcha.
- **Test siyosati (egasi qoidasi, xotira `no-new-tests`):** yangi test yozilmaydi. Tekshiruv: `./mvnw -q -DskipTests compile`, `./mvnw -q test` va Task 7 dagi qo'lda ssenariy. Signaturasi o'zgargani sabab sinib qolgan **mavjud** testlar (`DailyLimitServiceTest`, `UserServiceTest`, `UpdateRouterTest`, `FoodAnalyzerTest`, `AiUsageServiceTest`) yangi xatti-harakatga moslab tuzatiladi — bu yangi test emas.
- Har implementer ishni `ponytail` skill'i bilan boshlaydi (code-style §1).

## Review Focus

Spec jim, lekin odamga tegishi mumkin bo'lgan holatlar (har biri Task 7 qo'lda ssenariysida tekshiriladi; yangi test yo'q):

1. Tarif muddati o'tgan odam FREE limitiga qaytadi, `plan` qatori o'zgarmaydi.
2. Umumiy chegara tugagach FREE odam **boshqa** xabar oladi (`ai.pool_reached`), PRO odam va admin ishlashda davom etadi.
3. Ikkinchi (repair) AI chaqiruvi ham tokenini hisobga qo'shadi; noto'g'ri JSON bilan tugagan chaqiruv ham.
4. Rasmi dekodlanmaydigan yoki allaqachon ≤1024 px bo'lgan fayl xatosiz asl holida AI'ga ketadi.
5. Albomda tarif ruxsatidan ko'p rasm bo'lsa, ortiqchasi tashlanadi va odamga aytiladi (jimgina yo'qolmaydi).

## Tegiladigan fayllar

Hamma yo'llar `src/main/java/org/platform/life_log/` ga nisbatan (resurslar — `src/main/resources/`).

- **Yangi:** `entity/Plan.java`, `entity/AppSetting.java`, `repository/PlanRepository.java`, `repository/AppSettingRepository.java`, `service/contract/PlanService.java`, `service/PlanServiceImpl.java`, `service/contract/AppSettingService.java`, `service/AppSettingServiceImpl.java`, `utils/ImageShrinker.java`, `service/telegram/handler/state/FreePoolStateHandler.java`, `db/changelog/changes/20261215_01.create_plan_and_settings.yml`.
- **O'zgaradi:** `entity/AppUser.java`, `enums/UserState.java`, `exception/DailyLimitExceededException.java`, `service/contract/DailyLimitService.java`, `service/DailyLimitServiceImpl.java`, `service/AiUsageServiceImpl.java`, `service/ai/food/FoodAnalyzer.java`, `service/MealIntakeServiceImpl.java`, `service/AttachmentServiceImpl.java`, `service/telegram/mapper/MealCardRecovery.java`, `service/UserServiceImpl.java`, `service/telegram/handler/message/AccessGateImpl.java`, `service/telegram/keyboard/Keyboards.java`, `service/telegram/handler/command/AdminMenuHandler.java`, `service/telegram/handler/state/PeopleStateHandler.java`, `service/telegram/mapper/PersonCardRenderer.java`, `config/properties/AppProp.java`, `application.yaml`, `messages_uz.properties`, `db/changelog/db.changelog-master.yml`.

---

### Task 1: Sxema va entity'lar

**Files:**
- Create: `db/changelog/changes/20261215_01.create_plan_and_settings.yml`, `entity/Plan.java`, `entity/AppSetting.java`, `repository/PlanRepository.java`, `repository/AppSettingRepository.java`
- Modify: `db/changelog/db.changelog-master.yml` (include qo'shiladi), `entity/AppUser.java`

**Interfaces:**
- Produces:
  - `Plan extends AbsLongEntity`: `String code` (unique), `int dailyTokenLimit`, `int maxPhotosPerMessage`, `boolean active`; jadval `plan`.
  - `AppSetting` (`AiSettings` uslubida, `AbsLongEntity`siz): `@Id String key` (ustun `setting_key`), `String value`, `Instant updatedAt`; jadval `app_setting`.
  - `PlanRepository.findByCode(String code): Optional<Plan>`; `AppSettingRepository extends JpaRepository<AppSetting, String>`.
  - `AppUser.plan: Plan` (`@ManyToOne(fetch = EAGER, optional = false)`, ustun `plan_id` — `open-in-view: false` bo'lgani uchun LAZY emas), `AppUser.planExpiresAt: Instant` (null = muddatsiz).

- [ ] **Step 1: Liquibase fayli.** Bir fayl, bir nechta changeSet (id: `20261215-01-...`, author `Abdulbosit`), tartib bilan:
  1. `plan` jadvali (`id` identity PK, `code` varchar(16) unique not null, `daily_token_limit` int, `max_photos_per_message` int, `active` boolean default true, `created_at`/`updated_at` timestamptz not null — `weight_log` jadvalidagi kabi) + ikki qator: `FREE` (10000, 1), `PRO` (200000, 5); `created_at`/`updated_at` = `NOW()`.
  2. `app_setting` jadvali (`setting_key` varchar(64) PK, `value` varchar(255) not null, `updated_at` timestamptz not null) + qator `free_pool_daily_tokens` = `100000`.
  3. `app_user` ga `plan_id` bigint (avval nullable) + FK `plan(id)`; barcha qatorga `FREE` id'sini yozish; keyin `NOT NULL`; default qatorlar uchun yangi ustun `plan_expires_at` timestamptz (nullable).
  4. `UPDATE app_user SET daily_ai_limit = NULL` (eski qiymatlar chaqiruv sonida edi).
  5. `UPDATE app_user SET role = 'USER' WHERE role = 'BLOCKED' AND access_decided_at IS NULL` (kutayotganlar kiradi; rad etilganlarda `access_decided_at` bor — tegilmaydi).
  Har changeSet'ga rollback yozing (jadval/ustun o'chirish; 4–5 uchun `empty`).
- [ ] **Step 2:** `db.changelog-master.yml` ga yangi fayl include qilinadi (oxirgi `20261206_09` dan keyin).
- [ ] **Step 3:** Entity va repository'lar yuqoridagi signaturalar bilan; `AppUser` ga `plan` va `planExpiresAt` qo'shiladi.
- [ ] **Step 4: Tekshirish.** Run: `./mvnw -q -DskipTests compile` → xatosiz. Run: `./mvnw -q test -Dtest=LifeLogAiApplicationTests` → context ko'tariladi (Hibernate `ddl-auto: validate` yangi ustun/jadvallarni tasdiqlaydi; Docker kerak).
- [ ] **Step 5: Commit** — `feat(plan): plan and app_setting tables, user plan columns`.

---

### Task 2: PlanService va AppSettingService

**Files:**
- Create: `service/contract/PlanService.java`, `service/PlanServiceImpl.java`, `service/contract/AppSettingService.java`, `service/AppSettingServiceImpl.java`

**Interfaces:**
- Consumes: Task 1 entity/repository'lari, `Clock` bean.
- Produces:
  ```java
  public interface PlanService {
      Plan free();                                   // kod "FREE"
      Plan effective(AppUser u);                     // planExpiresAt o'tgan bo'lsa free(), aks holda u.getPlan()
      boolean isFree(AppUser u);                     // effective(u).getCode().equals("FREE")
      int dailyTokenLimit(AppUser u);                // u.getDailyAiLimit() != null ? shu : effective(u).getDailyTokenLimit()
      int maxPhotosPerMessage(AppUser u);            // effective(u).getMaxPhotosPerMessage()
      void assign(long userId, String planCode, Instant expiresAt); // kelajakdagi to'lov shu metodni chaqiradi; hozir chaqiruvchi yo'q
  }
  public interface AppSettingService {
      long freePoolDailyTokens();                    // kalit "free_pool_daily_tokens"; qator yo'q bo'lsa IllegalStateException
      void setFreePoolDailyTokens(long tokens);      // updatedAt yangilanadi
  }
  ```

- [ ] **Step 1:** Ikkala interfeys va implementatsiya (`@Service @RequiredArgsConstructor`, o'qish metodlari `@Transactional(readOnly = true)`, yozuvchilari `@Transactional`). `assign` noma'lum yoki nofaol `planCode` uchun `IllegalArgumentException`; foydalanuvchini `UserService.get` orqali emas, `AppUserRepository.findByIdOrThrow` bilan oling (UserServiceImpl'dagidek).
- [ ] **Step 2: Tekshirish.** Run: `./mvnw -q -DskipTests compile` → xatosiz.
- [ ] **Step 3: Commit** — `feat(plan): plan resolution and app settings services`.

---

### Task 3: Token hisobi va limit

**Files:**
- Modify: `exception/DailyLimitExceededException.java`, `service/contract/DailyLimitService.java`, `service/DailyLimitServiceImpl.java`, `service/AiUsageServiceImpl.java`, `service/ai/food/FoodAnalyzer.java`, `service/MealIntakeServiceImpl.java` (`errorKey`), `service/telegram/mapper/MealCardRecovery.java` (`failure`), `config/properties/AppProp.java` (`Ai.dailyLimitPerUser` o'chiriladi), `application.yaml` (`daily-limit-per-user` qatori o'chiriladi), `messages_uz.properties`; mavjud testlar moslanadi.

**Interfaces:**
- Consumes: `PlanService`, `AppSettingService` (Task 2).
- Produces:
  ```java
  public class DailyLimitExceededException extends RuntimeException {
      public enum Reason { USER, FREE_POOL }
      public DailyLimitExceededException(Long userId, Reason reason);
      public Reason reason();
  }
  public interface DailyLimitService {
      void requireBudget(AppUser u);        // ADMIN: hech narsa. used >= dailyTokenLimit -> Reason.USER;
                                            // so'ng isFree(u) && poolUsedToday() >= freePoolDailyTokens() -> Reason.FREE_POOL
      void addUsage(AppUser u, int tokens); // odam kalitiga INCRBY; ADMIN bo'lmasa va isFree(u) bo'lsa umumiy kalitga ham
      long usedToday(AppUser u);
      long poolUsedToday();
  }
  ```
  Redis kalitlari: odam — `lifelog:ai-tokens:{userId}:{yyyyMMdd}` (odam zonasida), umumiy — `lifelog:ai-pool:{yyyyMMdd}` (`Asia/Tashkent`); har ikkisiga `expire(172800 s)`.

- [ ] **Step 1:** Exception va `DailyLimitService`/`Impl` yuqoridagi signaturalar bilan qayta yoziladi (`tryConsume`/`remaining` o'chadi; `Impl` `AppProp.getAi().getDailyLimitPerUser()` o'rniga `PlanService.dailyTokenLimit` ishlatadi).
- [ ] **Step 2: Hisobga qo'shish.** `AiUsageServiceImpl.record`: `repository.save(entry)` dan keyin, `completion != null` bo'lsa `dailyLimit.addUsage(r.user(), completion.inputTokens() + completion.outputTokens())`. `RuntimeException`ni ushlab `log.warn` (faqat sinf nomi) — Redis xatosi AI xarajati yozuvini yo'qotmasin. Muvaffaqiyatsiz chaqiruv ham (tokeni bor bo'lsa) hisobga kiradi.
- [ ] **Step 3: Tekshiruv.** `FoodAnalyzer.analyze`: `if (!dailyLimit.tryConsume(user)) throw ...` o'rniga `dailyLimit.requireBudget(user)`.
- [ ] **Step 4: Xabarlar.** `MealIntakeServiceImpl.errorKey` va `MealCardRecovery.failure` da `DailyLimitExceededException` uchun `reason()` bo'yicha: `USER` → `ai.limit_reached`, `FREE_POOL` → `ai.pool_reached`. `messages_uz.properties`: `ai.limit_reached=⛔ Bugungi bepul AI limitingiz tugadi. Ertaga qayta urinib ko''ring.`; yangi `ai.pool_reached=⛔ Bugun bepul AI limiti hamma uchun tugadi. Ertaga qayta urinib ko''ring.`
- [ ] **Step 5:** Sinib qolgan mavjud testlarni moslash (`DailyLimitServiceTest` — yangi API; `FoodAnalyzerTest`, `AiUsageServiceTest` — yangi bog'liqlik). Run: `./mvnw -q test` → hammasi yashil.
- [ ] **Step 6: Commit** — `feat(limit): per-user and free-pool token budget`.

---

### Task 4: Tasdiqlashsiz kirish

**Files:**
- Modify: `service/UserServiceImpl.java` (`upsertFromTelegram`), `service/telegram/handler/message/AccessGateImpl.java`, `messages_uz.properties`; `UserServiceTest`, `UpdateRouterTest` moslanadi.

**Interfaces:**
- Consumes: `PlanService.free()` (Task 2), `UserApprovedEvent(long userId)` (mavjud).
- Produces: yangi odam `Role.USER` + `plan = free()`; env-admin avvalgidek `ADMIN` (+ `free()`).

- [ ] **Step 1:** `upsertFromTelegram`: yangi yaratilgan odamga `plan = planService.free()`; env-admin bo'lmasa `role = Role.USER`. Saqlangandan keyin, env-admin bo'lmagan yangi odam uchun `events.publishEvent(new UserApprovedEvent(user.getId()))` — shu `OnboardingListener` orqali xush kelibsiz xabari va profil onboarding'i ishga tushadi (hodisa AFTER_COMMIT, `fallbackExecution = true`). Ma'lum kamchilik: birinchi `/start` da `start.welcome` ham keladi (ikki xabar) — qabul qilingan.
- [ ] **Step 2:** `AccessGateImpl.handleBlocked`: adminga so'rov yuborish (REQUEST_KEY, `adminNotifier`, `requestText`, `approveRejectButtons`) va ularning ishlatilmay qolgan importlari/bog'liqliklari olib tashlanadi; faqat bir soatlik `NOTICE_KEY` xabari qoladi. `AccessCallbackHandler` va `UserService.approve/reject` **o'zgarmaydi** (eski xabarlardagi tugmalar ishlashda davom etadi).
- [ ] **Step 3: Matnlar.** `access.wait=⛔ Sizga kirish yopilgan.` (u endi faqat taqiqlanganlarga ko'rsatiladi); `access.granted=✅ Xush kelibsiz! Ovqatingiz rasmini, matnini yoki tarkib jadvalini yuboring.`
- [ ] **Step 4:** Mavjud testlarni moslash. Run: `./mvnw -q test` → yashil.
- [ ] **Step 5: Commit** — `feat(access): new users join as USER on the FREE plan without approval`.

---

### Task 5: Rasm soni va rasm kichraytirish

**Files:**
- Create: `utils/ImageShrinker.java`
- Modify: `service/MealIntakeServiceImpl.java` (`processPhotos`), `service/AttachmentServiceImpl.java` (`imagesForMeal`), `config/properties/AppProp.java` (`Ai.imageMaxSide = 1024`), `application.yaml` (`lifelog.ai.image-max-side: 1024`), `messages_uz.properties`

**Interfaces:**
- Consumes: `PlanService.maxPhotosPerMessage(AppUser)` (Task 2).
- Produces: `public final class ImageShrinker { public static byte[] shrink(byte[] image, int maxSide); }` — uzun tomoni `maxSide` dan katta bo'lsa nisbatni saqlab kichraytiradi va JPEG qilib qaytaradi (`javax.imageio`); allaqachon ≤ `maxSide` bo'lsa yoki dekodlanmasa **asl baytlarni** qaytaradi, hech qachon exception tashlamaydi.

- [ ] **Step 1:** `ImageShrinker` yuqoridagi shartnoma bilan.
- [ ] **Step 2:** `MealIntakeServiceImpl.processPhotos` boshida: `allowed = planService.maxPhotosPerMessage(u)`; `photos.size() > allowed` bo'lsa `photos = photos.subList(0, allowed)` va `api.sendMessage(chatId, msg.t("meal.photos_trimmed", String.valueOf(allowed)), null)`. Matn: `meal.photos_trimmed=ℹ️ Sizning tarifingizda bir xabarga {0} ta rasm olinadi, qolganlari hisobga olinmadi.` (`MediaGroupBuffer` o'zgarmaydi: u hali ham `meal.max-photos` bilan yuqori chegarani qo'yadi.)
- [ ] **Step 3:** AI'ga ketadigan ikkala `new ImageInput(...)` (`MealIntakeServiceImpl` ~75-qator, `AttachmentServiceImpl.imagesForMeal` ~92-qator) baytlarini `ImageShrinker.shrink(bytes, appProp.getAi().getImageMaxSide())` orqali beradi; R2'ga yoziladigan baytlarga tegilmaydi. Kerakli `AppProp`/`PlanService` bog'liqliklari qo'shiladi.
- [ ] **Step 4: Tekshirish.** Run: `./mvnw -q test` → yashil (mavjud testlar konstruktor o'zgarishiga moslanadi).
- [ ] **Step 5: Commit** — `feat(ai): plan photo cap per message and 1024px image downscale for AI`.

---

### Task 6: Admin boshqaruvi (Telegram)

**Files:**
- Create: `service/telegram/handler/state/FreePoolStateHandler.java`
- Modify: `enums/UserState.java` (`ADMIN_FREE_POOL`), `service/telegram/keyboard/Keyboards.java` (`adminMenu`), `service/telegram/handler/command/AdminMenuHandler.java`, `service/telegram/handler/state/PeopleStateHandler.java`, `service/telegram/mapper/PersonCardRenderer.java`, `messages_uz.properties`

**Interfaces:**
- Consumes: `AppSettingService`, `DailyLimitService.poolUsedToday()`, `PlanService.effective(AppUser)`, `UserStateService.set/clear`, `StateHandler` (`states()`, `handle(BotContext)` — `PeopleStateHandler` namunasi).
- Produces: admin menyusida "🆓 FREE limit" tugmasi.

- [ ] **Step 1:** `UserState.ADMIN_FREE_POOL` qo'shiladi. Agar `app_user.state` ustuni qisqa varchar bo'lsa (`20261206_02` changelog'ida tekshiring), 15 belgi sig'ishini tasdiqlang.
- [ ] **Step 2:** `Keyboards.adminMenu()` ga `back` qatoridan oldin `row("admin.menu.limits")` qatori; `admin.menu.limits=🆓 FREE limit`.
- [ ] **Step 3:** `AdminMenuHandler`: `supports`ga `admin.menu.limits` qo'shiladi; `handle`da (`else flow.status` dan **oldin**) shu tugma uchun `stateService.set(ctx.user(), UserState.ADMIN_FREE_POOL, Map.of())` va `msg.t("admin.pool_prompt", pool, used)` yuboriladi. `admin.pool_prompt=🆓 FREE foydalanuvchilar uchun kunlik umumiy chegara: <b>{0}</b> token.\nBugun ishlatildi: <b>{1}</b>.\n\nYangi qiymatni (token) yozing.`
- [ ] **Step 4:** `FreePoolStateHandler` (`@Component`, `states() = Set.of(ADMIN_FREE_POOL)`): admin bo'lmasa `stateService.clear` + `admin.forbidden`; matn `\d{1,10}` ga mos kelmasa `admin.pool_invalid` (`⚠️ Faqat butun son yozing.`) va holat saqlanadi; to'g'ri bo'lsa `appSettingService.setFreePoolDailyTokens`, `stateService.clear`, `admin.pool_saved=✅ Umumiy chegara saqlandi.`
- [ ] **Step 5: Odam limiti token ma'nosiga.** `PeopleStateHandler`: `MAX_LIMIT` = 10 000 000, regex `\\d{1,8}`; matnlar: `admin.limit_value={0} token/kun`, `admin.limit_default=tarif limiti`, `admin.limit_prompt=🔢 Kunlik AI limitini token hisobida yozing yoki tarif limitiga qaytarish uchun - yozing.`, `admin.limit_invalid=⚠️ Butun son yoki - yozing.`
- [ ] **Step 6: Odam kartasi.** `PersonCardRenderer` (karta matni `admin.person_card`): samarali tarif kodi va `planExpiresAt` (bo'lsa, sana; yo'q bo'lsa "muddatsiz") bitta qator bo'lib `{11}` placeholder bilan qo'shiladi. Karta rasm-render yo'li (`PeopleImageRenderer`) ham shu `limit(u)` ni ishlatishini tekshiring; `AI so'rovlari: bugun/shu oy` qatori o'zgarmaydi.
- [ ] **Step 7: Tekshirish.** Run: `./mvnw -q -DskipTests compile`, so'ng `./mvnw -q test` → yashil.
- [ ] **Step 8: Commit** — `feat(admin): editable FREE pool limit, token-based user limit, plan on person card`.

---

### Task 7: Yakuniy tekshiruv

**Files:** o'zgarishsiz (faqat tekshiruv; topilgan xato tegishli taskning faylida tuzatiladi).

- [ ] **Step 1:** Run: `./mvnw -q clean test` → hammasi yashil.
- [ ] **Step 2: Qo'lda ssenariy** (lokal ishga tushirib, Telegram'da): 
  1. Yangi akkaunt `/start` → xush kelibsiz + profil onboarding; admin so'rov **olmaydi**.
  2. FREE odam rasm yuboradi → karta; `ai_usage_log` va Redis `lifelog:ai-tokens:*` da token oshadi.
  3. Odam limitini (admin → Odamlar → Kunlik limit) `1` ga tushiring → keyingi rasm `ai.limit_reached` oladi (Review Focus 3: repair chaqiruvi tokeni ham sanaladi).
  4. Admin → "FREE limit" → `1` yozing; limiti `-` bilan tarifga qaytarilgan FREE odam `ai.pool_reached` oladi; admin akkaunt va (DB'da `plan_id` PRO ga o'zgartirilgan) odam ishlashda davom etadi (Review Focus 2).
  5. DB'da `plan_expires_at` ni o'tmishga qo'yilgan PRO odam FREE limitini oladi (Review Focus 1).
  6. FREE odam 3 ta rasmli albom yuboradi → 1 tasi olinadi va `meal.photos_trimmed` chiqadi (Review Focus 5).
  7. Rasm yuboring, so'ng AI so'rovidagi baytlar ≤1024 px ekanini log/qo'lda tekshiring; juda kichik rasm ham xatosiz o'tadi (Review Focus 4).
  8. Rad etilgan (`access_decided_at` bor) akkaunt `access.wait` ("kirish yopilgan") oladi.
- [ ] **Step 3:** `docs/superpowers/specs/2026-12-15-public-access-plans-design.md` sarlavhasidagi **Holat** qatori "amalga oshirilgan" ga o'zgartiriladi.
- [ ] **Step 4: Commit** — `docs(spec): mark public access and plans as implemented`.
