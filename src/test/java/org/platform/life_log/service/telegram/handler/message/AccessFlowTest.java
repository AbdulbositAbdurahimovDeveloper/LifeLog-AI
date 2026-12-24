package org.platform.life_log.service.telegram.handler.message;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.Role;
import org.platform.life_log.repository.AppUserRepository;
import org.platform.life_log.service.contract.UserService;
import org.platform.life_log.service.telegram.dispatcher.UpdateSink;
import org.platform.life_log.support.AbstractIntegrationTest;
import org.platform.life_log.support.FakeTelegramApi;
import org.platform.life_log.support.FakeTelegramApi.Answered;
import org.platform.life_log.utils.Msg;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.User;
import org.telegram.telegrambots.meta.api.objects.chat.Chat;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 12:10
 */
class AccessFlowTest extends AbstractIntegrationTest {

    private static final long ADMIN_TG_ID = 1;
    private static final long SECOND_ADMIN_TG_ID = 2;
    private static final long USER_TG_ID = 100;
    private static final long CARD_MESSAGE_ID = 77;

    @Autowired
    UpdateSink router;

    @Autowired
    FakeTelegramApi api;

    @Autowired
    UserService userService;

    @Autowired
    AppUserRepository userRepository;

    @Autowired
    StringRedisTemplate redis;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    Msg msg;

    @BeforeEach
    void clean() {
        jdbc.sql("TRUNCATE app_user CASCADE").update();
        Set<String> keys = redis.keys("lifelog:*");
        if (keys != null && !keys.isEmpty()) {
            redis.delete(keys);
        }
        api.reset();
    }

    @Test
    void newUser_start_joinsWithoutApproval_adminsNotNotified() {
        createAdmins();
        api.reset();

        router.handle(messageUpdate(USER_TG_ID, "/start"));

        AppUser user = userRepository.findByTelegramId(USER_TG_ID).orElseThrow();
        assertThat(user.getRole()).isEqualTo(Role.USER);
        assertThat(user.getPlan().getCode()).isEqualTo("FREE");
        assertThat(sentTo(ADMIN_TG_ID)).isEmpty();
        assertThat(sentTo(SECOND_ADMIN_TG_ID)).isEmpty();
        assertThat(sentTo(USER_TG_ID).stream().map(FakeTelegramApi.Sent::text))
                .contains(msg.t("access.granted"));
    }

    @Test
    void blockedText_twiceWithinHour_noticeSentOnce() {
        blockedUser();
        router.handle(messageUpdate(USER_TG_ID, "salom"));
        router.handle(messageUpdate(USER_TG_ID, "salom"));

        assertThat(api.sent).hasSize(1);
        assertThat(api.sent.get(0).chatId()).isEqualTo(USER_TG_ID);
        assertThat(api.sent.get(0).text()).isEqualTo(msg.t("access.wait"));
    }

    @Test
    void approve_grantsUser_andEditsAdminMessage() {
        createAdmins();
        long userId = blockedUser();
        api.reset();

        router.handle(callbackUpdate(ADMIN_TG_ID, "cb1", "aa:y:" + userId));

        assertThat(userRepository.findByIdOrElseThrow(userId).getRole()).isEqualTo(Role.USER);
        assertThat(api.sent).hasSize(2);
        assertThat(api.sent.get(0).chatId()).isEqualTo(USER_TG_ID);
        assertThat(api.sent.get(0).text()).isEqualTo(msg.t("access.granted"));
        assertThat(api.sent.get(0).markup()).isInstanceOf(ReplyKeyboardMarkup.class);
        assertThat(api.sent.get(1).text()).isEqualTo(msg.t("profile.ask_sex"));
        assertThat(api.edited).hasSize(1);
        assertThat(api.edited.get(0).chatId()).isEqualTo(ADMIN_TG_ID);
        assertThat(api.edited.get(0).messageId()).isEqualTo(CARD_MESSAGE_ID);
        assertThat(api.edited.get(0).text()).isEqualTo(msg.t("access.approved_by", "Admin"));
        assertThat(api.edited.get(0).markup()).isNull();
        assertThat(api.answered).containsExactly(new Answered("cb1", null));
    }

    @Test
    void approve_whenGrantSendFails_adminCardIsStillEdited() {
        createAdmins();
        long userId = blockedUser();
        api.reset();
        api.failingChats.add(USER_TG_ID);

        router.handle(callbackUpdate(ADMIN_TG_ID, "cb1", "aa:y:" + userId));

        assertThat(userRepository.findByIdOrElseThrow(userId).getRole()).isEqualTo(Role.USER);
        assertThat(api.edited).hasSize(1);
        assertThat(api.edited.get(0).text()).isEqualTo(msg.t("access.approved_by", "Admin"));
        assertThat(api.sent).isEmpty();
    }

    @Test
    void approveTwice_secondTapGetsAlreadyDecidedToast() {
        createAdmins();
        long userId = blockedUser();

        router.handle(callbackUpdate(ADMIN_TG_ID, "cb1", "aa:y:" + userId));
        api.reset();
        router.handle(callbackUpdate(SECOND_ADMIN_TG_ID, "cb2", "aa:n:" + userId));

        assertThat(api.answered).containsExactly(new Answered("cb2", msg.t("access.already_decided")));
        assertThat(api.sent).isEmpty();
        assertThat(api.edited).isEmpty();
        assertThat(userRepository.findByIdOrElseThrow(userId).getRole()).isEqualTo(Role.USER);
    }

    @Test
    void envAdmin_start_getsWelcome_withAdminMenuButton() {
        router.handle(messageUpdate(ADMIN_TG_ID, "/start"));

        assertThat(api.sent).hasSize(2);
        assertThat(api.sent.get(0).text()).isEqualTo(msg.t("start.welcome"));
        ReplyKeyboardMarkup menu = (ReplyKeyboardMarkup) api.sent.get(1).markup();
        assertThat(menu.getKeyboard().stream()
                .flatMap(r -> r.stream())
                .map(b -> b.getText()))
                .contains(msg.t("menu.admin"));
    }

    // Qarori yo'q, kutayotgan odam (eski oqim): yangi odamlar endi to'g'ridan-to'g'ri USER bo'ladi
    private long blockedUser() {
        router.handle(messageUpdate(USER_TG_ID, "/start"));
        jdbc.sql("UPDATE app_user SET role = 'BLOCKED' WHERE telegram_id = ?").param(USER_TG_ID).update();
        redis.delete(redis.keys("lifelog:*"));
        api.reset();
        return userRepository.findByTelegramId(USER_TG_ID).orElseThrow().getId();
    }

    private List<FakeTelegramApi.Sent> sentTo(long chatId) {
        return api.sent.stream()
                .filter(s -> s.chatId() == chatId)
                .toList();
    }

    // Ikkita admin: env admin (1) va unga tayinlangan ikkinchisi (2)
    private void createAdmins() {
        router.handle(messageUpdate(ADMIN_TG_ID, "/start"));
        router.handle(messageUpdate(SECOND_ADMIN_TG_ID, "/start"));
        AppUser admin = userRepository.findByTelegramId(ADMIN_TG_ID).orElseThrow();
        AppUser second = userRepository.findByTelegramId(SECOND_ADMIN_TG_ID).orElseThrow();
        userService.approve(second.getId(), admin);
        userService.changeRole(second.getId(), Role.ADMIN, admin);
    }

    private static User tgUser(long id) {
        User.UserBuilder<?, ?> builder = User.builder().id(id).isBot(false);
        if (id == USER_TG_ID) {
            return builder.firstName("Ali").lastName("Valiyev").userName("ali").build();
        }
        return builder.firstName("Admin").build();
    }

    private static Message.MessageBuilder<?, ?> baseMessage(long from) {
        return Message.builder()
                .messageId((int) CARD_MESSAGE_ID)
                .date(0)
                .from(tgUser(from))
                .chat(Chat.builder().id(from).type("private").build());
    }

    private static Update messageUpdate(long from, String text) {
        Update update = new Update();
        update.setUpdateId(1);
        update.setMessage(baseMessage(from).text(text).build());
        return update;
    }

    private static Update callbackUpdate(long from, String id, String data) {
        CallbackQuery query = new CallbackQuery();
        query.setId(id);
        query.setFrom(tgUser(from));
        query.setChatInstance("ci");
        query.setData(data);
        query.setMessage(baseMessage(from).build());
        Update update = new Update();
        update.setUpdateId(1);
        update.setCallbackQuery(query);
        return update;
    }
}
