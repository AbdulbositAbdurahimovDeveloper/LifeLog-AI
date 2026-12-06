package org.platform.life_log.service.telegram.session;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Set;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.payload.records.AiSettingsView;
import org.platform.life_log.payload.records.CatalogPage;
import org.platform.life_log.payload.records.ModelSelection;
import org.platform.life_log.payload.telegram.MessageRef;
import org.platform.life_log.service.ai.AiClient;
import org.platform.life_log.service.contract.AiSettingsService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.keyboard.Keyboards;
import org.platform.life_log.service.telegram.mapper.ProviderCardRenderer;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;

/**
 * Admin kartalarini ko'rsatadi: xabar ko'rsatilgan bo'lsa shu karta tahrirlanadi, bo'lmasa yangi xabar yuboriladi.
 * Provayder bo'limi rasmli: umumiy rasm, tanlangach provayder rasmi, sahifa almashganda faqat izoh o'zgaradi.
 *
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:30
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ModelAdminFlow {

    private final AiSettingsService settingsService;
    private final AiClient aiClient;
    private final Keyboards keyboards;
    private final ProviderCardRenderer cards;
    private final TelegramApi api;
    private final Clock clock;
    private final Msg msg;

    /** Provayderlarni tanlash: hamma uchun bir xil statik rasm. */
    public void providers(long chatId, MessageRef at) {
        Set<AiProvider> available = aiClient.availableProviders();
        if (available.isEmpty()) {
            showText(
                    chatId,
                    at,
                    msg.t("admin.no_providers"),
                    null);
            return;
        }
        showImage(
                chatId,
                at,
                cards::general,
                msg.t("admin.provider_title"),
                keyboards.providers(available));
    }

    /** Provayder tanlandi (yoki qidiruv natijasi): rasm shu provayderniki, izoh esa modellar sarlavhasi. */
    public void catalog(
            long chatId,
            MessageRef at,
            CatalogPage page) {
        showImage(
                chatId,
                at,
                () -> cards.provider(page.provider()),
                caption(page),
                keyboards.catalog(page));
    }

    /** Sahifa almashdi: rasm joyida qoladi, faqat rasm ostidagi izoh va tugmalar tahrirlanadi. */
    public void catalogPage(
            long chatId,
            MessageRef at,
            CatalogPage page) {
        if (at.photo()) {
            api.editCaption(
                    chatId,
                    at.messageId(),
                    caption(page),
                    keyboards.catalog(page));
        } else {
            catalog(chatId, at, page);
        }
    }

    /** Model holati: nomzod (bo'lmasa faol) provayder rasmi, ostida faol/nomzod va keyingi qadam. */
    public void status(
            AppUser admin,
            long chatId,
            MessageRef at) {
        AiSettingsView view = settingsService.view();
        ModelSelection shown = view.candidate() != null ? view.candidate() : view.active();
        showImage(
                chatId,
                at,
                () -> shown == null ? cards.general() : cards.provider(shown.provider()),
                statusCaption(view, admin.isAiTestMode()),
                keyboards.modelStatus(
                        view.candidate() != null,
                        view.active() != null,
                        admin.isAiTestMode(),
                        view.candidateTestOk()));
    }

    /** Admin vaqt zonasidagi bugungi sana. */
    public LocalDate today(AppUser admin) {
        return LocalDate.now(clock.withZone(ZoneId.of(admin.getTimezone())));
    }

    private String statusCaption(AiSettingsView view, boolean testMode) {
        StringBuilder caption = new StringBuilder(msg.t("admin.status.title")).append("\n\n");
        caption.append(msg.t("admin.status.active", describe(view.active())));
        if (view.candidate() != null) {
            caption.append('\n').append(msg.t("admin.status.candidate", describe(view.candidate())));
        }
        return caption.append("\n\n").append(msg.t("admin.status.hint." + step(view, testMode))).toString();
    }

    // Admin hozir nima qilishi kerak: tanlash, sinash, sinov kutilmoqda yoki tasdiqlash
    private String step(AiSettingsView view, boolean testMode) {
        if (view.candidate() == null) {
            return view.active() == null ? "none" : "active";
        }
        if (view.candidateTestOk()) {
            return "passed";
        }
        return testMode ? "testing" : "untested";
    }

    private String describe(ModelSelection selection) {
        if (selection == null) {
            return msg.t("admin.status.empty");
        }
        return msg.t(
                "admin.status.model",
                html(selection.model()),
                msg.t("admin.provider." + selection.provider().name()));
    }

    private static String html(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    // Rasm chizilmaganda HTML izoh oddiy matnga aylanadi (matnli xabar parse mode'siz yuboriladi)
    private static String plainText(String caption) {
        return caption.replaceAll("<[^>]+>", "")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&amp;", "&");
    }

    private String caption(CatalogPage page) {
        return msg.t("admin.catalog_title", msg.t("admin.provider." + page.provider().name()));
    }

    // Rasm chizilmasa (shrift yo'q muhit) izoh oddiy matn bo'lib chiqadi. Rasmli xabarni matnga, matnli xabarni
    // rasmga aylantirib bo'lmaydi: bunda eski xabar o'chirilib, yangisi yuboriladi.
    private void showImage(
            long chatId,
            MessageRef at,
            Supplier<byte[]> card,
            String caption,
            InlineKeyboardMarkup markup) {
        byte[] png;
        try {
            png = card.get();
        } catch (RuntimeException e) {
            log.warn("Provider card failed, falling back to text. error={}", e.getClass().getSimpleName());
            showText(
                    chatId,
                    at,
                    plainText(caption),
                    markup);
            return;
        }
        if (at.messageId() != null && at.photo()) {
            api.editImage(
                    chatId,
                    at.messageId(),
                    png,
                    caption,
                    markup);
            return;
        }
        discard(chatId, at.messageId());
        api.sendImage(
                chatId,
                png,
                caption,
                markup);
    }

    private void showText(
            long chatId,
            MessageRef at,
            String text,
            InlineKeyboardMarkup markup) {
        if (at.messageId() != null && !at.photo()) {
            api.editMessageText(
                    chatId,
                    at.messageId(),
                    text,
                    markup);
            return;
        }
        discard(chatId, at.messageId());
        api.sendMessage(chatId, text, markup);
    }

    private void discard(long chatId, Long messageId) {
        if (messageId == null) {
            return;
        }
        try {
            api.deleteMessage(chatId, messageId);
        } catch (RuntimeException e) {
            log.warn("Message delete failed. error={}", e.getClass().getSimpleName());
        }
    }
}
