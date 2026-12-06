package org.platform.life_log.service.ai.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.exception.AiHttpException;
import org.platform.life_log.payload.ai.AiCall;
import org.platform.life_log.payload.ai.AiCompletion;
import org.platform.life_log.payload.ai.AiTurn;
import org.platform.life_log.payload.ai.ImageInput;
import org.platform.life_log.payload.ai.ModelInfo;
import org.platform.life_log.support.MockServerSupport;
import org.springframework.web.reactive.function.client.WebClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 17:05
 */
class OpenAiCompatibleAdapterTest {

    private static final String KEY = "sk-test-secret-key";
    private static final String OK_BODY = """
            {"choices":[{"message":{"content":"salom"}}],
             "usage":{"prompt_tokens":11,"completion_tokens":7}}""";

    private MockServerSupport server;
    private OpenAiCompatibleAdapter adapter;

    @BeforeEach
    void setUp() {
        server = new MockServerSupport();
        var appProp = new AppProp();
        appProp.getAi().setOpenaiKey(KEY);
        appProp.getAi().setOpenrouterKey(KEY);
        appProp.getAi().getBaseUrls().put("openai", server.url());
        appProp.getAi().getBaseUrls().put("openrouter", server.url());
        adapter = new OpenAiCompatibleAdapter(appProp, WebClient.builder(), JsonMapper.builder().build());
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    @Test
    void complete_sendsBearer_systemTurn_imageAsDataUrl_jsonFormat() {
        server.enqueueJson(200, OK_BODY);
        var image = new ImageInput(new byte[] {1, 2, 3}, "image/jpeg");
        var turn = new AiTurn(AiTurn.Speaker.USER, "bu nima?", List.of(image));

        var call = new AiCall("gpt-4o", "sen yordamchisan", List.of(turn), true);

        AiCompletion result = adapter.complete(AiProvider.OPENAI, call);

        JsonNode body = server.takeJson();
        assertThat(server.lastPath()).isEqualTo("/chat/completions");
        assertThat(server.lastHeader("Authorization")).isEqualTo("Bearer " + KEY);
        assertThat(body.get("model").asText()).isEqualTo("gpt-4o");
        assertThat(body.get("messages").get(0).get("role").asText()).isEqualTo("system");
        assertThat(body.get("messages").get(1).get("role").asText()).isEqualTo("user");
        assertThat(body.get("messages").get(1).get("content").get(0).get("type").asText()).isEqualTo("text");
        assertThat(body.get("messages").get(1).get("content").get(1).get("image_url").get("url").asText())
                .startsWith("data:image/jpeg;base64,");
        assertThat(body.get("response_format").get("type").asText()).isEqualTo("json_object");
        assertThat(body.has("usage")).isFalse();
        assertThat(result.text()).isEqualTo("salom");
        assertThat(result.inputTokens()).isEqualTo(11);
        assertThat(result.outputTokens()).isEqualTo(7);
        assertThat(result.reportedCostUsd()).isNull();
    }

    @Test
    void openRouter_includesUsageFlag_andReadsReportedCost() {
        server.enqueueJson(200, """
                {"choices":[{"message":{"content":"ok"}}],
                 "usage":{"prompt_tokens":1,"completion_tokens":2,"cost":0.0012}}""");

        var call = new AiCall("m", "s", List.of(textTurn("hi")), false);

        AiCompletion result = adapter.complete(AiProvider.OPENROUTER, call);

        JsonNode body = server.takeJson();
        assertThat(body.get("usage").get("include").asBoolean()).isTrue();
        assertThat(body.has("response_format")).isFalse();
        assertThat(result.reportedCostUsd()).isEqualByComparingTo("0.0012");
    }

    @Test
    void assistantTurn_sentAsAssistantRole() {
        server.enqueueJson(200, OK_BODY);
        var turns = List.of(textTurn("savol"), new AiTurn(AiTurn.Speaker.ASSISTANT, "javob", List.of()));

        adapter.complete(AiProvider.OPENAI, new AiCall("gpt-4o", "s", turns, false));

        JsonNode messages = server.takeJson().get("messages");
        assertThat(messages.get(2).get("role").asText()).isEqualTo("assistant");
        assertThat(messages.get(2).get("content").get(0).get("text").asText()).isEqualTo("javob");
    }

    @Test
    void listModels_openRouter_keepsImageModels_convertsPricePerMillion() {
        server.enqueueJson(200, """
                {"data":[
                 {"id":"a/vision","name":"Vision","architecture":{"input_modalities":["text","image"]},
                  "pricing":{"prompt":"0.0000025","completion":"0.00001"}},
                 {"id":"a/text","name":"Text","architecture":{"input_modalities":["text"]},
                  "pricing":{"prompt":"0.000001","completion":"0.000002"}}]}""");

        List<ModelInfo> models = adapter.listModels(AiProvider.OPENROUTER);

        server.takeJson();
        assertThat(server.lastPath()).isEqualTo("/models");
        assertThat(models).hasSize(1);
        assertThat(models.get(0).id()).isEqualTo("a/vision");
        assertThat(models.get(0).name()).isEqualTo("Vision");
        assertThat(models.get(0).supportsImages()).isTrue();
        assertThat(models.get(0).inputPricePerM()).isEqualByComparingTo("2.5");
        assertThat(models.get(0).outputPricePerM()).isEqualByComparingTo("10");
    }

    @Test
    void listModels_openRouter_readsBodyOver256Kb() {
        var padding = "x".repeat(600_000);
        server.enqueueJson(200, """
                {"data":[{"id":"a/vision","name":"V","description":"%s",
                 "architecture":{"input_modalities":["image"]},"pricing":{"prompt":"0","completion":"0"}}]}"""
                .formatted(padding));

        assertThat(adapter.listModels(AiProvider.OPENROUTER)).extracting(ModelInfo::id).containsExactly("a/vision");
    }

    @Test
    void listModels_openAi_dropsNonChatModels() {
        server.enqueueJson(200, """
                {"data":[{"id":"gpt-4o"},{"id":"text-embedding-3-small"},{"id":"whisper-1"}]}""");

        List<ModelInfo> models = adapter.listModels(AiProvider.OPENAI);

        assertThat(models).extracting(ModelInfo::id).containsExactly("gpt-4o");
        assertThat(models.get(0).name()).isEqualTo("gpt-4o");
        assertThat(models.get(0).supportsImages()).isNull();
        assertThat(models.get(0).inputPricePerM()).isNull();
        assertThat(models.get(0).outputPricePerM()).isNull();
    }

    @Test
    void http500_retryable_http401_notRetryable_noKeyInMessage() {
        server.enqueueJson(500, "{\"error\":{\"message\":\"boom\"}}");
        server.enqueueJson(401, "{\"error\":{\"code\":\"invalid_api_key\",\"message\":\"bad " + KEY + "\"}}");
        var call = new AiCall("gpt-4o", "s", List.of(textTurn("hi")), false);

        assertThatThrownBy(() -> adapter.complete(AiProvider.OPENAI, call))
                .isInstanceOfSatisfying(AiHttpException.class, e -> {
                    assertThat(e.status()).isEqualTo(500);
                    assertThat(e.retryable()).isTrue();
                    assertThat(e.getMessage()).doesNotContain(KEY);
                });
        assertThatThrownBy(() -> adapter.complete(AiProvider.OPENAI, call))
                .isInstanceOfSatisfying(AiHttpException.class, e -> {
                    assertThat(e.status()).isEqualTo(401);
                    assertThat(e.code()).isEqualTo("invalid_api_key");
                    assertThat(e.retryable()).isFalse();
                    assertThat(e.getMessage()).doesNotContain(KEY);
                    assertThat(e.toString()).doesNotContain(KEY);
                });
    }

    @Test
    void malformed200Body_mapsToNonRetryableBadResponse() {
        server.enqueueJson(200, "<html>proxy</html>");
        server.enqueueJson(200, "");
        var call = new AiCall("gpt-4o", "s", List.of(textTurn("hi")), false);

        for (int i = 0; i < 2; i++) {
            assertThatThrownBy(() -> adapter.complete(AiProvider.OPENAI, call))
                    .isInstanceOfSatisfying(AiHttpException.class, e -> {
                        assertThat(e.code()).isEqualTo("bad_response");
                        assertThat(e.retryable()).isFalse();
                        assertThat(e.getMessage()).doesNotContain("proxy");
                    });
        }
    }

    private static AiTurn textTurn(String text) {
        return new AiTurn(AiTurn.Speaker.USER, text, List.of());
    }
}
