package org.platform.life_log.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.platform.life_log.service.storage.contract.AttachmentStorage;
import org.platform.life_log.service.telegram.dispatcher.UpdateRouter;
import org.platform.life_log.support.AbstractIntegrationTest;
import org.platform.life_log.support.FakeTelegramApi;
import org.platform.life_log.utils.Msg;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.User;
import org.telegram.telegrambots.meta.api.objects.chat.Chat;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import tools.jackson.databind.json.JsonMapper;

/**
 * Created by: Abdulbosit
 * DateTime: 12/26/26 20:00
 */
@AutoConfigureMockMvc
class TelegramCodeLoginTest extends AbstractIntegrationTest {

    private static final long ALI = 500;
    private static final long VALI = 600;
    private static final Pattern CODE = Pattern.compile("<code>(\\d{6})</code>");

    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcClient jdbc;
    @Autowired
    JsonMapper json;
    @Autowired
    StringRedisTemplate redis;
    @Autowired
    UpdateRouter router;
    @Autowired
    FakeTelegramApi api;
    @Autowired
    Msg msg;
    @MockitoBean
    AttachmentStorage storage;

    @BeforeEach
    void setUp() {
        jdbc.sql("TRUNCATE app_user CASCADE").update();
        redis.delete(redis.keys("lifelog:*"));
        api.reset();
    }

    @Test
    void newUser_getsCode_andExchangesItForTokensOnce() throws Exception {
        String requestId = openRequest();
        String code = codeFor(ALI, requestId);

        assertThat(texts()).doesNotContain(msg.t("start.welcome"), msg.t("start.menu"));
        assertThat(redis.opsForHash().values(key(requestId))).doesNotContain(code);

        verify(requestId, code)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.data.expiresIn").value(900));
        invalid(verify(requestId, code));
    }

    @Test
    void parallelVerify_givesTokensOnlyOnce() throws Exception {
        String requestId = openRequest();
        String code = codeFor(ALI, requestId);
        List<CompletableFuture<Integer>> calls = IntStream.range(0, 4)
                .mapToObj(i -> CompletableFuture.supplyAsync(() -> {
                    try {
                        return verify(requestId, code).andReturn().getResponse().getStatus();
                    } catch (Exception e) {
                        throw new IllegalStateException(e);
                    }
                }))
                .toList();
        assertThat(calls.stream().map(CompletableFuture::join)).containsExactlyInAnyOrder(200, 400, 400, 400);
    }

    @Test
    void fiveWrongCodes_killTheRequest_andReopeningDoesNotResetThem() throws Exception {
        String requestId = openRequest();
        String first = codeFor(ALI, requestId);
        for (int i = 0; i < 4; i++) {
            invalid(verify(requestId, "x" + i));
        }
        redis.expire(key(requestId), java.time.Duration.ofSeconds(100));
        String second = codeFor(ALI, requestId);
        assertThat(redis.getExpire(key(requestId))).isLessThanOrEqualTo(100);
        if (!first.equals(second)) {
            // eski kod endi ishlamaydi va bu beshinchi xato
            invalid(verify(requestId, first));
        } else {
            invalid(verify(requestId, "x4"));
        }
        invalid(verify(requestId, second));
        assertThat(redis.hasKey(key(requestId))).isFalse();
    }

    @Test
    void unknownExpiredAndUnclaimedRequests_areRejected() throws Exception {
        invalid(verify("no-such-request", "123456"));
        String requestId = openRequest();
        assertThat(redis.getExpire(key(requestId))).isBetween(290L, 300L);
        invalid(verify(requestId, "123456"));

        redis.delete(key(requestId));
        send(ALI, "/start login_" + requestId);
        assertThat(texts()).contains(msg.t("tglogin.expired")).noneMatch(t -> CODE.matcher(t).find());
        invalid(verify(requestId, "123456"));
    }

    @Test
    void anotherPersonOpeningTheLink_getsNoCode() throws Exception {
        String requestId = openRequest();
        String code = codeFor(ALI, requestId);
        api.reset();

        send(VALI, "/start login_" + requestId);
        assertThat(texts()).contains(msg.t("tglogin.expired")).noneMatch(t -> CODE.matcher(t).find());
        verify(requestId, code).andExpect(status().isOk());
    }

    @Test
    void blockedUser_getsNoCode_andCannotVerify() throws Exception {
        String requestId = openRequest();
        String code = codeFor(ALI, requestId);
        jdbc.sql("update app_user set role = 'BLOCKED'").update();
        api.reset();

        send(ALI, "/start login_" + openRequest());
        assertThat(texts()).noneMatch(t -> CODE.matcher(t).find());
        verify(requestId, code)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("ACCOUNT_BLOCKED"));
    }

    @Test
    void plainStart_isUnchanged_andGroupLinkIsIgnored() throws Exception {
        send(ALI, "/start");
        api.reset();
        send(ALI, "/start");
        assertThat(texts()).containsExactly(msg.t("start.welcome"), msg.t("start.menu"));

        String requestId = openRequest();
        api.reset();
        router.handle(update(ALI, "/start login_" + requestId, -100, "group"));
        assertThat(api.sent).isEmpty();
    }

    @Test
    void verify_isRateLimitedPerIp() throws Exception {
        for (int i = 0; i < 30; i++) {
            invalid(verify("no-such-request", "123456"));
        }
        verify("no-such-request", "123456")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error.code").value("RATE_LIMITED"));
    }

    @Test
    void loginCommandCode_worksOnce_andNewOneReplacesTheOld() throws Exception {
        send(ALI, "/login");
        send(ALI, "/login");
        String first = lastCode();
        send(ALI, "/login");
        String second = lastCode();
        var keyboard = (InlineKeyboardMarkup) api.sent.get(api.sent.size() - 1).markup();
        assertThat(keyboard.getKeyboard().get(0).get(0).getCopyText().getText()).isEqualTo(second);

        if (!first.equals(second)) {
            invalid(directLogin(first));
        }
        directLogin(second)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty());
        invalid(directLogin(second));
    }

    private ResultActions directLogin(String code) throws Exception {
        return mvc.perform(post("/api/v1/auth/telegram-code/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("code", code))));
    }

    private String lastCode() {
        Matcher matcher = CODE.matcher(api.sent.get(api.sent.size() - 1).text());
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }

    private String openRequest() throws Exception {
        String body = mvc.perform(post("/api/v1/auth/telegram-code"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.expiresIn").value(300))
                .andReturn().getResponse().getContentAsString();
        var data = json.readTree(body).get("data");
        String requestId = data.get("requestId").asString();
        assertThat(requestId).matches("[A-Za-z0-9_-]{32}");
        assertThat(data.get("botUrl").asString()).isEqualTo("https://t.me/test_bot?start=login_" + requestId);
        return requestId;
    }

    private String codeFor(long telegramId, String requestId) {
        send(telegramId, "/start login_" + requestId);
        Matcher matcher = CODE.matcher(api.sent.get(api.sent.size() - 1).text());
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }

    private List<String> texts() {
        return api.sent.stream().map(FakeTelegramApi.Sent::text).toList();
    }

    private void send(long telegramId, String text) {
        router.handle(update(telegramId, text, telegramId, "private"));
    }

    private static Update update(long telegramId, String text, long chatId, String chatType) {
        Update update = new Update();
        update.setUpdateId(1);
        update.setMessage(Message.builder()
                .messageId(1)
                .from(User.builder().id(telegramId).firstName("Ali").isBot(false).build())
                .chat(Chat.builder().id(chatId).type(chatType).build())
                .text(text)
                .build());
        return update;
    }

    private static String key(String requestId) {
        return "lifelog:tg-login:" + requestId;
    }

    private ResultActions verify(String requestId, String code) throws Exception {
        return mvc.perform(post("/api/v1/auth/telegram-code/verify")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("requestId", requestId, "code", code))));
    }

    private void invalid(ResultActions result) throws Exception {
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VERIFICATION_CODE_INVALID"));
    }
}
