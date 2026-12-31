package org.platform.life_log.controller;

import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.Role;
import org.platform.life_log.repository.AppUserRepository;
import org.platform.life_log.service.contract.JwtService;
import org.platform.life_log.service.contract.PlanService;
import org.platform.life_log.service.contract.RefreshTokenService;
import org.platform.life_log.service.storage.contract.AttachmentStorage;
import org.platform.life_log.support.AbstractIntegrationTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Created by: Abdulbosit
 * DateTime: 12/20/26 12:00
 */
@AutoConfigureMockMvc
class AdminUserControllerTest extends AbstractIntegrationTest {

    private static final String BASE = "/api/v1/admin/users";

    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcClient jdbc;
    @Autowired
    AppUserRepository users;
    @Autowired
    JwtService jwt;
    @Autowired
    PlanService plans;
    @Autowired
    RefreshTokenService refreshTokens;
    @MockitoBean
    AttachmentStorage storage;

    AppUser admin;
    AppUser user;

    @BeforeEach
    void setUp() {
        reset(storage);
        jdbc.sql("TRUNCATE app_user CASCADE").update();
        jdbc.sql("TRUNCATE ai_usage_log, admin_audit_log").update();
        admin = save(Role.ADMIN, "admin@x.uz", "Admin", "admin_u");
        user = save(Role.USER, "ali@x.uz", "Ali", "ali_u");
    }

    // --- ruxsat ---

    @Test
    void regularUser_getsForbidden_onEveryEndpoint() throws Exception {
        String id = String.valueOf(user.getId());
        for (MockHttpServletRequestBuilder request : new MockHttpServletRequestBuilder[]{
                get(BASE), get(BASE + "/" + id), patch(BASE + "/" + id), patch(BASE + "/" + id + "/profile"),
                put(BASE + "/" + id + "/block"), post(BASE + "/" + id + "/revoke-sessions"),
                delete(BASE + "/" + id), get(BASE + "/" + id + "/audit")}) {
            mvc.perform(as(user, request).contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
        }
    }

    @Test
    void anonymous_getsUnauthorized() throws Exception {
        mvc.perform(get(BASE + "/" + user.getId())).andExpect(status().isUnauthorized());
    }

    // --- GET /{id} ---

    @Test
    void detail_returnsLinkedProfileUsageAndCounts() throws Exception {
        user.setTelegramId(555L);
        users.save(user);
        jdbc.sql("insert into weight_log (user_id, weight_kg, logged_at, created_at, updated_at) values (:u, 70, now(), now(), now())")
                .param("u", user.getId()).update();

        mvc.perform(as(admin, get(BASE + "/" + user.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.email").value("ali@x.uz"))
                .andExpect(jsonPath("$.data.telegramId").value(555))
                .andExpect(jsonPath("$.data.blocked").value(false))
                .andExpect(jsonPath("$.data.linked.telegram").value(true))
                .andExpect(jsonPath("$.data.linked.telegramId").value(555))
                .andExpect(jsonPath("$.data.linked.google").value(false))
                .andExpect(jsonPath("$.data.linked.hasPassword").value(false))
                .andExpect(jsonPath("$.data.profile.onboardingCompleted").value(false))
                .andExpect(jsonPath("$.data.profile.timezone").value("Asia/Tashkent"))
                .andExpect(jsonPath("$.data.usage.usedToday").value(0))
                .andExpect(jsonPath("$.data.usage.totalRequests").value(0))
                .andExpect(jsonPath("$.data.counts.weightEntries").value(1))
                .andExpect(jsonPath("$.data.counts.meals").value(0));
        // GET profil qatorini yaratmaydi
        assertThat(count("user_profile", user.getId())).isZero();
    }

    @Test
    void detail_unknownUser_is404UserNotFound() throws Exception {
        mvc.perform(as(admin, get(BASE + "/999999")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("USER_NOT_FOUND"));
    }

    // --- PATCH /{id} ---

    @Test
    void update_changesOnlySentFields_normalizesEmail_andAudits() throws Exception {
        mvc.perform(as(admin, patch(BASE + "/" + user.getId())).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"  Vali \",\"email\":\"New@X.uz\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.firstName").value("Vali"))
                .andExpect(jsonPath("$.data.email").value("new@x.uz"))
                .andExpect(jsonPath("$.data.username").value("ali_u"));

        mvc.perform(as(admin, get(BASE + "/" + user.getId() + "/audit")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].action").value("USER_UPDATED"))
                .andExpect(jsonPath("$.data.content[0].adminId").value(admin.getId()))
                .andExpect(jsonPath("$.data.content[0].details.changes.firstName.from").value("Ali"))
                .andExpect(jsonPath("$.data.content[0].details.changes.firstName.to").value("Vali"));
    }

    @Test
    void update_takenEmailOrUsername_is409() throws Exception {
        mvc.perform(as(admin, patch(BASE + "/" + user.getId())).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ADMIN@x.uz\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("EMAIL_TAKEN"));
        mvc.perform(as(admin, patch(BASE + "/" + user.getId())).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ADMIN_U\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("USERNAME_TAKEN"));
    }

    @Test
    void update_invalidValues_are400WithFieldErrors() throws Exception {
        String longName = "a".repeat(101);
        mvc.perform(as(admin, patch(BASE + "/" + user.getId())).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"" + longName + "\",\"email\":\"not-an-email\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.fieldErrors.length()").value(2));
        mvc.perform(as(admin, patch(BASE + "/" + user.getId())).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"   \"}"))
                .andExpect(status().isBadRequest());
    }

    // --- PATCH /{id}/profile ---

    @Test
    void profile_reusesUserLogic_recalculatesTarget_andValidates() throws Exception {
        mvc.perform(as(admin, patch(BASE + "/" + user.getId() + "/profile")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sex\":\"MALE\",\"age\":30,\"heightCm\":178,\"weightKg\":76,"
                                + "\"activity\":\"MODERATE\",\"goal\":\"MAINTAIN\",\"timezone\":\"Asia/Samarkand\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.age").value(30))
                .andExpect(jsonPath("$.data.timezone").value("Asia/Samarkand"))
                .andExpect(jsonPath("$.data.dailyTargetKcal").isNumber());

        mvc.perform(as(admin, patch(BASE + "/" + user.getId() + "/profile")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"age\":3}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));

        mvc.perform(as(admin, get(BASE + "/" + user.getId() + "/audit")))
                .andExpect(jsonPath("$.data.content[0].action").value("PROFILE_UPDATED"))
                .andExpect(jsonPath("$.data.content[0].details.changes.heightCm.to").value(178));
    }

    // --- PUT /{id}/block ---

    @Test
    void block_deniesAccess_revokesSessions_andUnblockRestoresRole() throws Exception {
        String refresh = refreshTokens.issue(user, UUID.randomUUID());
        String token = jwt.accessToken(user, null);

        mvc.perform(as(admin, put(BASE + "/" + user.getId() + "/block")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"blocked\":true,\"reason\":\"spam\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.blocked").value(true))
                .andExpect(jsonPath("$.data.role").value("BLOCKED"))
                .andExpect(jsonPath("$.data.blockedReason").value("spam"))
                .andExpect(jsonPath("$.data.blockedAt").isNotEmpty());

        assertThat(jdbc.sql("select count(*) from refresh_token where user_id = :u and revoked_at is null")
                .param("u", user.getId()).query(Long.class).single()).isZero();
        assertThatThrownBy(() -> refreshTokens.rotate(refresh)).isInstanceOf(RuntimeException.class);
        mvc.perform(get("/api/v1/me/profile").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("ACCOUNT_BLOCKED"));

        mvc.perform(as(admin, put(BASE + "/" + user.getId() + "/block")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"blocked\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.blocked").value(false))
                .andExpect(jsonPath("$.data.role").value("USER"))
                .andExpect(jsonPath("$.data.blockedAt").doesNotExist());
        mvc.perform(get("/api/v1/me/profile").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
    }

    @Test
    void block_restoresPreviousAdminRole() throws Exception {
        AppUser other = save(Role.ADMIN, "admin2@x.uz", "Admin2", "admin2_u");
        mvc.perform(as(admin, put(BASE + "/" + other.getId() + "/block")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"blocked\":true}")).andExpect(status().isOk());
        mvc.perform(as(admin, put(BASE + "/" + other.getId() + "/block")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"blocked\":false}"))
                .andExpect(jsonPath("$.data.role").value("ADMIN"));
    }

    @Test
    void block_selfIsIllegalRoleChange_andReasonIsLimited() throws Exception {
        mvc.perform(as(admin, put(BASE + "/" + admin.getId() + "/block")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"blocked\":true}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("ILLEGAL_ROLE_CHANGE"));
        mvc.perform(as(admin, put(BASE + "/" + user.getId() + "/block")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"blocked\":true,\"reason\":\"" + "x".repeat(501) + "\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(as(admin, put(BASE + "/" + user.getId() + "/block")).contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void roleEndpoint_adminCannotDemoteSelf_andBlockingViaRoleRevokesSessions() throws Exception {
        mvc.perform(as(admin, patch(BASE + "/" + admin.getId() + "/role")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"USER\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("ILLEGAL_ROLE_CHANGE"));

        refreshTokens.issue(user, UUID.randomUUID());
        mvc.perform(as(admin, patch(BASE + "/" + user.getId() + "/role")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"BLOCKED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.blocked").value(true));
        assertThat(jdbc.sql("select count(*) from refresh_token where user_id = :u and revoked_at is null")
                .param("u", user.getId()).query(Long.class).single()).isZero();
    }

    // --- POST /{id}/revoke-sessions ---

    @Test
    void revokeSessions_is204_andRevokesAllTokens() throws Exception {
        refreshTokens.issue(user, UUID.randomUUID());
        refreshTokens.issue(user, UUID.randomUUID());
        mvc.perform(as(admin, post(BASE + "/" + user.getId() + "/revoke-sessions"))).andExpect(status().isNoContent());
        assertThat(jdbc.sql("select count(*) from refresh_token where user_id = :u and revoked_at is null")
                .param("u", user.getId()).query(Long.class).single()).isZero();
        mvc.perform(as(admin, post(BASE + "/999999/revoke-sessions"))).andExpect(status().isNotFound());
    }

    // --- DELETE /{id} ---

    @Test
    void delete_requiresMatchingConfirm() throws Exception {
        mvc.perform(as(admin, delete(BASE + "/" + user.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("CONFIRMATION_REQUIRED"));
        mvc.perform(as(admin, delete(BASE + "/" + user.getId()).param("confirm", "12345")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("CONFIRMATION_REQUIRED"));
        assertThat(users.existsById(user.getId())).isTrue();
    }

    @Test
    void delete_self_is409() throws Exception {
        mvc.perform(as(admin, delete(BASE + "/" + admin.getId()).param("confirm", String.valueOf(admin.getId()))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CANNOT_DELETE_SELF"));
    }

    @Test
    void delete_admin_is409() throws Exception {
        AppUser other = save(Role.ADMIN, "other@x.uz", "Other", "other_u");
        mvc.perform(as(admin, delete(BASE + "/" + other.getId()).param("confirm", String.valueOf(other.getId()))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CANNOT_DELETE_ADMIN"));
        assertThat(users.existsById(other.getId())).isTrue();
    }

    @Test
    void delete_removesEverythingRelated_anonymizesUsage_andRemovesFiles() throws Exception {
        long id = user.getId();
        refreshTokens.issue(user, UUID.randomUUID());
        jdbc.sql("insert into user_profile (user_id, target_manual, onboarding_completed, created_at, updated_at) values (:u, false, true, now(), now())")
                .param("u", id).update();
        jdbc.sql("insert into weight_log (user_id, weight_kg, logged_at, created_at, updated_at) values (:u, 70, now(), now(), now())")
                .param("u", id).update();
        long meal = jdbc.sql("""
                insert into meal (user_id, status, meal_type, input_type, eaten_at, local_date, created_at, updated_at)
                values (:u, 'SAVED', 'LUNCH', 'PHOTO', now(), current_date, now(), now()) returning id
                """).param("u", id).query(Long.class).single();
        jdbc.sql("""
                insert into meal_item (meal_id, position, name, canonical_name, grams, grams_source, kcal_per100, protein_per100,
                    fat_per100, carbs_per100, identification_confidence, portion_confidence, created_at, updated_at)
                values (:m, 1, 'Osh', 'osh', 200, 'AI', 100, 5, 5, 20, 90, 80, now(), now())
                """).param("m", meal).update();
        long attachment = jdbc.sql("""
                insert into attachment (kind, s3_key, uploaded_by, created_at, updated_at)
                values ('PHOTO', 'users-1-photo.jpg', :u, now(), now()) returning id
                """).param("u", id).query(Long.class).single();
        jdbc.sql("insert into meal_attachment (meal_id, attachment_id, position) values (:m, :a, 1)")
                .param("m", meal).param("a", attachment).update();
        jdbc.sql("""
                insert into ai_usage_log (user_id, provider, model, purpose, input_tokens, output_tokens, cost_usd, latency_ms,
                    success, meal_id, created_at, updated_at)
                values (:u, 'OPENAI', 'gpt', 'ANALYZE', 10, 5, 0.01, 100, true, :m, now(), now())
                """).param("u", id).param("m", meal).update();

        mvc.perform(as(admin, delete(BASE + "/" + id).param("confirm", String.valueOf(id))))
                .andExpect(status().isNoContent());

        assertThat(users.existsById(id)).isFalse();
        for (String table : new String[]{"user_profile", "weight_log", "meal", "refresh_token"}) {
            assertThat(count(table, id)).as(table).isZero();
        }
        assertThat(jdbc.sql("select count(*) from attachment").query(Long.class).single()).isZero();
        assertThat(jdbc.sql("select count(*) from meal_attachment").query(Long.class).single()).isZero();
        assertThat(jdbc.sql("select count(*) from meal_item").query(Long.class).single()).isZero();
        // hisob-kitob yozuvi qoladi, odamsiz
        assertThat(jdbc.sql("select count(*) from ai_usage_log where user_id is null and meal_id is null").query(Long.class).single())
                .isEqualTo(1);
        verify(storage, times(1)).delete("users-1-photo.jpg");
        // jurnal: nishon NULL, id details'da
        assertThat(jdbc.sql("select count(*) from admin_audit_log where action = 'USER_DELETED' and target_user_id is null"
                + " and (details->>'userId')::bigint = :u").param("u", id).query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void delete_storageFailure_doesNotFailTheDeletion() throws Exception {
        long id = user.getId();
        jdbc.sql("insert into attachment (kind, s3_key, uploaded_by, created_at, updated_at) values ('PHOTO', 'k.jpg', :u, now(), now())")
                .param("u", id).update();
        org.mockito.Mockito.doThrow(new RuntimeException("r2 down")).when(storage).delete(anyString());

        mvc.perform(as(admin, delete(BASE + "/" + id).param("confirm", String.valueOf(id)))).andExpect(status().isNoContent());
        assertThat(users.existsById(id)).isFalse();
    }

    @Test
    void delete_demotedAdminThatTouchedAiSettings_isDeletable() throws Exception {
        AppUser other = save(Role.ADMIN, "admin3@x.uz", "Admin3", "admin3_u");
        jdbc.sql("update ai_settings set updated_by = :u").param("u", other.getId()).update();
        mvc.perform(as(admin, patch(BASE + "/" + other.getId() + "/role")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"USER\"}")).andExpect(status().isOk());
        mvc.perform(as(admin, delete(BASE + "/" + other.getId()).param("confirm", String.valueOf(other.getId()))))
                .andExpect(status().isNoContent());
    }

    // --- GET (ro'yxat) ---

    @Test
    void list_enrichesRows_filtersAndSorts() throws Exception {
        AppUser blocked = save(Role.BLOCKED, "b@x.uz", "Bobur", "bobur_u");
        blocked.setTelegramId(777L);
        users.save(blocked);

        mvc.perform(as(admin, get(BASE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(3))
                .andExpect(jsonPath("$.data.content[0].blocked").exists())
                .andExpect(jsonPath("$.data.content[0].linked.hasPassword").exists())
                .andExpect(jsonPath("$.data.content[0].usedToday").value(0));
        mvc.perform(as(admin, get(BASE).param("query", "ALI")))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value(user.getId()));
        mvc.perform(as(admin, get(BASE).param("query", "777")))
                .andExpect(jsonPath("$.data.content[0].id").value(blocked.getId()));
        mvc.perform(as(admin, get(BASE).param("query", "%")))
                .andExpect(jsonPath("$.data.totalElements").value(0));
        mvc.perform(as(admin, get(BASE).param("blocked", "true")))
                .andExpect(jsonPath("$.data.totalElements").value(1));
        mvc.perform(as(admin, get(BASE).param("role", "ADMIN").param("plan", "free")))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value(admin.getId()));
        mvc.perform(as(admin, get(BASE).param("sort", "name,asc")))
                .andExpect(jsonPath("$.data.content[0].firstName").value("Admin"))
                .andExpect(jsonPath("$.data.content[2].firstName").value("Bobur"));
        mvc.perform(as(admin, get(BASE).param("sort", "bogus,asc")))
                .andExpect(status().isBadRequest());
        mvc.perform(as(admin, get(BASE).param("size", "101")))
                .andExpect(status().isBadRequest());
    }

    // --- audit ---

    @Test
    void audit_isNewestFirst_andRecordsLimitPlanAndRole() throws Exception {
        mvc.perform(as(admin, put(BASE + "/" + user.getId() + "/limit")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"limit\":500}")).andExpect(status().isOk());
        mvc.perform(as(admin, patch(BASE + "/" + user.getId() + "/role")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"ADMIN\"}")).andExpect(status().isOk());

        mvc.perform(as(admin, get(BASE + "/" + user.getId() + "/audit")))
                .andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.content[0].action").value("ROLE_CHANGED"))
                .andExpect(jsonPath("$.data.content[0].details.to").value("ADMIN"))
                .andExpect(jsonPath("$.data.content[1].action").value("LIMIT_CHANGED"))
                .andExpect(jsonPath("$.data.content[1].details.to").value(500));
        mvc.perform(as(admin, get(BASE + "/999999/audit"))).andExpect(status().isNotFound());
    }

    // --- yordamchilar ---

    private MockHttpServletRequestBuilder as(AppUser who, MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer " + jwt.accessToken(who, null));
    }

    private AppUser save(Role role, String email, String firstName, String username) {
        AppUser u = new AppUser();
        u.setRole(role);
        u.setEmail(email);
        u.setFirstName(firstName);
        u.setUsername(username);
        u.setPlan(plans.free());
        return users.saveAndFlush(u);
    }

    private long count(String table, long userId) {
        String column = table.equals("meal") || table.equals("weight_log") || table.equals("refresh_token") || table.equals("user_profile")
                ? "user_id" : "id";
        return jdbc.sql("select count(*) from " + table + " where " + column + " = :u").param("u", userId).query(Long.class).single();
    }
}
