package org.platform.life_log.service.telegram.handler.message;

import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.callback.AccessCallbackHandler;
import org.platform.life_log.service.telegram.handler.contract.AccessGate;
import org.platform.life_log.service.telegram.sender.AdminNotifier;
import org.platform.life_log.service.telegram.util.ButtonStyle;
import org.platform.life_log.service.telegram.util.CallbackData;
import org.platform.life_log.utils.Msg;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 12:30
 */
@Component
@RequiredArgsConstructor
public class AccessGateImpl implements AccessGate {

    private static final String REQUEST_KEY = "lifelog:access-request:";
    private static final String NOTICE_KEY = "lifelog:blocked-notice:";
    private static final Duration NOTICE_TTL = Duration.ofHours(1);

    private final StringRedisTemplate redis;
    private final TelegramApi api;
    private final AdminNotifier adminNotifier;
    private final Msg msg;

    @Override
    public void handleBlocked(BotContext ctx) {
        AppUser user = ctx.user();
        long telegramId = user.getTelegramId();
        // Yangi so'rov: qaror qilinmagan, /start va kalit birinchi marta qo'yilmoqda
        if (user.getAccessDecidedAt() == null && ctx.isCommand("start")
                && Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(REQUEST_KEY + telegramId, "1"))) {
            adminNotifier.notifyAdmins(requestText(user), approveRejectButtons(user.getId()));
        }
        if (Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(NOTICE_KEY + telegramId, "1", NOTICE_TTL))) {
            api.sendMessage(ctx.chatId(), msg.t("access.wait"), null);
        }
    }

    private String requestText(AppUser user) {
        String name = ((user.getFirstName() == null ? "" : user.getFirstName()) + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();
        String username = user.getUsername() == null ? "—" : "@" + user.getUsername();
        return msg.t("access.request", name, username, String.valueOf(user.getTelegramId()));
    }

    private InlineKeyboardMarkup approveRejectButtons(long userId) {
        return InlineKeyboardMarkup.builder()
                .keyboardRow(new InlineKeyboardRow(
                        ButtonStyle.success(button("access.btn.approve", AccessCallbackHandler.APPROVE, userId)),
                        ButtonStyle.danger(button("access.btn.reject", AccessCallbackHandler.REJECT, userId))))
                .build();
    }

    private InlineKeyboardButton button(String labelKey, String decision, long userId) {
        return InlineKeyboardButton.builder()
                .text(msg.t(labelKey))
                .callbackData(CallbackData.of(AccessCallbackHandler.PREFIX, decision, userId).encode())
                .build();
    }
}
