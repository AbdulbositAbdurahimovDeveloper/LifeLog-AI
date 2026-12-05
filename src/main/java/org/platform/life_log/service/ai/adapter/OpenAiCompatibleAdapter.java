package org.platform.life_log.service.ai.adapter;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeoutException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.exception.AiHttpException;
import org.platform.life_log.payload.ai.AiCall;
import org.platform.life_log.payload.ai.AiCompletion;
import org.platform.life_log.payload.ai.AiTurn;
import org.platform.life_log.payload.ai.ImageInput;
import org.platform.life_log.payload.ai.ModelInfo;
import org.platform.life_log.service.ai.contract.AiAdapter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 17:10
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OpenAiCompatibleAdapter implements AiAdapter {

    // OpenRouter /models javobi 256 KB'dan ancha katta
    private static final int MAX_IN_MEMORY_BYTES = 16 * 1024 * 1024;
    private static final BigDecimal MILLION = BigDecimal.valueOf(1_000_000);
    private static final List<String> NON_CHAT_MARKERS = List.of(
            "embedding",
            "tts",
            "whisper",
            "dall-e",
            "moderation",
            "audio",
            "realtime",
            "transcribe",
            "image");

    private final AppProp appProp;
    private final WebClient.Builder webClientBuilder;
    private final JsonMapper jsonMapper;

    @Override
    public Set<AiProvider> providers() {
        return Set.of(AiProvider.OPENAI, AiProvider.OPENROUTER);
    }

    @Override
    public AiCompletion complete(AiProvider provider, AiCall call) {
        long startedAt = System.nanoTime();
        JsonNode response = post(provider, "/chat/completions", buildBody(provider, call));
        long latencyMs = Duration.ofNanos(System.nanoTime() - startedAt).toMillis();
        JsonNode content = response.path("choices").path(0).path("message").path("content");
        if (!content.isString()) {
            throw new AiHttpException(0, "bad_response", false, "AI response has no content. provider=" + provider);
        }
        JsonNode usage = response.path("usage");
        BigDecimal cost = usage.path("cost").isNumber() ? usage.path("cost").decimalValue() : null;
        return new AiCompletion(
                content.asString(),
                usage.path("prompt_tokens").asInt(0),
                usage.path("completion_tokens").asInt(0),
                cost,
                latencyMs);
    }

    @Override
    public List<ModelInfo> listModels(AiProvider provider) {
        JsonNode response = get(provider, "/models");
        List<ModelInfo> models = new ArrayList<>();
        for (JsonNode item : response.path("data")) {
            ModelInfo model = provider == AiProvider.OPENROUTER ? openRouterModel(item) : openAiModel(item);
            if (model != null) {
                models.add(model);
            }
        }
        return models;
    }

    private ModelInfo openRouterModel(JsonNode item) {
        boolean image = false;
        for (JsonNode modality : item.path("architecture").path("input_modalities")) {
            image |= "image".equals(modality.asString());
        }
        if (!image) {
            return null;
        }
        String id = item.path("id").asString();
        return new ModelInfo(
                id,
                item.path("name").asString(id),
                true,
                perMillion(item.path("pricing").path("prompt")),
                perMillion(item.path("pricing").path("completion")));
    }

    private ModelInfo openAiModel(JsonNode item) {
        String id = item.path("id").asString("");
        if (id.isEmpty() || NON_CHAT_MARKERS.stream().anyMatch(id::contains)) {
            return null;
        }
        return new ModelInfo(id, item.path("name").asString(id), null, null, null);
    }

    // Narx matn ko'rinishida keladi; o'qib bo'lmasa narx noma'lum (null)
    private BigDecimal perMillion(JsonNode price) {
        try {
            return new BigDecimal(price.asString()).multiply(MILLION);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private ObjectNode buildBody(AiProvider provider, AiCall call) {
        ObjectNode body = jsonMapper.createObjectNode();
        body.put("model", call.model());
        ArrayNode messages = body.putArray("messages");
        messages.addObject()
                .put("role", "system")
                .put("content", call.systemPrompt());
        for (AiTurn turn : call.turns()) {
            ObjectNode message = messages.addObject();
            message.put("role", turn.speaker() == AiTurn.Speaker.USER ? "user" : "assistant");
            ArrayNode content = message.putArray("content");
            content.addObject()
                    .put("type", "text")
                    .put("text", turn.text());
            for (ImageInput image : turn.images()) {
                String dataUrl = "data:" + image.mimeType() + ";base64,"
                        + Base64.getEncoder().encodeToString(image.bytes());
                content.addObject()
                        .put("type", "image_url")
                        .putObject("image_url")
                        .put("url", dataUrl);
            }
        }
        if (call.jsonOutput()) {
            body.putObject("response_format").put("type", "json_object");
        }
        // OpenRouter xarajatni faqat shu bayroq bilan qaytaradi
        if (provider == AiProvider.OPENROUTER) {
            body.putObject("usage").put("include", true);
        }
        return body;
    }

    private JsonNode post(AiProvider provider, String path, ObjectNode body) {
        return read(provider, client(provider).post()
                .uri(path)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body.toString()));
    }

    private JsonNode get(AiProvider provider, String path) {
        return read(provider, client(provider).get().uri(path));
    }

    private JsonNode read(AiProvider provider, WebClient.RequestHeadersSpec<?> request) {
        String raw = request.retrieve()
                .bodyToMono(String.class)
                .timeout(appProp.getAi().getTimeout())
                .onErrorMap(e -> toAiException(provider, e))
                .block();
        return jsonMapper.readTree(raw);
    }

    private WebClient client(AiProvider provider) {
        String key = appProp.getAi().keyOf(provider);
        return webClientBuilder.clone()
                .baseUrl(appProp.getAi().baseUrlOf(provider))
                .codecs(codecs -> codecs.defaultCodecs().maxInMemorySize(MAX_IN_MEMORY_BYTES))
                .defaultHeaders(headers -> {
                    if (!key.isBlank()) {
                        headers.set(HttpHeaders.AUTHORIZATION, "Bearer " + key);
                    }
                })
                .build();
    }

    // Xabarga kalit, sarlavha yoki tana qo'yilmaydi: faqat provayder, status va kod
    private AiHttpException toAiException(AiProvider provider, Throwable e) {
        if (e instanceof WebClientResponseException http) {
            int status = http.getStatusCode().value();
            String code = errorCode(http.getResponseBodyAsString(), status);
            log.warn("AI request failed. provider={}, status={}, code={}", provider, status, code);
            return new AiHttpException(status, code, status >= 500,
                    "AI request failed. provider=" + provider + ", status=" + status + ", code=" + code);
        }
        if (e instanceof TimeoutException) {
            return new AiHttpException(0, "timeout", true, "AI request timed out. provider=" + provider);
        }
        if (e instanceof WebClientRequestException) {
            return new AiHttpException(0, "connection", true, "AI connection failed. provider=" + provider);
        }
        return new AiHttpException(0, "unexpected", false, "AI request failed. provider=" + provider);
    }

    private String errorCode(String responseBody, int status) {
        try {
            JsonNode error = jsonMapper.readTree(responseBody).path("error");
            for (String field : List.of("code", "type")) {
                if (error.path(field).isString() && !error.path(field).asString().isBlank()) {
                    return error.path(field).asString();
                }
            }
        } catch (RuntimeException ignored) {
            // javob JSON emas: status kodi yetarli
        }
        return "http_" + status;
    }
}
