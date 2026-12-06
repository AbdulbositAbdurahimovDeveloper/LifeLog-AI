package org.platform.life_log.service.telegram.session;

import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.UserProfile;
import org.platform.life_log.enums.ProfileField;
import org.platform.life_log.enums.UserState;
import org.platform.life_log.payload.telegram.RenderedCard;
import org.platform.life_log.service.contract.ProfileService;
import org.platform.life_log.service.contract.UserStateService;
import org.platform.life_log.service.telegram.api.TelegramApi;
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
    private final UserStateService stateService;
    private final ProfileRenderer renderer;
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
            case REMINDER -> prompt(
                    u,
                    chatId,
                    messageId,
                    UserState.PROFILE_REMINDER_TIME,
                    renderer.reminderPrompt());
        }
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

    public void showProfile(AppUser u, long chatId, Long messageId) {
        show(chatId, messageId, renderer.view(u, profileService.getOrCreate(u)));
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
