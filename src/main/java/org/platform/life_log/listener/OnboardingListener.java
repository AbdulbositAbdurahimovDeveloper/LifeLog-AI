package org.platform.life_log.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.event.UserApprovedEvent;
import org.platform.life_log.service.contract.UserService;
import org.platform.life_log.service.telegram.session.ProfileFlow;
import org.springframework.stereotype.Component;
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
    private final ProfileFlow flow;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onApproved(UserApprovedEvent event) {
        try {
            flow.start(userService.get(event.userId()));
        } catch (RuntimeException e) {
            // Tasdiq allaqachon saqlangan: onboarding xatosi uni buzmasin
            log.error(
                    "Onboarding start failed. userId={}, error={}",
                    event.userId(),
                    e.getClass().getSimpleName());
        }
    }
}
