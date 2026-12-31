package org.platform.life_log.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.Role;
import org.platform.life_log.repository.AppUserRepository;
import org.platform.life_log.service.auth.VerificationMailer;
import org.platform.life_log.service.contract.JwtService;
import org.platform.life_log.service.contract.PlanService;
import org.platform.life_log.service.contract.RefreshTokenService;
import org.platform.life_log.service.storage.contract.AttachmentStorage;
import org.platform.life_log.support.AbstractIntegrationTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

/**
 * Created by: Abdulbosit
 * DateTime: 12/25/26 12:00
 */
@AutoConfigureMockMvc
class PasswordResetTest extends AbstractIntegrationTest {

    private static final String EMAIL = "ali@x.uz";
    private static final String NEW_PASSWORD = "new-password-1";

    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcClient jdbc;
    @Autowired
    JsonMapper json;
    @Autowired
    StringRedisTemplate redis;
    @Autowired
    AppUserRepository users;
    @Autowired
    PlanService plans;
    @Autowired
    RefreshTokenService refreshTokens;
    @Autowired
    PasswordEncoder encoder;
    @Autowired
    JwtService jwt;
    @MockitoBean
    VerificationMailer mailer;
    @MockitoBean
    AttachmentStorage storage;

    AppUser user;

    @BeforeEach
    void setUp() {
        jdbc.sql("TRUNCATE app_user CASCADE").update();
        redis.delete(redis.keys("lifelog:rl:*"));
        // Google bilan kirgan odam kabi: paroli yo'q
        user = new AppUser();
        user.setEmail(EMAIL);
        user.setGoogleId("sub-1");
        user.setRole(Role.USER);
        user.setPlan(plans.free());
        user = users.save(user);
    }

    @Test
    void reset_setsPassword_verifiesEmail_endsSessions_andWorksOnce() throws Exception {
        String oldRefresh = refreshTokens.issue(user, UUID.randomUUID());
        String code = requestCode();

        reset(EMAIL, code, NEW_PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty());

        AppUser saved = users.findByIdOrElseThrow(user.getId());
        assertThat(saved.isEmailVerified()).isTrue();
        assertThat(encoder.matches(NEW_PASSWORD, saved.getPasswordHash())).isTrue();
        send("refresh", Map.of("refreshToken", oldRefresh)).andExpect(status().isUnauthorized());
        send("login", Map.of("email", EMAIL, "password", NEW_PASSWORD)).andExpect(status().isOk());
        invalid(reset(EMAIL, code, "another-password"));
    }

    @Test
    void unknownEmail_getsTheSameAnswer_andNoMail() throws Exception {
        for (String email : new String[]{EMAIL, "nobody@x.uz"}) {
            send("password/forgot", Map.of("email", email))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.expiresIn").value(300))
                    .andExpect(jsonPath("$.data.length()").value(1));
        }
        verify(mailer, after(1000).never()).sendPasswordReset(anyLong(), eq("nobody@x.uz"), anyString());
        invalid(reset("nobody@x.uz", "000000", NEW_PASSWORD));
    }

    @Test
    void fiveWrongAttempts_killTheCode() throws Exception {
        String code = requestCode();
        for (int i = 0; i < 5; i++) {
            invalid(reset(EMAIL, "x" + i, NEW_PASSWORD));
        }
        invalid(reset(EMAIL, code, NEW_PASSWORD));
    }

    @Test
    void expiredAndReplacedCodes_doNotWork() throws Exception {
        String first = requestCode();
        String second = requestCode();
        if (!first.equals(second)) {
            invalid(reset(EMAIL, first, NEW_PASSWORD));
        }
        jdbc.sql("update password_reset set expires_at = now() - interval '1 second'").update();
        invalid(reset(EMAIL, second, NEW_PASSWORD));
    }

    @Test
    void codeStopsWorking_whenTheEmailChanges() throws Exception {
        String code = requestCode();
        jdbc.sql("update app_user set email = 'new@x.uz'").update();
        invalid(reset("new@x.uz", code, NEW_PASSWORD));
    }

    @Test
    void resetCode_andVerificationCode_areNotInterchangeable() throws Exception {
        String resetCode = requestCode();
        send("verify-email", Map.of("email", EMAIL, "code", resetCode))
                .andExpect(jsonPath("$.error.code").value("VERIFICATION_CODE_INVALID"));

        jdbc.sql("delete from password_reset").update();
        send("verify-email/resend", Map.of("email", EMAIL)).andExpect(status().isOk());
        ArgumentCaptor<String> verificationCode = ArgumentCaptor.forClass(String.class);
        verify(mailer).send(anyLong(), eq(EMAIL), verificationCode.capture(), any());
        invalid(reset(EMAIL, verificationCode.getValue(), NEW_PASSWORD));
    }

    @Test
    void blockedAccount_isRejected_andKeepsItsPassword() throws Exception {
        String code = requestCode();
        jdbc.sql("update app_user set role = 'BLOCKED'").update();

        reset(EMAIL, code, NEW_PASSWORD)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("ACCOUNT_BLOCKED"));
        assertThat(users.findByIdOrElseThrow(user.getId()).getPasswordHash()).isNull();
    }

    @Test
    void shortPassword_isRejected() throws Exception {
        reset(EMAIL, "000000", "1234567")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.fieldErrors[0].field").value("newPassword"));
    }

    @Test
    void sendingIsLimitedPerEmail() throws Exception {
        for (int i = 0; i < 5; i++) {
            send("password/forgot", Map.of("email", "nobody@x.uz")).andExpect(status().isOk());
        }
        send("password/forgot", Map.of("email", "NOBODY@x.uz"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error.code").value("RATE_LIMITED"));
    }

    @Test
    void me_tellsWhetherPasswordExists_withoutTheHash() throws Exception {
        user.setEmailVerified(true);
        user = users.save(user);
        me().andExpect(jsonPath("$.data.hasPassword").value(false));

        sendMe("credentials", Map.of("email", EMAIL, "password", "old-password-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verificationRequired").value(false));
        me().andExpect(jsonPath("$.data.hasPassword").value(true))
                .andExpect(jsonPath("$.data.googleLinked").value(true))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist());

        sendMe("credentials", Map.of("email", EMAIL, "password", NEW_PASSWORD))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CREDENTIALS_ALREADY_SET"));
        sendMe("password", Map.of("currentPassword", "wrong-password", "newPassword", NEW_PASSWORD))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("INVALID_CREDENTIALS"));
        sendMe("password", Map.of("currentPassword", "old-password-1", "newPassword", NEW_PASSWORD))
                .andExpect(status().isOk());
        send("login", Map.of("email", EMAIL, "password", NEW_PASSWORD)).andExpect(status().isOk());
    }

    private ResultActions me() throws Exception {
        return mvc.perform(get("/api/v1/me").header("Authorization", "Bearer " + jwt.accessToken(user, null)))
                .andExpect(status().isOk());
    }

    private ResultActions sendMe(String path, Map<String, String> body) throws Exception {
        return mvc.perform(post("/api/v1/me/" + path)
                .header("Authorization", "Bearer " + jwt.accessToken(user, null))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));
    }

    private String requestCode() throws Exception {
        clearInvocations(mailer);
        send("password/forgot", Map.of("email", EMAIL)).andExpect(status().isOk());
        ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
        // xat fonda ketadi
        verify(mailer, timeout(5000)).sendPasswordReset(eq(user.getId()), eq(EMAIL), code.capture());
        return code.getValue();
    }

    private ResultActions reset(String email, String code, String newPassword) throws Exception {
        return send("password/reset", Map.of("email", email, "code", code, "newPassword", newPassword));
    }

    private void invalid(ResultActions result) throws Exception {
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("RESET_CODE_INVALID"));
    }

    private ResultActions send(String path, Map<String, String> body) throws Exception {
        return mvc.perform(post("/api/v1/auth/" + path)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));
    }
}
