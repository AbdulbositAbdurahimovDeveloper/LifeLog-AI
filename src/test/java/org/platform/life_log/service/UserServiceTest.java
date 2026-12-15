package org.platform.life_log.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.Role;
import org.platform.life_log.event.UserApprovedEvent;
import org.platform.life_log.exception.IllegalRoleChangeException;
import org.platform.life_log.payload.records.UpsertResult;
import org.platform.life_log.repository.AppUserRepository;
import org.platform.life_log.service.contract.UserService;
import org.platform.life_log.support.AbstractIntegrationTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.telegram.telegrambots.meta.api.objects.User;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 18:40
 */
@RecordApplicationEvents
class UserServiceTest extends AbstractIntegrationTest {

    private static final long ENV_ADMIN_ID = 1;
    private static final long USER_ID = 100;

    @Autowired
    UserService userService;

    @Autowired
    AppUserRepository userRepository;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    ApplicationEvents events;

    @BeforeEach
    void clean() {
        jdbc.sql("TRUNCATE app_user CASCADE").update();
    }

    @Test
    void upsert_newUser_isUserOnFreePlan_andCreated() {
        UpsertResult result = userService.upsertFromTelegram(tg(USER_ID, "Ali"));

        assertThat(result.created()).isTrue();
        assertThat(result.user().getRole()).isEqualTo(Role.USER);
        assertThat(result.user().getPlan().getCode()).isEqualTo("FREE");
        assertThat(result.user().getAccessRequestedAt()).isNotNull();
        assertThat(result.user().getFirstName()).isEqualTo("Ali");
    }

    @Test
    void upsert_envAdmin_isAdmin_evenIfStoredAsUser() {
        AppUser stored = userService.upsertFromTelegram(tg(ENV_ADMIN_ID, "Boss")).user();
        assertThat(stored.getRole()).isEqualTo(Role.ADMIN);

        jdbc.sql("UPDATE app_user SET role = 'USER' WHERE id = :id").param("id", stored.getId()).update();
        AppUser again = userService.upsertFromTelegram(tg(ENV_ADMIN_ID, "Boss")).user();

        assertThat(again.getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    void upsert_existing_updatesNames_keepsRole() {
        AppUser user = userService.upsertFromTelegram(tg(USER_ID, "Ali")).user();
        userService.approve(user.getId(), admin());

        UpsertResult result = userService.upsertFromTelegram(tg(USER_ID, "Vali"));

        assertThat(result.created()).isFalse();
        assertThat(result.user().getFirstName()).isEqualTo("Vali");
        assertThat(result.user().getRole()).isEqualTo(Role.USER);
    }

    @Test
    void approve_setsUser_andPublishesEvent() {
        AppUser user = userService.upsertFromTelegram(tg(USER_ID, "Ali")).user();
        jdbc.sql("UPDATE app_user SET role = 'BLOCKED' WHERE id = :id").param("id", user.getId()).update();
        AppUser admin = admin();

        AppUser approved = userService.approve(user.getId(), admin);

        assertThat(approved.getRole()).isEqualTo(Role.USER);
        assertThat(approved.getAccessDecidedAt()).isNotNull();
        assertThat(userRepository.findByIdOrThrow(user.getId()).getAccessDecidedBy().getId()).isEqualTo(admin.getId());
        // birinchisi yaratilganda (tasdiqlashsiz kirish), ikkinchisi approve() da
        assertThat(events.stream(UserApprovedEvent.class))
                .containsExactly(new UserApprovedEvent(user.getId()), new UserApprovedEvent(user.getId()));
    }

    @Test
    void changeRole_envAdmin_throwsEnvAdmin() {
        AppUser admin = admin();

        assertThatThrownBy(() -> userService.changeRole(admin.getId(), Role.USER, admin))
                .isInstanceOfSatisfying(IllegalRoleChangeException.class,
                        e -> assertThat(e.getReason()).isEqualTo("env_admin"));
    }

    @Test
    void changeRole_lastAdminToUser_throwsLastAdmin() {
        AppUser user = userService.upsertFromTelegram(tg(USER_ID, "Ali")).user();
        AppUser envAdmin = admin();
        userService.changeRole(user.getId(), Role.ADMIN, envAdmin);
        // env admin bazadan chiqarilsa, ADMIN rolida faqat `user` qoladi
        jdbc.sql("UPDATE app_user SET role = 'USER' WHERE id = :id").param("id", envAdmin.getId()).update();

        assertThatThrownBy(() -> userService.changeRole(user.getId(), Role.USER, envAdmin))
                .isInstanceOfSatisfying(IllegalRoleChangeException.class,
                        e -> assertThat(e.getReason()).isEqualTo("last_admin"));
    }

    private AppUser admin() {
        return userService.upsertFromTelegram(tg(ENV_ADMIN_ID, "Boss")).user();
    }

    private static User tg(long id, String firstName) {
        return User.builder().id(id).firstName(firstName).isBot(false).userName("u" + id).build();
    }
}
