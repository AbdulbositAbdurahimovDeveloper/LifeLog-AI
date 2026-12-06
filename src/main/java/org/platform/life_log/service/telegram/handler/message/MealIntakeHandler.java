package org.platform.life_log.service.telegram.handler.message;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.enums.Role;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.contract.MealIntakeService;
import org.platform.life_log.service.telegram.handler.contract.MessageHandler;
import org.platform.life_log.service.telegram.keyboard.Keyboards;
import org.platform.life_log.service.telegram.session.MediaGroupBuffer;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.api.objects.photo.PhotoSize;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:59
 */
@Component
@RequiredArgsConstructor
public class MealIntakeHandler implements MessageHandler {

    private final MealIntakeService intakeService;
    private final MediaGroupBuffer buffer;
    private final Keyboards keyboards;

    @Override
    public boolean supports(BotContext ctx) {
        Role role = ctx.user().getRole();
        Message message = ctx.message();
        if (message == null || (role != Role.USER && role != Role.ADMIN)) {
            return false;
        }
        String text = ctx.text();
        return message.hasPhoto()
                || (text != null && !text.startsWith("/") && !keyboards.isMenuLabel(text));
    }

    @Override
    public void handle(BotContext ctx) {
        Message message = ctx.message();
        if (!message.hasPhoto()) {
            intakeService.processText(ctx.user(), ctx.chatId(), ctx.text());
            return;
        }
        List<PhotoSize> sizes = message.getPhoto();
        String groupId = message.getMediaGroupId();
        if (groupId == null) {
            intakeService.processPhotos(
                    ctx.user(),
                    ctx.chatId(),
                    null,
                    List.of(sizes),
                    message.getCaption());
        } else {
            buffer.add(ctx.user(), ctx.chatId(), groupId, sizes, message.getCaption());
        }
    }

    @Override
    public int order() {
        return Integer.MAX_VALUE;
    }
}
