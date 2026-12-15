package org.platform.life_log.service.telegram.handler.message;

import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.AccessGate;
import org.platform.life_log.utils.Msg;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 12:30
 */
// Tasdiqlash yo'q: bu yerga faqat taqiqlangan (BLOCKED) odamlar keladi
@Component
@RequiredArgsConstructor
public class AccessGateImpl implements AccessGate {

    private static final String NOTICE_KEY = "lifelog:blocked-notice:";
    private static final Duration NOTICE_TTL = Duration.ofHours(1);

    private final StringRedisTemplate redis;
    private final TelegramApi api;
    private final Msg msg;

    @Override
    public void handleBlocked(BotContext ctx) {
        long telegramId = ctx.user().getTelegramId();
        if (Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(NOTICE_KEY + telegramId, "1", NOTICE_TTL))) {
            api.sendMessage(ctx.chatId(), msg.t("access.wait"), null);
        }
    }
}
