package org.platform.life_log.service.ai.adapter;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.exception.AiHttpException;
import org.platform.life_log.payload.ai.AiCall;
import org.platform.life_log.payload.ai.AiCompletion;
import org.platform.life_log.payload.ai.AiTurn;
import org.platform.life_log.payload.ai.ImageInput;
import org.platform.life_log.payload.ai.ModelInfo;
import org.platform.life_log.service.ai.contract.AiAdapter;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 18:35
 */
@Component
@RequiredArgsConstructor
public class AnthropicAdapter implements AiAdapter {

    private static final int MAX_IN_MEMORY_BYTES = 16 * 1024 * 1024;
    private static final int MAX_TOKENS = 2048;
    private static final String API_VERSION = "2023-06-01";

    private final AppProp appProp;
    private final WebClient.Builder webClientBuilder;
    private final JsonMapper jsonMapper;

    @Override
    public Set<AiProvider> providers() {
        return Set.of(AiProvider.ANTHROPIC);
    }

    @Override
    public AiCompletion complete(AiProvider provider, AiCall call) {
        long startedAt = System.nanoTime();
        JsonNode response = read(provider, client(provider).post()
                .uri("/messages")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(buildBody(call).toString()));
        long latencyMs = Duration.ofNanos(System.nanoTime() - startedAt).toMillis();
        StringBuilder text = new StringBuilder();
        boolean hasText = false;
        for (JsonNode block : response.path("content")) {
            if ("text".equals(block.path("type").asString())) {
                text.append(block.path("text").asString(""));
                hasText = true;
            }
        }
        if (!hasText) {
            throw new AiHttpException(0, "bad_response", false, "AI response has no text. provider=" + provider);
        }
        JsonNode usage = response.path("usage");
        // Anthropic xarajatni qaytarmaydi
        return new AiCompletion(
                text.toString(),
                usage.path("input_tokens").asInt(0),
                usage.path("output_tokens").asInt(0),
                null,
                latencyMs);
    }

    @Override
    public List<ModelInfo> listModels(AiProvider provider) {
        // Sahifa standarti 20 ta, shuning uchun limit oshiriladi
        JsonNode response = read(provider, client(provider).get().uri("/models?limit=1000"));
        List<ModelInfo> models = new ArrayList<>();
        for (JsonNode item : response.path("data")) {
            String id = item.path("id").asString();
            models.add(new ModelInfo(id, item.path("display_name").asString(id), null, null, null));
        }
        return models;
    }

    // jsonOutput e'tiborsiz: Anthropic'da JSON rejimi yo'q, prompt orqali so'raladi
    private ObjectNode buildBody(AiCall call) {
        ObjectNode body = jsonMapper.createObjectNode();
        body.put("model", call.model());
        body.put("max_tokens", MAX_TOKENS);
        body.put("system", call.systemPrompt());
        ArrayNode messages = body.putArray("messages");
        for (AiTurn turn : call.turns()) {
            ObjectNode message = messages.addObject();
            message.put("role", turn.speaker() == AiTurn.Speaker.USER ? "user" : "assistant");
            ArrayNode content = message.putArray("content");
            for (ImageInput image : turn.images()) {
                ObjectNode source = content.addObject()
                        .put("type", "image")
                        .putObject("source");
                source.put("type", "base64")
                        .put("media_type", image.mimeType())
                        .put("data", Base64.getEncoder().encodeToString(image.bytes()));
            }
            // Anthropic bo'sh text blokni 400 bilan rad etadi (izohsiz rasm)
            if (turn.text() != null && !turn.text().isBlank()) {
                content.addObject()
                        .put("type", "text")
                        .put("text", turn.text());
            }
        }
        return body;
    }

    private JsonNode read(AiProvider provider, WebClient.RequestHeadersSpec<?> request) {
        String raw = request.retrieve()
                .bodyToMono(String.class)
                .timeout(appProp.getAi().getTimeout())
                .onErrorMap(e -> AiHttp.toAiException(provider, e, jsonMapper))
                .block();
        return AiHttp.parse(provider, raw, jsonMapper);
    }

    private WebClient client(AiProvider provider) {
        return webClientBuilder.clone()
                .baseUrl(appProp.getAi().baseUrlOf(provider))
                .codecs(codecs -> codecs.defaultCodecs().maxInMemorySize(MAX_IN_MEMORY_BYTES))
                .defaultHeaders(headers -> {
                    headers.set("x-api-key", appProp.getAi().keyOf(provider));
                    headers.set("anthropic-version", API_VERSION);
                })
                .build();
    }
}
