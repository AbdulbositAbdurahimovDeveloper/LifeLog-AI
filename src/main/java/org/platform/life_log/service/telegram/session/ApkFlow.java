package org.platform.life_log.service.telegram.session;

import java.io.IOException;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.exception.TelegramCallException;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.utils.Msg;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Created by: Abdulbosit
 * DateTime: 12/26/26 18:30
 *
 * APK yuborish: har so'rovda GitHub'dagi so'nggi release tekshiriladi. Fayl nomi saqlangani bilan bir xil bo'lsa
 * Telegram'dagi file_id yuboriladi, aks holda APK yuklab olinib Telegram'ga qayta yuklanadi.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ApkFlow {

    // qiymat: "fayl nomi|file_id"
    private static final String KEY = "lifelog:apk";

    private final TelegramApi api;
    private final OkHttpClient httpClient;
    private final JsonMapper jsonMapper;
    private final StringRedisTemplate redis;
    private final AppProp appProp;
    private final Msg msg;

    private record Apk(String name, String url) {}

    public void send(long chatId) {
        String saved = redis.opsForValue().get(KEY);
        String[] cached = saved == null ? null : saved.split("\\|", 2);
        Optional<Apk> latest = latest();
        // GitHub javob bermasa oxirgi saqlangan fayl yuboriladi
        if (cached != null && latest.map(apk -> apk.name().equals(cached[0])).orElse(true)) {
            try {
                api.sendDocument(chatId, cached[1], msg.t("mobile.caption"));
                return;
            } catch (TelegramCallException e) {
                log.warn("Cached APK send failed. error={}", e.getMessage());
            }
        }
        if (latest.isEmpty() || !upload(chatId, latest.get())) {
            api.sendMessage(chatId, msg.t("mobile.apk_failed", appProp.getMobile().getReleasesUrl()), null);
        }
    }

    private boolean upload(long chatId, Apk apk) {
        api.sendMessage(chatId, msg.t("mobile.loading"), null);
        try {
            String fileId = api.uploadDocument(chatId, get(apk.url()), apk.name(), msg.t("mobile.caption"));
            redis.opsForValue().set(KEY, apk.name() + "|" + fileId);
            return true;
        } catch (IOException | TelegramCallException e) {
            log.warn("APK upload failed. name={}, error={}", apk.name(), e.getMessage());
            return false;
        }
    }

    private Optional<Apk> latest() {
        try {
            JsonNode release = jsonMapper.readTree(get(appProp.getMobile().getLatestReleaseApi()));
            for (JsonNode asset : release.path("assets")) {
                String name = asset.path("name").asString("");
                if (name.endsWith(".apk")) {
                    return Optional.of(new Apk(name, asset.path("browser_download_url").asString("")));
                }
            }
            log.warn("No APK in latest release");
        } catch (IOException | RuntimeException e) {
            log.warn("GitHub release check failed. error={}", e.getMessage());
        }
        return Optional.empty();
    }

    private byte[] get(String url) throws IOException {
        Request request = new Request.Builder().url(url).header("User-Agent", "LifeLog-bot").build();
        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("HTTP " + response.code());
            }
            return response.body().bytes();
        }
    }
}
