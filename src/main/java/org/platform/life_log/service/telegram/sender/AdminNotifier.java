package org.platform.life_log.service.telegram.sender;

import java.time.Duration;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.exception.TelegramCallException;
import org.platform.life_log.service.contract.UserService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.utils.Msg;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 12:30
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminNotifier {

    private static final String AI_ERROR_KEY = "lifelog:notify:ai-error";
    private static final Duration AI_ERROR_TTL = Duration.ofSeconds(600);

    private final UserService userService;
    private final TelegramApi api;
    private final StringRedisTemplate redis;
    private final Msg msg;

    public void notifyAdmins(String text, InlineKeyboardMarkup kb) {
        for (AppUser admin : userService.admins()) {
            if (admin.getTelegramId() == null) {
                continue;
            }
            try {
                api.sendMessage(admin.getTelegramId(), text, kb);
            } catch (TelegramCallException e) {
                log.warn(
                        "Admin notification failed. adminTelegramId={}, error={}",
                        admin.getTelegramId(),
                        e.getClass().getSimpleName());
            }
        }
    }

    public void notifyAiErrorThrottled(String errorCode) {
        if (Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(AI_ERROR_KEY, "1", AI_ERROR_TTL))) {
            notifyAdmins(msg.t("admin.ai_error", errorCode), null);
        }
    }
}
