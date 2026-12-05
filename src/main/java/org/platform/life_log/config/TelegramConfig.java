package org.platform.life_log.config;

import java.net.URI;
import java.time.Duration;
import okhttp3.OkHttpClient;
import org.platform.life_log.config.properties.AppProp;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.meta.TelegramUrl;
import org.telegram.telegrambots.meta.generics.TelegramClient;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 16:22
 */
@Configuration
public class TelegramConfig {

    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    @Bean
    public OkHttpClient okHttpClient() {
        return new OkHttpClient.Builder()
                .connectTimeout(TIMEOUT)
                .readTimeout(TIMEOUT)
                .writeTimeout(TIMEOUT)
                .build();
    }

    @Bean
    public TelegramClient telegramClient(AppProp appProp, OkHttpClient httpClient) {
        AppProp.Telegram telegram = appProp.getTelegram();
        URI uri = URI.create(telegram.getApiUrl());
        TelegramUrl url = TelegramUrl.builder()
                .schema(uri.getScheme())
                .host(uri.getHost())
                .port(uri.getPort() == -1 ? ("https".equals(uri.getScheme()) ? 443 : 80) : uri.getPort())
                .build();
        return new OkHttpTelegramClient(httpClient, telegram.getBotToken(), url);
    }
}
