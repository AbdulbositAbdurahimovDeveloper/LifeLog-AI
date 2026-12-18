package org.platform.life_log.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.event.UserApprovedEvent;
import org.platform.life_log.service.contract.ProfileService;
import org.platform.life_log.service.contract.UserService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.keyboard.Keyboards;
import org.platform.life_log.service.telegram.session.ProfileFlow;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Created by: Abdulbosit
 * DateTime: 12/8/26 11:55
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OnboardingListener {

    private final UserService userService;
    private final ProfileService profileService;
    private final ProfileFlow flow;
    private final TelegramApi api;
    private final Keyboards keyboards;
    private final Msg msg;

    // REQUIRES_NEW: tashqi tranzaksiya bo'lsa AFTER_COMMIT'dagi yozuvlar commit qilinmaydi
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onApproved(UserApprovedEvent event) {
        try {
            AppUser user = userService.get(event.userId());
            if (user.getTelegramId() == null) {
                return;
            }
            api.sendMessage(user.getTelegramId(), msg.t("access.granted"), keyboards.mainMenu(user));
            if (!profileService.getOrCreate(user).isOnboardingCompleted()) {
                flow.start(user);
            }
        } catch (RuntimeException e) {
            // Tasdiq allaqachon saqlangan: xabar yoki onboarding xatosi uni buzmasin
            log.error(
                    "Approval follow-up failed. userId={}, error={}",
                    event.userId(),
                    e.getClass().getSimpleName());
        }
    }
}
