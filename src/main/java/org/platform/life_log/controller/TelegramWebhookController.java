package org.platform.life_log.controller;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.repository.ProcessedUpdateRepository;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.dispatcher.UpdateDispatcher;
import org.platform.life_log.utils.Msg;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.telegram.telegrambots.meta.api.objects.Update;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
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
    private final TelegramApi telegramApi;
    private final Msg msg;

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

    /** Eski bot: har qanday xabar yoki tugmaga yangi bot havolasi. Xabar webhook javobida ketadi, eski token kerak emas. */
    @PostMapping("/old")
    public ResponseEntity<Map<String, Object>> receiveOld(
            @RequestHeader(value = "X-Telegram-Bot-Api-Secret-Token", required = false) String secret,
            @RequestBody String body) {
        if (!secretMatches(secret)) {
            return ResponseEntity.status(401).build();
        }
        JsonNode update = jsonMapper.readTree(body);
        JsonNode message = update.has("callback_query")
                ? update.path("callback_query").path("message")
                : update.path("message");
        JsonNode chatId = message.path("chat").path("id");
        if (chatId.isMissingNode()) {
            return ResponseEntity.ok().build();
        }
        String url = "https://t.me/" + telegramApi.botUsername();
        return ResponseEntity.ok(Map.of(
                "method", "sendMessage",
                "chat_id", chatId.asLong(),
                "text", msg.t("oldbot.moved"),
                "parse_mode", "HTML",
                "reply_markup", Map.of("inline_keyboard",
                        List.of(List.of(Map.of("text", msg.t("oldbot.btn"), "url", url))))));
    }

    private boolean secretMatches(String secret) {
        String expected = appProp.getTelegram().getWebhookSecret();
        return secret != null && expected != null && !expected.isBlank() && MessageDigest.isEqual(
                secret.getBytes(StandardCharsets.UTF_8),
                expected.getBytes(StandardCharsets.UTF_8));
    }
}
