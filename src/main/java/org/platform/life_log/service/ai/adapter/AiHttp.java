package org.platform.life_log.service.ai.adapter;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeoutException;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.exception.AiHttpException;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 18:10
 */
// Barcha adapterlar uchun umumiy: HTTP xatolarini va javob tanasini xavfsiz AiHttpException'ga aylantiradi
@Slf4j
final class AiHttp {

    // OpenRouter /models javobi 256 KB'dan ancha katta
    private static final int MAX_IN_MEMORY_BYTES = 16 * 1024 * 1024;

    private AiHttp() {
    }

    // Umumiy sozlama; har bir adapter o'z autentifikatsiya sarlavhalarini qo'shadi
    static WebClient.Builder baseClient(WebClient.Builder builder, String baseUrl) {
        return builder.clone()
                .baseUrl(baseUrl)
                .codecs(codecs -> codecs.defaultCodecs().maxInMemorySize(MAX_IN_MEMORY_BYTES));
    }

    static JsonNode read(AiProvider provider, WebClient.RequestHeadersSpec<?> request, Duration timeout,
                         JsonMapper jsonMapper) {
        String raw = request.retrieve()
                .bodyToMono(String.class)
                .timeout(timeout)
                .onErrorMap(e -> toAiException(provider, e, jsonMapper))
                .block();
        return parse(provider, raw, jsonMapper);
    }

    // Xabarga kalit, sarlavha yoki tana qo'yilmaydi: faqat provayder, status va kod
    static AiHttpException toAiException(AiProvider provider, Throwable e, JsonMapper jsonMapper) {
        if (e instanceof WebClientResponseException http) {
            int status = http.getStatusCode().value();
            String code = errorCode(http.getResponseBodyAsString(), status, jsonMapper);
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

    // 200 bo'lsa ham tana JSON bo'lmasligi mumkin (proksi HTML sahifasi, bo'sh javob)
    static JsonNode parse(AiProvider provider, String raw, JsonMapper jsonMapper) {
        try {
            return jsonMapper.readTree(raw);
        } catch (RuntimeException e) {
            throw new AiHttpException(0, "bad_response", false, "AI response is not valid JSON. provider=" + provider);
        }
    }

    private static String errorCode(String responseBody, int status, JsonMapper jsonMapper) {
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
