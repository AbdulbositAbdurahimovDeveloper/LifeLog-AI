package org.platform.life_log.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.Role;
import org.platform.life_log.enums.UserState;
import org.platform.life_log.repository.AppUserRepository;
import org.platform.life_log.service.contract.UserService;
import org.platform.life_log.service.contract.UserStateService;
import org.platform.life_log.support.AbstractIntegrationTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.telegram.telegrambots.meta.api.objects.User;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 18:50
 */
class UserStateServiceTest extends AbstractIntegrationTest {

    @Autowired
    UserService userService;

    @Autowired
    UserStateService stateService;

    @Autowired
    AppUserRepository userRepository;

    @Autowired
    JdbcClient jdbc;

    @BeforeEach
    void clean() {
        jdbc.sql("TRUNCATE app_user CASCADE").update();
    }

    @Test
    void state_setAndRead_payloadRoundTrip() {
        AppUser user = userService.upsertFromTelegram(User.builder().id(100L).isBot(false).firstName("Ali").build()).user();

        stateService.set(user, UserState.MEAL_ANSWER, Map.of("mealId", 5, "q", 1));

        AppUser reloaded = userRepository.findByIdOrElseThrow(user.getId());
        assertThat(reloaded.getState()).isEqualTo(UserState.MEAL_ANSWER);
        assertThat(stateService.payload(reloaded)).isEqualTo(Map.of("mealId", 5, "q", 1));

        stateService.clear(reloaded);

        AppUser cleared = userRepository.findByIdOrElseThrow(user.getId());
        assertThat(cleared.getState()).isEqualTo(UserState.IDLE);
        assertThat(stateService.payload(cleared)).isEmpty();
    }

    @Test
    void staleInstance_touchAndSet_doNotRevertRole() {
        AppUser stale = userService.upsertFromTelegram(User.builder().id(100L).isBot(false).firstName("Ali").build()).user();
        AppUser admin = userService.upsertFromTelegram(User.builder().id(1L).isBot(false).firstName("Boss").build()).user();
        userService.approve(stale.getId(), admin);

        userService.touch(stale);
        stateService.set(stale, UserState.PROFILE_AGE, Map.of("q", 1));

        AppUser reloaded = userRepository.findByIdOrElseThrow(stale.getId());
        assertThat(reloaded.getRole()).isEqualTo(Role.USER);
        assertThat(reloaded.getState()).isEqualTo(UserState.PROFILE_AGE);
        assertThat(reloaded.getLastSeenAt()).isNotNull();
    }
}
