package org.platform.life_log.service.telegram.handler.callback;

import lombok.RequiredArgsConstructor;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.CallbackHandler;
import org.platform.life_log.service.telegram.keyboard.Keyboards;
import org.platform.life_log.service.telegram.session.ApkFlow;
import org.platform.life_log.service.telegram.util.CallbackData;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/26/26 18:30
 *
 * "Mobil ilova" bo'limi: Android / iPhone tanlovi va APK so'rovi.
 */
@Component
@RequiredArgsConstructor
public class MobileCallbackHandler implements CallbackHandler {

    private final TelegramApi api;
    private final Keyboards keyboards;
    private final ApkFlow apkFlow;
    private final AppProp appProp;
    private final Msg msg;

    @Override
    public String prefix() {
        return "app";
    }

    @Override
    public String handle(BotContext ctx, CallbackData data) {
        switch (data.arg(0)) {
            case "android" -> api.sendHtml(ctx.chatId(), msg.t("mobile.android"), keyboards.mobileAndroid());
            case "ios" -> api.sendHtml(ctx.chatId(), msg.t("mobile.ios", appProp.getWeb().getAppUrl()), null);
            case "apk" -> apkFlow.send(ctx.chatId());
            default -> {
            }
        }
        return null;
    }
}
