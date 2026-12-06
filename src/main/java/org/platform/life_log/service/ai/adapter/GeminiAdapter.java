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
 * DateTime: 12/6/26 19:00
 */
@Component
@RequiredArgsConstructor
public class GeminiAdapter implements AiAdapter {

    private static final String MODEL_PREFIX = "models/";

    private final AppProp appProp;
    private final WebClient.Builder webClientBuilder;
    private final JsonMapper jsonMapper;

    @Override
    public Set<AiProvider> providers() {
        return Set.of(AiProvider.GEMINI);
    }

    @Override
    public AiCompletion complete(AiProvider provider, AiCall call) {
        long startedAt = System.nanoTime();
        JsonNode response = read(provider, client(provider).post()
                .uri("/models/{model}:generateContent", call.model())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(buildBody(call).toString()));
        long latencyMs = Duration.ofNanos(System.nanoTime() - startedAt).toMillis();
        StringBuilder text = new StringBuilder();
        boolean hasText = false;
        // Xavfsizlik bloki (promptFeedback.blockReason) bo'lsa candidates umuman kelmaydi
        for (JsonNode part : response.path("candidates").path(0).path("content").path("parts")) {
            if (part.path("text").isString()) {
                text.append(part.path("text").asString());
                hasText = true;
            }
        }
        if (!hasText) {
            throw new AiHttpException(0, "bad_response", false, "AI response has no text. provider=" + provider);
        }
        JsonNode usage = response.path("usageMetadata");
        // Gemini xarajatni qaytarmaydi
        return new AiCompletion(
                text.toString(),
                usage.path("promptTokenCount").asInt(0),
                usage.path("candidatesTokenCount").asInt(0) + usage.path("thoughtsTokenCount").asInt(0),
                null,
                latencyMs);
    }

    @Override
    public List<ModelInfo> listModels(AiProvider provider) {
        // Sahifa standarti kichik, shuning uchun limit oshiriladi
        JsonNode response = read(provider, client(provider).get().uri("/models?pageSize=1000"));
        List<ModelInfo> models = new ArrayList<>();
        for (JsonNode item : response.path("models")) {
            if (!supportsGenerateContent(item)) {
                continue;
            }
            String id = item.path("name").asString("").replaceFirst("^" + MODEL_PREFIX, "");
            models.add(new ModelInfo(id, item.path("displayName").asString(id), null, null, null));
        }
        return models;
    }

    private boolean supportsGenerateContent(JsonNode item) {
        for (JsonNode method : item.path("supportedGenerationMethods")) {
            if ("generateContent".equals(method.asString())) {
                return true;
            }
        }
        return false;
    }

    private ObjectNode buildBody(AiCall call) {
        ObjectNode body = jsonMapper.createObjectNode();
        if (call.systemPrompt() != null && !call.systemPrompt().isBlank()) {
            body.putObject("systemInstruction")
                    .putArray("parts")
                    .addObject()
                    .put("text", call.systemPrompt());
        }
        ArrayNode contents = body.putArray("contents");
        for (AiTurn turn : call.turns()) {
            ObjectNode content = contents.addObject();
            content.put("role", turn.speaker() == AiTurn.Speaker.USER ? "user" : "model");
            ArrayNode parts = content.putArray("parts");
            for (ImageInput image : turn.images()) {
                parts.addObject()
                        .putObject("inline_data")
                        .put("mime_type", image.mimeType())
                        .put("data", Base64.getEncoder().encodeToString(image.bytes()));
            }
            // Bo'sh text qismni provayder rad etadi (izohsiz rasm)
            if (turn.text() != null && !turn.text().isBlank()) {
                parts.addObject()
                        .put("text", turn.text());
            }
        }
        if (call.jsonOutput()) {
            body.putObject("generationConfig")
                    .put("responseMimeType", "application/json");
        }
        return body;
    }

    private JsonNode read(AiProvider provider, WebClient.RequestHeadersSpec<?> request) {
        return AiHttp.read(provider, request, appProp.getAi().getTimeout(), jsonMapper);
    }

    // Kalit faqat sarlavhada: URL'ga tushsa loglarda ko'rinib qoladi
    private WebClient client(AiProvider provider) {
        return AiHttp.baseClient(webClientBuilder, appProp.getAi().baseUrlOf(provider))
                .defaultHeaders(headers -> headers.set("x-goog-api-key", appProp.getAi().keyOf(provider)))
                .build();
    }
}
