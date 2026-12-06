package org.platform.life_log.service.ai.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
 * DateTime: 12/6/26 18:40
 */
class AnthropicAdapterTest {

    private static final String KEY = "sk-ant-test-secret-key";
    private static final String OK_BODY = """
            {"content":[{"type":"text","text":"salom"}],
             "usage":{"input_tokens":11,"output_tokens":7}}""";

    private MockServerSupport server;
    private AnthropicAdapter adapter;

    @BeforeEach
    void setUp() {
        server = new MockServerSupport();
        var appProp = new AppProp();
        appProp.getAi().setAnthropicKey(KEY);
        appProp.getAi().getBaseUrls().put("anthropic", server.url());
        adapter = new AnthropicAdapter(appProp, WebClient.builder(), JsonMapper.builder().build());
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    @Test
    void complete_sendsHeaders_systemField_base64ImageBlock() {
        server.enqueueJson(200, OK_BODY);
        var image = new ImageInput(new byte[] {1, 2, 3}, "image/jpeg");
        var turn = new AiTurn(AiTurn.Speaker.USER, "bu nima?", List.of(image));

        adapter.complete(AiProvider.ANTHROPIC, new AiCall("claude-x", "sen yordamchisan", List.of(turn), true));

        JsonNode body = server.takeJson();
        assertThat(server.lastPath()).isEqualTo("/messages");
        assertThat(server.lastHeader("x-api-key")).isEqualTo(KEY);
        assertThat(server.lastHeader("anthropic-version")).isEqualTo("2023-06-01");
        assertThat(body.get("model").asText()).isEqualTo("claude-x");
        assertThat(body.get("max_tokens").asInt()).isEqualTo(2048);
        assertThat(body.get("system").asText()).isEqualTo("sen yordamchisan");
        assertThat(body.has("response_format")).isFalse();
        JsonNode message = body.get("messages").get(0);
        assertThat(message.get("role").asText()).isEqualTo("user");
        JsonNode imageBlock = message.get("content").get(0);
        assertThat(imageBlock.get("type").asText()).isEqualTo("image");
        assertThat(imageBlock.get("source").get("type").asText()).isEqualTo("base64");
        assertThat(imageBlock.get("source").get("media_type").asText()).isEqualTo("image/jpeg");
        assertThat(imageBlock.get("source").get("data").asText()).isEqualTo("AQID");
        assertThat(message.get("content").get(1).get("type").asText()).isEqualTo("text");
        assertThat(message.get("content").get(1).get("text").asText()).isEqualTo("bu nima?");
    }

    @Test
    void imageOnlyTurn_sendsNoEmptyTextBlock() {
        server.enqueueJson(200, OK_BODY);
        var image = new ImageInput(new byte[] {1, 2, 3}, "image/png");
        var turns = List.of(
                new AiTurn(AiTurn.Speaker.USER, "", List.of(image)),
                new AiTurn(AiTurn.Speaker.USER, null, List.of(image)));

        adapter.complete(AiProvider.ANTHROPIC, new AiCall("claude-x", "s", turns, false));

        JsonNode messages = server.takeJson().get("messages");
        for (int i = 0; i < 2; i++) {
            JsonNode content = messages.get(i).get("content");
            assertThat(content).hasSize(1);
            assertThat(content.get(0).get("type").asText()).isEqualTo("image");
        }
    }

    @Test
    void complete_joinsTextBlocks_readsUsage() {
        server.enqueueJson(200, """
                {"content":[{"type":"text","text":"bir "},{"type":"tool_use","id":"x"},
                            {"type":"text","text":"ikki"}],
                 "usage":{"input_tokens":11,"output_tokens":7}}""");
        var turns = List.of(textTurn("savol"), new AiTurn(AiTurn.Speaker.ASSISTANT, "javob", List.of()));

        AiCompletion result = adapter.complete(AiProvider.ANTHROPIC, new AiCall("claude-x", "s", turns, false));

        assertThat(server.takeJson().get("messages").get(1).get("role").asText()).isEqualTo("assistant");
        assertThat(result.text()).isEqualTo("bir ikki");
        assertThat(result.inputTokens()).isEqualTo(11);
        assertThat(result.outputTokens()).isEqualTo(7);
        assertThat(result.reportedCostUsd()).isNull();
    }

    @Test
    void listModels_mapsDisplayName() {
        server.enqueueJson(200, """
                {"data":[{"id":"claude-x","display_name":"Claude X","type":"model"}]}""");

        List<ModelInfo> models = adapter.listModels(AiProvider.ANTHROPIC);

        server.takeJson();
        assertThat(server.lastPath()).isEqualTo("/models");
        assertThat(server.lastQuery()).isEqualTo("limit=1000");
        assertThat(models).hasSize(1);
        assertThat(models.get(0).id()).isEqualTo("claude-x");
        assertThat(models.get(0).name()).isEqualTo("Claude X");
        assertThat(models.get(0).supportsImages()).isNull();
        assertThat(models.get(0).inputPricePerM()).isNull();
        assertThat(models.get(0).outputPricePerM()).isNull();
    }

    @Test
    void status529_isRetryable() {
        server.enqueueJson(529, "{\"error\":{\"type\":\"overloaded_error\",\"message\":\"" + KEY + "\"}}");
        var call = new AiCall("claude-x", "s", List.of(textTurn("hi")), false);

        assertThatThrownBy(() -> adapter.complete(AiProvider.ANTHROPIC, call))
                .isInstanceOfSatisfying(AiHttpException.class, e -> {
                    assertThat(e.status()).isEqualTo(529);
                    assertThat(e.retryable()).isTrue();
                    assertThat(e.getMessage()).doesNotContain(KEY);
                    assertThat(e.toString()).doesNotContain(KEY);
                });
    }

    @Test
    void noTextBlocks_mapsToNonRetryableBadResponse() {
        server.enqueueJson(200, "{\"content\":[],\"usage\":{\"input_tokens\":1,\"output_tokens\":0}}");
        var call = new AiCall("claude-x", "s", List.of(textTurn("hi")), false);

        assertThatThrownBy(() -> adapter.complete(AiProvider.ANTHROPIC, call))
                .isInstanceOfSatisfying(AiHttpException.class, e -> {
                    assertThat(e.code()).isEqualTo("bad_response");
                    assertThat(e.retryable()).isFalse();
                });
    }

    private static AiTurn textTurn(String text) {
        return new AiTurn(AiTurn.Speaker.USER, text, List.of());
    }
}
