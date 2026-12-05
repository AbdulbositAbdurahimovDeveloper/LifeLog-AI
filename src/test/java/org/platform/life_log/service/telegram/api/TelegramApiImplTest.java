package org.platform.life_log.service.telegram.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.platform.life_log.config.TelegramConfig;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.exception.TelegramCallException;
import org.platform.life_log.support.MockServerSupport;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 16:12
 */
class TelegramApiImplTest {

    private MockServerSupport server;
    private TelegramApi api;

    @BeforeEach
    void setUp() {
        server = new MockServerSupport();
        AppProp appProp = new AppProp();
        appProp.getTelegram().setBotToken("test-token");
        appProp.getTelegram().setApiUrl(server.url());
        var config = new TelegramConfig();
        var http = config.okHttpClient();
        api = new TelegramApiImpl(config.telegramClient(appProp, http), http, appProp);
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    @Test
    void sendMessage_postsJson_andReturnsMessageId() {
        server.enqueueJson(200, "{\"ok\":true,\"result\":{\"message_id\":7,\"date\":0,\"chat\":{\"id\":42,\"type\":\"private\"}}}");
        var kb = InlineKeyboardMarkup.builder()
                .keyboardRow(new InlineKeyboardRow(InlineKeyboardButton.builder().text("Ha").callbackData("m:y:1").build()))
                .build();

        long id = api.sendMessage(42, "salom", kb);

        var req = server.takeJson();
        assertThat(server.lastPath()).isEqualToIgnoringCase("/bottest-token/sendMessage");
        assertThat(req.get("chat_id").asString()).isEqualTo("42");
        assertThat(req.at("/reply_markup/inline_keyboard/0/0/callback_data").asString()).isEqualTo("m:y:1");
        assertThat(id).isEqualTo(7);
    }

    @Test
    void downloadFile_callsGetFile_thenFetchesBytes() {
        server.enqueueJson(200, "{\"ok\":true,\"result\":{\"file_id\":\"f1\",\"file_unique_id\":\"u1\",\"file_path\":\"photos/a.jpg\"}}");
        server.enqueueJson(200, "image-bytes");

        byte[] bytes = api.downloadFile("f1");

        assertThat(server.takeJson().get("file_id").asString()).isEqualTo("f1");
        assertThat(server.lastPath()).isEqualToIgnoringCase("/bottest-token/getFile");
        server.takeJson();
        assertThat(server.lastPath()).isEqualTo("/file/bottest-token/photos/a.jpg");
        assertThat(bytes).isEqualTo("image-bytes".getBytes());
    }

    @Test
    void okFalse_throwsTelegramCallException_withoutToken() {
        server.enqueueJson(400, "{\"ok\":false,\"error_code\":400,\"description\":\"Bad Request\"}");

        assertThatThrownBy(() -> api.sendMessage(42, "salom", null))
                .isInstanceOf(TelegramCallException.class)
                .hasMessageContaining("sendMessage")
                .hasMessageContaining("400")
                .hasMessageNotContaining("test-token");
    }
}
