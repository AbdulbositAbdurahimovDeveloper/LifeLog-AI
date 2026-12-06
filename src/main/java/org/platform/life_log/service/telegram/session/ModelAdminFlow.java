package org.platform.life_log.service.telegram.session;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.payload.records.AiSettingsView;
import org.platform.life_log.payload.records.CatalogPage;
import org.platform.life_log.payload.records.ModelSelection;
import org.platform.life_log.service.ai.AiClient;
import org.platform.life_log.service.contract.AiSettingsService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.keyboard.Keyboards;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;

/**
 * Admin kartalarini ko'rsatadi: messageId bo'lsa shu karta tahrirlanadi, bo'lmasa yangi xabar yuboriladi.
 *
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:30
 */
@Component
@RequiredArgsConstructor
public class ModelAdminFlow {

    private final AiSettingsService settingsService;
    private final AiClient aiClient;
    private final Keyboards keyboards;
    private final TelegramApi api;
    private final Clock clock;
    private final Msg msg;

    public void providers(long chatId, Long messageId) {
        Set<AiProvider> available = aiClient.availableProviders();
        if (available.isEmpty()) {
            show(
                    chatId,
                    messageId,
                    msg.t("admin.no_providers"),
                    null);
            return;
        }
        show(
                chatId,
                messageId,
                msg.t("admin.provider_title"),
                keyboards.providers(available));
    }

    public void catalog(long chatId, Long messageId, CatalogPage page) {
        show(
                chatId,
                messageId,
                msg.t("admin.catalog_title", page.provider().name()),
                keyboards.catalog(page));
    }

    public void status(AppUser admin, long chatId, Long messageId) {
        AiSettingsView view = settingsService.view();
        String test = view.candidate() == null
                ? msg.t("admin.none")
                : msg.t(view.candidateTestOk() ? "admin.test_ok" : "admin.test_pending");
        show(
                chatId,
                messageId,
                msg.t(
                        "admin.status",
                        describe(view.active()),
                        describe(view.candidate()),
                        test),
                keyboards.modelStatus(
                        view.candidate() != null,
                        admin.isAiTestMode(),
                        view.candidateTestOk()));
    }

    /** Admin vaqt zonasidagi bugungi sana. */
    public LocalDate today(AppUser admin) {
        return LocalDate.now(clock.withZone(ZoneId.of(admin.getTimezone())));
    }

    private String describe(ModelSelection selection) {
        return selection == null ? msg.t("admin.none") : selection.provider() + "/" + selection.model();
    }

    private void show(
            long chatId,
            Long messageId,
            String text,
            InlineKeyboardMarkup markup) {
        if (messageId == null) {
            api.sendMessage(chatId, text, markup);
        } else {
            api.editMessageText(
                    chatId,
                    messageId,
                    text,
                    markup);
        }
    }
}
