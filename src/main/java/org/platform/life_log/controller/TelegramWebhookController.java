package org.platform.life_log.controller;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.repository.ProcessedUpdateRepository;
import org.platform.life_log.service.telegram.dispatcher.UpdateDispatcher;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.telegram.telegrambots.meta.api.objects.Update;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 17:40
 */
@Slf4j
@RestController
@RequestMapping("/telegram/webhook")
@RequiredArgsConstructor
public class TelegramWebhookController {

    private final AppProp appProp;
    private final JsonMapper jsonMapper;
    private final ProcessedUpdateRepository processedUpdates;
    private final UpdateDispatcher dispatcher;

    @PostMapping
    public ResponseEntity<Void> receive(
            @RequestHeader(value = "X-Telegram-Bot-Api-Secret-Token", required = false) String secret,
            @RequestBody String body) {
        if (!secretMatches(secret)) {
            return ResponseEntity.status(401).build();
        }
        Update update;
        try {
            update = jsonMapper.readValue(body, Update.class);
        } catch (JacksonException e) {
            log.warn("Webhook body is not a valid update");
            return ResponseEntity.badRequest().build();
        }
        if (update.getUpdateId() == null) {
            return ResponseEntity.badRequest().build();
        }
        if (processedUpdates.markIfNew(update.getUpdateId())) {
            dispatcher.dispatch(update);
        } else {
            log.info("Duplicate update skipped. updateId={}", update.getUpdateId());
        }
        return ResponseEntity.ok().build();
    }

    private boolean secretMatches(String secret) {
        String expected = appProp.getTelegram().getWebhookSecret();
        return secret != null && expected != null && !expected.isBlank() && MessageDigest.isEqual(
                secret.getBytes(StandardCharsets.UTF_8),
                expected.getBytes(StandardCharsets.UTF_8));
    }
}
