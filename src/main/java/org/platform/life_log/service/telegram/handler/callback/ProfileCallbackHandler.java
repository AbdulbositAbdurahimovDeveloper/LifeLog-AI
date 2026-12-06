package org.platform.life_log.service.telegram.handler.callback;

import java.time.DateTimeException;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.ActivityLevel;
import org.platform.life_log.enums.Goal;
import org.platform.life_log.enums.ProfileField;
import org.platform.life_log.enums.Sex;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.contract.ProfileService;
import org.platform.life_log.service.telegram.handler.contract.CallbackHandler;
import org.platform.life_log.service.telegram.mapper.ProfileRenderer;
import org.platform.life_log.service.telegram.session.ProfileFlow;
import org.platform.life_log.service.telegram.util.CallbackData;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/8/26 11:30
 */
@Component
@RequiredArgsConstructor
public class ProfileCallbackHandler implements CallbackHandler {

    private final ProfileService profileService;
    private final ProfileFlow flow;
    private final Msg msg;

    @Override
    public String prefix() {
        return ProfileRenderer.PREFIX;
    }

    @Override
    public String handle(BotContext ctx, CallbackData data) {
        AppUser u = ctx.user();
        long chatId = ctx.chatId();
        long messageId = ctx.callback().getMessage().getMessageId();
        try {
            return switch (data.arg(0)) {
                case ProfileRenderer.SEX -> {
                    profileService.setSex(u, Sex.valueOf(data.arg(1)));
                    flow.saved(
                            u,
                            chatId,
                            messageId,
                            ProfileField.SEX);
                    yield null;
                }
                case ProfileRenderer.ACTIVITY -> {
                    profileService.setActivity(u, ActivityLevel.valueOf(data.arg(1)));
                    flow.saved(
                            u,
                            chatId,
                            messageId,
                            ProfileField.ACTIVITY);
                    yield null;
                }
                case ProfileRenderer.GOAL -> {
                    profileService.setGoal(u, Goal.valueOf(data.arg(1)));
                    flow.saved(
                            u,
                            chatId,
                            messageId,
                            ProfileField.GOAL);
                    yield null;
                }
                case ProfileRenderer.OK -> {
                    flow.finish(
                            u,
                            chatId,
                            messageId,
                            "profile.done");
                    yield null;
                }
                case ProfileRenderer.MANUAL -> {
                    flow.ask(
                            u,
                            chatId,
                            messageId,
                            ProfileField.TARGET);
                    yield null;
                }
                case ProfileRenderer.LATER -> {
                    flow.finish(
                            u,
                            chatId,
                            messageId,
                            "profile.later");
                    yield null;
                }
                case ProfileRenderer.MENU -> {
                    flow.showFields(chatId, messageId);
                    yield null;
                }
                case ProfileRenderer.EDIT -> {
                    flow.edit(
                            u,
                            chatId,
                            messageId,
                            ProfileField.valueOf(data.arg(1)));
                    yield null;
                }
                case ProfileRenderer.AUTO -> {
                    profileService.clearManualTarget(u);
                    flow.showProfile(u, chatId, messageId);
                    yield null;
                }
                case ProfileRenderer.TIMEZONE -> timezone(
                        u,
                        chatId,
                        messageId,
                        data.arg(1));
                case ProfileRenderer.REMINDER -> {
                    profileService.disableReminder(u);
                    flow.showProfile(u, chatId, messageId);
                    yield null;
                }
                default -> null;
            };
        } catch (IllegalArgumentException e) {
            // Eskirgan yoki soxta callback (noma'lum enum qiymati)
            return msg.t("meal.stale");
        }
    }

    private String timezone(
            AppUser u,
            long chatId,
            long messageId,
            String value) {
        if (ProfileRenderer.OTHER.equals(value)) {
            flow.askZoneText(u, chatId, messageId);
            return null;
        }
        try {
            profileService.setTimezone(u, ZoneId.of(value).getId());
        } catch (DateTimeException e) {
            return msg.t("meal.stale");
        }
        flow.saved(
                u,
                chatId,
                messageId,
                ProfileField.TIMEZONE);
        return null;
    }
}
