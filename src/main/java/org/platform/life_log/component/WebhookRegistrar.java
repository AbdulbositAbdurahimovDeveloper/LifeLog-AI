package org.platform.life_log.component;

import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 17:50
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WebhookRegistrar {

    private final AppProp appProp;
    private final TelegramApi telegramApi;

    @EventListener(ApplicationReadyEvent.class)
    public void register() {
        AppProp.Telegram telegram = appProp.getTelegram();
        if (telegram.getBaseUrl() == null || telegram.getBaseUrl().isBlank()) {
            log.info("Webhook registration skipped, base url is empty");
            return;
        }
        telegramApi.setWebhook(
                telegram.getBaseUrl() + "/telegram/webhook",
                telegram.getWebhookSecret(),
                List.of("message", "callback_query"));
        log.info("Webhook registered");
    }
}
