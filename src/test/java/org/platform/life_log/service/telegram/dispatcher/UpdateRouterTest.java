package org.platform.life_log.service.telegram.dispatcher;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.UserState;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.repository.AppUserRepository;
import org.platform.life_log.service.contract.UserService;
import org.platform.life_log.service.contract.UserStateService;
import org.platform.life_log.service.telegram.handler.contract.AccessGate;
import org.platform.life_log.service.telegram.handler.contract.CallbackHandler;
import org.platform.life_log.service.telegram.handler.contract.MessageHandler;
import org.platform.life_log.service.telegram.handler.contract.StateHandler;
import org.platform.life_log.service.telegram.handler.state.PeopleStateHandler;
import org.platform.life_log.service.telegram.util.CallbackData;
import org.platform.life_log.support.AbstractIntegrationTest;
import org.platform.life_log.support.FakeTelegramApi;
import org.platform.life_log.support.FakeTelegramApi.Answered;
import org.platform.life_log.utils.Msg;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.User;
import org.telegram.telegrambots.meta.api.objects.chat.Chat;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.api.objects.photo.PhotoSize;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 10:20
 */
class UpdateRouterTest extends AbstractIntegrationTest {

    private static final long USER_TG_ID = 100;
    private static final List<String> EVENTS = new CopyOnWriteArrayList<>();

    @TestConfiguration
    static class Handlers {

        @Bean
        MessageHandler commandHandler() {
            return new MessageHandler() {
                @Override
                public boolean supports(BotContext ctx) {
                    return ctx.text() != null && ctx.text().startsWith("/");
                }

                @Override
                public void handle(BotContext ctx) {
                    if (ctx.isCommand("boom")) {
                        throw new IllegalStateException("boom");
                    }
                    EVENTS.add("cmd:" + ctx.text() + ":" + ctx.user().getState());
                }

                @Override
                public int order() {
                    return 10;
                }
            };
        }

        @Bean
        MessageHandler fallbackHandler() {
            return new MessageHandler() {
                @Override
                public boolean supports(BotContext ctx) {
                    return true;
                }

                @Override
                public void handle(BotContext ctx) {
                    EVENTS.add("fallback:" + (ctx.message().hasPhoto() ? "photo" : ctx.text()));
                }

                @Override
                public int order() {
                    return Integer.MAX_VALUE - 1;
                }
            };
        }

        @Bean
        StateHandler ageStateHandler() {
            return new StateHandler() {
                @Override
                public Set<UserState> states() {
                    return Set.of(UserState.ADMIN_USER_LIMIT);
                }

                @Override
                public void handle(BotContext ctx) {
                    EVENTS.add("state:" + ctx.text());
                }
            };
        }

        @Bean
        CallbackHandler toastCallbackHandler() {
            return new CallbackHandler() {
                @Override
                public String prefix() {
                    return "t";
                }

                @Override
                public String handle(BotContext ctx, CallbackData data) {
                    EVENTS.add("cb:" + data.longArg(1));
                    return "toast";
                }
            };
        }

        @Bean
        CallbackHandler failingCallbackHandler() {
            return new CallbackHandler() {
                @Override
                public String prefix() {
                    return "boom";
                }

                @Override
                public String handle(BotContext ctx, CallbackData data) {
                    throw new IllegalStateException("boom");
                }
            };
        }

        @Bean
        @Primary
        AccessGate accessGate() {
            return ctx -> EVENTS.add("gate:" + ctx.text());
        }
    }

    // Haqiqiy handler bu holatni egallaydi: mock states() ni bo'sh qaytaradi, fake handler egallaydi
    @MockitoBean
    PeopleStateHandler peopleStateHandler;

    @Autowired
    UpdateRouter router;

    @Autowired
    FakeTelegramApi api;

    @Autowired
    UserService userService;

    @Autowired
    UserStateService stateService;

    @Autowired
    AppUserRepository userRepository;

    @Autowired
    Msg msg;

    @Autowired
    JdbcClient jdbc;

    @BeforeEach
    void clean() {
        jdbc.sql("TRUNCATE app_user CASCADE").update();
        EVENTS.clear();
        api.reset();
    }

    @Test
    void blockedUser_onlyAccessGateCalled() {
        userService.upsertFromTelegram(tgUser(USER_TG_ID));
        jdbc.sql("UPDATE app_user SET role = 'BLOCKED'").update();
        api.reset();
        router.handle(messageUpdate("hello"));
        router.handle(callbackUpdate("cb1", "t:1"));

        assertThat(EVENTS).containsExactly("gate:hello");
        assertThat(api.answered).containsExactly(new Answered("cb1", null));
        assertThat(api.sent).isEmpty();
    }

    @Test
    void callback_routedByPrefix_andAnsweredExactlyOnce() {
        approvedUser();

        router.handle(callbackUpdate("cb1", "t:x:7"));
        router.handle(callbackUpdate("cb2", "zz:1"));

        assertThat(EVENTS).containsExactly("cb:7");
        assertThat(api.answered).containsExactly(new Answered("cb1", "toast"), new Answered("cb2", null));
    }

    @Test
    void command_clearsState_beforeHandling() {
        AppUser user = approvedUser();
        stateService.set(user, UserState.ADMIN_USER_LIMIT, Map.of());

        router.handle(messageUpdate("/ping"));

        assertThat(EVENTS).containsExactly("cmd:/ping:IDLE");
        assertThat(userRepository.findByIdOrElseThrow(user.getId()).getState()).isEqualTo(UserState.IDLE);
    }

    @Test
    void text_withState_goesToStateHandler() {
        AppUser user = approvedUser();
        stateService.set(user, UserState.ADMIN_USER_LIMIT, Map.of());

        router.handle(messageUpdate("25"));

        assertThat(EVENTS).containsExactly("state:25");
        assertThat(userRepository.findByIdOrElseThrow(user.getId()).getState()).isEqualTo(UserState.ADMIN_USER_LIMIT);
    }

    @Test
    void photo_withState_clearsState_andReachesMessageHandler() {
        AppUser user = approvedUser();
        stateService.set(user, UserState.ADMIN_USER_LIMIT, Map.of());

        router.handle(photoUpdate());

        assertThat(EVENTS).containsExactly("fallback:photo");
        assertThat(userRepository.findByIdOrElseThrow(user.getId()).getState()).isEqualTo(UserState.IDLE);
    }

    @Test
    void handlerException_sendsGenericError() {
        approvedUser();

        router.handle(messageUpdate("/boom"));
        router.handle(callbackUpdate("cb1", "boom:1"));

        String generic = msg.t("error.generic");
        assertThat(generic).contains("ko'ring");
        assertThat(api.sent).hasSize(2).allSatisfy(s -> {
            assertThat(s.chatId()).isEqualTo(USER_TG_ID);
            assertThat(s.text()).isEqualTo(generic);
        });
        assertThat(api.answered).containsExactly(new Answered("cb1", null));
    }

    private AppUser approvedUser() {
        AppUser admin = userService.upsertFromTelegram(tgUser(1)).user();
        AppUser user = userService.upsertFromTelegram(tgUser(USER_TG_ID)).user();
        AppUser approved = userService.approve(user.getId(), admin);
        api.reset();
        return approved;
    }

    private static User tgUser(long id) {
        return User.builder().id(id).isBot(false).firstName("Ali").build();
    }

    private static Message.MessageBuilder<?, ?> baseMessage() {
        return Message.builder()
                .messageId(1)
                .date(0)
                .from(tgUser(USER_TG_ID))
                .chat(Chat.builder().id(USER_TG_ID).type("private").build());
    }

    private static Update messageUpdate(String text) {
        return update(baseMessage().text(text).build(), null);
    }

    private static Update photoUpdate() {
        PhotoSize size = PhotoSize.builder().fileId("f").fileUniqueId("u").width(10).height(10).build();
        return update(baseMessage().photo(List.of(size)).build(), null);
    }

    private static Update callbackUpdate(String id, String data) {
        CallbackQuery query = new CallbackQuery();
        query.setId(id);
        query.setFrom(tgUser(USER_TG_ID));
        query.setChatInstance("ci");
        query.setData(data);
        query.setMessage(baseMessage().build());
        return update(null, query);
    }

    private static Update update(Message message, CallbackQuery callback) {
        Update update = new Update();
        update.setUpdateId(1);
        update.setMessage(message);
        update.setCallbackQuery(callback);
        return update;
    }
}
