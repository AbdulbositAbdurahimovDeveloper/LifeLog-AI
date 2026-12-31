package org.platform.life_log.service.push;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.auth.oauth2.ServiceAccountCredentials;
import jakarta.annotation.PostConstruct;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.entity.Notification;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

/**
 * Firebase Cloud Messaging (HTTP v1): bitta xabarni bitta qurilmaga yuboradi. Kalit berilmagan yoki buzuq bo'lsa
 * push o'chiq turadi, ilova ishlayveradi. Kalit va qurilma tokeni logga yozilmaydi.
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/31/26 18:22
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FcmClient {

    private static final String SCOPE = "https://www.googleapis.com/auth/firebase.messaging";
    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    // o'chiq turgan qurilma kechki eslatmani ertalab olmasin
    private static final long TTL_SECONDS = Duration.ofHours(3).toSeconds();

    public enum Result {
        SENT,
        DEAD, // qurilma bildirishnomani o'chirgan yoki ilovani olib tashlagan: tokenni o'chirish kerak
        FAILED
    }

    private final AppProp appProp;
    private final WebClient.Builder webClientBuilder;

    private GoogleCredentials credentials;
    private String projectId;
    private WebClient client;

    @PostConstruct
    void init() {
        String key = appProp.getFirebase().getServiceAccount();
        if (key == null || key.isBlank()) {
            log.info("Push is off: FIREBASE_SERVICE_ACCOUNT is empty");
            return;
        }
        try {
            ServiceAccountCredentials account = ServiceAccountCredentials.fromStream(
                    new ByteArrayInputStream(Base64.getDecoder().decode(key.trim())));
            projectId = account.getProjectId();
            credentials = account.createScoped(SCOPE);
            client = webClientBuilder.clone().baseUrl(appProp.getFirebase().getApiUrl()).build();
            log.info("Push is on. projectId={}", projectId);
        } catch (IOException | RuntimeException e) {
            // xato matnida kalitning bir qismi bo'lishi mumkin
            log.error("Push is off: FIREBASE_SERVICE_ACCOUNT is invalid. error={}", e.getClass().getSimpleName());
        }
    }

    public boolean isConfigured() {
        return client != null;
    }

    public Result send(String token, Notification n) {
        try {
            credentials.refreshIfExpired();
            client.post()
                    .uri("/v1/projects/{project}/messages:send", projectId)
                    .headers(h -> h.setBearerAuth(credentials.getAccessToken().getTokenValue()))
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(Map.of("message", message(token, n)))
                    .retrieve()
                    .toBodilessEntity()
                    .timeout(TIMEOUT)
                    .block();
            return Result.SENT;
        } catch (WebClientResponseException e) {
            String body = e.getResponseBodyAsString();
            // INVALID_ARGUMENT bu yerda yo'q: xato tokenda emas, xabarda ham bo'lishi mumkin
            if (body.contains("UNREGISTERED") || body.contains("SENDER_ID_MISMATCH")) {
                return Result.DEAD;
            }
            log.warn("Push failed. notificationId={}, status={}", n.getId(), e.getStatusCode().value());
            return Result.FAILED;
        } catch (IOException | RuntimeException e) {
            log.warn("Push failed. notificationId={}, error={}", n.getId(), e.getClass().getSimpleName());
            return Result.FAILED;
        }
    }

    private Map<String, Object> message(String token, Notification n) {
        Map<String, String> data = new HashMap<>();
        data.put("id", String.valueOf(n.getId()));
        data.put("type", n.getType().name());
        Map<String, Object> webpush = new HashMap<>();
        webpush.put("headers", Map.of("TTL", String.valueOf(TTL_SECONDS)));
        if (n.getLink() != null) {
            data.put("link", n.getLink());
            String url = appProp.getWeb().getAppUrl() + n.getLink();
            // Firebase faqat https havolani qabul qiladi (lokal http manzilda butun xabar rad etilardi)
            if (url.startsWith("https://")) {
                webpush.put("fcm_options", Map.of("link", url));
            }
        }
        return Map.of(
                "token", token,
                "notification", Map.of("title", n.getTitle(), "body", n.getBody()),
                "data", data,
                "webpush", webpush,
                "android", Map.of("ttl", TTL_SECONDS + "s"));
    }
}
