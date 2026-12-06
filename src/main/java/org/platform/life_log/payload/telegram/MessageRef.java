package org.platform.life_log.payload.telegram;

import org.telegram.telegrambots.meta.api.objects.message.Message;

/**
 * Created by: Abdulbosit
 * DateTime: 12/12/26 14:00
 *
 * Tugma bosilgan xabar: tahrirlash uchun id va u rasmlimi (rasmli xabar matn sifatida tahrirlanmaydi).
 * messageId bo'lmasa, javob yangi xabar bo'lib yuboriladi.
 */
public record MessageRef(Long messageId, boolean photo) {

    public static final MessageRef NONE = new MessageRef(null, false);

    public static MessageRef of(BotContext ctx) {
        var message = ctx.callback().getMessage();
        return new MessageRef(
                (long) message.getMessageId(),
                message instanceof Message m && m.hasPhoto());
    }
}
