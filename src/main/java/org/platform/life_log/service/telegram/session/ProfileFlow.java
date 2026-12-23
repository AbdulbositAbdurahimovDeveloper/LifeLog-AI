package org.platform.life_log.service.telegram.session;

import java.math.BigDecimal;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.UserProfile;
import org.platform.life_log.enums.ProfileField;
import org.platform.life_log.enums.UserState;
import org.platform.life_log.payload.telegram.RenderedCard;
import org.platform.life_log.service.contract.ProfileService;
import org.platform.life_log.service.contract.UserStateService;
import org.platform.life_log.service.contract.WeightService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.mapper.ProfileCardRenderer;
import org.platform.life_log.service.telegram.mapper.ProfileRenderer;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;

/**
 * Onboarding va profilni tahrirlash bir xil handler'lardan o'tadi:
 * onboarding_completed=false bo'lsa har javob keyingi qadamga olib boradi, aks holda profil yangilanadi.
 *
 * Created by: Abdulbosit
 * DateTime: 12/8/26 11:00
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProfileFlow {

    // Shu maydonlar o'zgarsa norma qayta hisoblanadi
    private static final Set<ProfileField> AFFECTS_TARGET = Set.of(
            ProfileField.SEX,
            ProfileField.AGE,
            ProfileField.HEIGHT,
            ProfileField.WEIGHT,
            ProfileField.ACTIVITY,
            ProfileField.GOAL);

    private final ProfileService profileService;
    private final WeightService weightService;
    private final UserStateService stateService;
    private final ProfileRenderer renderer;
    private final ProfileCardRenderer cardRenderer;
    private final TelegramApi api;
    private final Msg msg;

    public void start(AppUser u) {
        ask(
                u,
                u.getTelegramId(),
                null,
                ProfileField.SEX);
    }

    /** messageId bo'lsa shu karta tahrirlanadi, bo'lmasa yangi xabar yuboriladi. */
    public void ask(
            AppUser u,
            long chatId,
            Long messageId,
            ProfileField field) {
        UserProfile p = profileService.getOrCreate(u);
        boolean onboarding = !p.isOnboardingCompleted();
        switch (field) {
            case SEX -> show(chatId, messageId, renderer.sex(onboarding));
            case AGE -> prompt(
                    u,
                    chatId,
                    messageId,
                    UserState.PROFILE_AGE,
                    renderer.prompt("profile.ask_age", onboarding));
            case HEIGHT -> prompt(
                    u,
                    chatId,
                    messageId,
                    UserState.PROFILE_HEIGHT,
                    renderer.prompt("profile.ask_height", onboarding));
            case WEIGHT -> prompt(
                    u,
                    chatId,
                    messageId,
                    UserState.PROFILE_WEIGHT,
                    renderer.prompt("profile.ask_weight", onboarding));
            case ACTIVITY -> show(chatId, messageId, renderer.activity(onboarding));
            case GOAL -> askGoal(
                    u,
                    chatId,
                    messageId,
                    p,
                    onboarding);
            case TARGET -> prompt(
                    u,
                    chatId,
                    messageId,
                    UserState.PROFILE_MANUAL_TARGET,
                    renderer.targetPrompt(onboarding, p.isTargetManual()));
            case TIMEZONE -> show(chatId, messageId, renderer.timezones());
            case REMINDER -> {
                // Vaqt endi tugmadan tanlanadi: matn kutilmaydi
                stateService.clear(u);
                showReminderHours(
                        chatId,
                        messageId,
                        ProfileRenderer.hourPage(u.getReminderTime().getHour()),
                        reminderText(u));
            }
        }
    }

    /** Eslatma soatlari sahifasi (shu xabarning o'zida, messageId bo'lmasa yangi xabar). */
    public void showReminderHours(
            long chatId,
            Long messageId,
            int page,
            String current) {
        show(chatId, messageId, renderer.reminderHours(page, current));
    }

    /** Soat tanlandi: shu xabar daqiqalar bilan almashadi. */
    public void showReminderMinutes(long chatId, long messageId, int hour) {
        show(chatId, messageId, renderer.reminderMinutes(hour));
    }

    public String reminderText(AppUser u) {
        return u.isReminderEnabled() ? u.getReminderTime().toString() : msg.t("profile.reminder_off");
    }

    /** "Boshqa" vaqt zonasi: ID matn bilan yoziladi. */
    public void askZoneText(AppUser u, long chatId, Long messageId) {
        prompt(
                u,
                chatId,
                messageId,
                UserState.PROFILE_TIMEZONE,
                renderer.prompt("profile.ask_timezone_text", false));
    }

    /** Qiymat saqlangandan keyin: onboarding'da keyingi qadam, aks holda profil ko'rinishi. */
    public void saved(
            AppUser u,
            long chatId,
            Long messageId,
            ProfileField field) {
        stateService.clear(u);
        boolean onboarding = !profileService.getOrCreate(u).isOnboardingCompleted();
        if (!onboarding) {
            if (AFFECTS_TARGET.contains(field)) {
                profileService.recalcTarget(u);
            }
            showProfile(u, chatId, messageId);
            return;
        }
        switch (field) {
            case SEX -> ask(
                    u,
                    chatId,
                    messageId,
                    ProfileField.AGE);
            case AGE -> ask(
                    u,
                    chatId,
                    messageId,
                    ProfileField.HEIGHT);
            case HEIGHT -> ask(
                    u,
                    chatId,
                    messageId,
                    ProfileField.WEIGHT);
            case WEIGHT -> ask(
                    u,
                    chatId,
                    messageId,
                    ProfileField.ACTIVITY);
            case ACTIVITY -> ask(
                    u,
                    chatId,
                    messageId,
                    ProfileField.GOAL);
            case GOAL -> normCard(u, chatId, messageId);
            case TARGET -> finish(
                    u,
                    chatId,
                    messageId,
                    "profile.done");
            case TIMEZONE, REMINDER -> showProfile(u, chatId, messageId);
        }
    }

    /** Birinchi vazn darrov saqlanadi. O'zgarsa so'raladi: xatoni to'g'rilash va yangi o'lchov tarixda farq qiladi. */
    public void weightTyped(AppUser u, long chatId, BigDecimal kg) {
        UserProfile p = profileService.getOrCreate(u);
        BigDecimal before = p.getWeightKg();
        if (p.isOnboardingCompleted() && before != null && before.compareTo(kg) != 0) {
            stateService.clear(u);
            show(chatId, null, renderer.weightChange(before, kg));
            return;
        }
        weightService.correct(u, kg);
        saved(
                u,
                chatId,
                null,
                ProfileField.WEIGHT);
    }

    /** weightTyped savoliga javob. Takror bosilsa (vazn allaqachon shu) false. */
    public boolean weightChosen(
            AppUser u,
            long chatId,
            long messageId,
            BigDecimal kg,
            boolean isNew) {
        BigDecimal current = profileService.getOrCreate(u).getWeightKg();
        if (current != null && current.compareTo(kg) == 0) {
            return false;
        }
        if (isNew) {
            weightService.log(u, kg);
        } else {
            weightService.correct(u, kg);
        }
        saved(
                u,
                chatId,
                messageId,
                ProfileField.WEIGHT);
        return true;
    }

    /** Onboarding tugaydi (qabul, "Keyinroq" yoki 18 yoshgacha): holat tozalanadi, yakuniy matn yuboriladi. */
    public void finish(
            AppUser u,
            long chatId,
            Long messageId,
            String messageKey) {
        stateService.clear(u);
        profileService.completeOnboarding(u);
        show(chatId, messageId, new RenderedCard(msg.t(messageKey), null));
    }

    /**
     * Profil rasm kartasi bilan yangi xabar bo'lib chiqadi. messageId (so'rov yoki eski profil) bo'lsa o'chiriladi:
     * rasmli xabar matn sifatida tahrirlanmaydi.
     */
    public void showProfile(AppUser u, long chatId, Long messageId) {
        UserProfile p = profileService.getOrCreate(u);
        discard(chatId, messageId);
        RenderedCard card = renderer.view(u, p);
        try {
            api.sendImage(
                    chatId,
                    cardRenderer.render(u, p),
                    card.text(),
                    card.keyboard());
        } catch (RuntimeException e) {
            // Rasm chizilmasa (shrift yo'q muhit) yoki yuborilmasa, foydalanuvchi baribir matnli profilni oladi
            log.warn("Profile card failed, falling back to text. error={}", e.getClass().getSimpleName());
            RenderedCard plain = renderer.plainView(u, p);
            api.sendMessage(chatId, plain.text(), plain.keyboard());
        }
    }

    /** "Ma'lumotni tahrirlash": xabarga tegmay faqat maydon tugmalari chiqadi. */
    public void showFields(long chatId, long messageId) {
        api.editMessageReplyMarkup(chatId, messageId, renderer.fields());
    }

    /** Maydon tanlandi: profil kartasi o'rniga so'rov chiqadi (rasmli xabarni matnga aylantirib bo'lmaydi). */
    public void edit(
            AppUser u,
            long chatId,
            long messageId,
            ProfileField field) {
        discard(chatId, messageId);
        ask(
                u,
                chatId,
                null,
                field);
    }

    // Eski xabarni o'chirib bo'lmasa (masalan juda eski) ham oqim to'xtamaydi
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

    private void askGoal(
            AppUser u,
            long chatId,
            Long messageId,
            UserProfile p,
            boolean onboarding) {
        if (!profileService.isUnderage(p)) {
            show(chatId, messageId, renderer.goal(onboarding));
            return;
        }
        show(chatId, messageId, new RenderedCard(msg.t("profile.under18"), null));
        if (onboarding) {
            profileService.setGoal(u, null);
            profileService.recalcTarget(u);
            finish(
                    u,
                    chatId,
                    null,
                    "profile.done");
        }
    }

    private void normCard(AppUser u, long chatId, Long messageId) {
        var target = profileService.recalcTarget(u);
        if (target.isEmpty()) {
            finish(
                    u,
                    chatId,
                    messageId,
                    "profile.done");
            return;
        }
        show(chatId, messageId, renderer.norm(target.getAsInt()));
    }

    private void prompt(
            AppUser u,
            long chatId,
            Long messageId,
            UserState state,
            RenderedCard card) {
        stateService.set(u, state, null);
        show(chatId, messageId, card);
    }

    private void show(long chatId, Long messageId, RenderedCard card) {
        if (messageId == null) {
            api.sendMessage(chatId, card.text(), card.keyboard());
        } else {
            api.editMessageText(
                    chatId,
                    messageId,
                    card.text(),
                    card.keyboard());
        }
    }
}
