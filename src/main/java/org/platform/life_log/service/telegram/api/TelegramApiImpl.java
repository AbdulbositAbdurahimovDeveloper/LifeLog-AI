package org.platform.life_log.service.telegram.api;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.exception.TelegramCallException;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.methods.GetMe;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.DeleteMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageCaption;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageMedia;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageReplyMarkup;
import org.telegram.telegrambots.meta.api.methods.send.SendDocument;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.send.SendPhoto;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.methods.updates.SetWebhook;
import org.telegram.telegrambots.meta.api.objects.InputFile;
import org.telegram.telegrambots.meta.api.objects.media.InputMediaPhoto;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboard;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.exceptions.TelegramApiRequestException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 16:28
 */
@Service
@RequiredArgsConstructor
public class TelegramApiImpl implements TelegramApi {

    private final TelegramClient client;
    private final OkHttpClient httpClient;
    private final AppProp appProp;

    @Override
    public long sendMessage(long chatId, String text, ReplyKeyboard markup) {
        SendMessage method = SendMessage.builder()
                .chatId(chatId)
                .text(text)
                .replyMarkup(markup)
                .build();
        return call("sendMessage", () -> client.execute(method).getMessageId());
    }

    @Override
    public String botUsername() {
        return call("getMe", () -> client.execute(new GetMe()).getUserName());
    }

    @Override
    public void editMessageText(long chatId, long messageId, String text, InlineKeyboardMarkup markup) {
        EditMessageText method = EditMessageText.builder()
                .chatId(chatId)
                .messageId((int) messageId)
                .text(text)
                .replyMarkup(markup)
                .build();
        try {
            call("editMessageText", () -> client.execute(method));
        } catch (TelegramCallException e) {
            if (e.getMessage() == null || !e.getMessage().contains("message is not modified")) {
                throw e;
            }
        }
    }

    @Override
    public long sendHtml(long chatId, String html, ReplyKeyboard markup) {
        SendMessage method = SendMessage.builder()
                .chatId(chatId)
                .text(html)
                .parseMode("HTML")
                .replyMarkup(markup)
                .build();
        return call("sendHtml", () -> client.execute(method).getMessageId());
    }

    @Override
    public void editHtml(long chatId, long messageId, String html, InlineKeyboardMarkup markup) {
        EditMessageText method = EditMessageText.builder()
                .chatId(chatId)
                .messageId((int) messageId)
                .text(html)
                .parseMode("HTML")
                .replyMarkup(markup)
                .build();
        try {
            call("editHtml", () -> client.execute(method));
        } catch (TelegramCallException e) {
            if (e.getMessage() == null || !e.getMessage().contains("message is not modified")) {
                throw e;
            }
        }
    }

    @Override
    public void editMessageReplyMarkup(long chatId, long messageId, InlineKeyboardMarkup markup) {
        EditMessageReplyMarkup method = EditMessageReplyMarkup.builder()
                .chatId(chatId)
                .messageId((int) messageId)
                .replyMarkup(markup)
                .build();
        try {
            call("editMessageReplyMarkup", () -> client.execute(method));
        } catch (TelegramCallException e) {
            if (e.getMessage() == null || !e.getMessage().contains("message is not modified")) {
                throw e;
            }
        }
    }

    @Override
    public void deleteMessage(long chatId, long messageId) {
        DeleteMessage method = DeleteMessage.builder()
                .chatId(chatId)
                .messageId((int) messageId)
                .build();
        call("deleteMessage", () -> client.execute(method));
    }

    @Override
    public void answerCallbackQuery(String callbackQueryId, String text) {
        AnswerCallbackQuery method = AnswerCallbackQuery.builder()
                .callbackQueryId(callbackQueryId)
                .text(text)
                .build();
        call("answerCallbackQuery", () -> client.execute(method));
    }

    @Override
    public long sendPhoto(long chatId, String fileId, String caption, InlineKeyboardMarkup markup) {
        SendPhoto method = SendPhoto.builder()
                .chatId(chatId)
                .photo(new InputFile(fileId))
                .caption(caption)
                .replyMarkup(markup)
                .build();
        return call("sendPhoto", () -> client.execute(method).getMessageId());
    }

    @Override
    public long sendImage(
            long chatId,
            byte[] png,
            String caption,
            InlineKeyboardMarkup markup) {
        SendPhoto method = SendPhoto.builder()
                .chatId(chatId)
                .photo(new InputFile(new ByteArrayInputStream(png), "card.png"))
                .caption(caption)
                .parseMode("HTML")
                .replyMarkup(markup)
                .build();
        return call("sendImage", () -> client.execute(method).getMessageId());
    }

    @Override
    public void editImage(
            long chatId,
            long messageId,
            byte[] png,
            String caption,
            InlineKeyboardMarkup markup) {
        InputMediaPhoto media = new InputMediaPhoto(new ByteArrayInputStream(png), "card.png");
        media.setCaption(caption);
        media.setParseMode("HTML");
        EditMessageMedia method = EditMessageMedia.builder()
                .chatId(chatId)
                .messageId((int) messageId)
                .media(media)
                .replyMarkup(markup)
                .build();
        try {
            call("editImage", () -> client.execute(method));
        } catch (TelegramCallException e) {
            if (e.getMessage() == null || !e.getMessage().contains("message is not modified")) {
                throw e;
            }
        }
    }

    @Override
    public void editCaption(
            long chatId,
            long messageId,
            String caption,
            InlineKeyboardMarkup markup) {
        EditMessageCaption method = EditMessageCaption.builder()
                .chatId(chatId)
                .messageId((int) messageId)
                .caption(caption)
                .parseMode("HTML")
                .replyMarkup(markup)
                .build();
        try {
            call("editCaption", () -> client.execute(method));
        } catch (TelegramCallException e) {
            if (e.getMessage() == null || !e.getMessage().contains("message is not modified")) {
                throw e;
            }
        }
    }

    @Override
    public void sendDocument(long chatId, String fileId, String caption) {
        SendDocument method = document(chatId, new InputFile(fileId), caption);
        call("sendDocument", () -> client.execute(method));
    }

    @Override
    public String uploadDocument(long chatId, byte[] content, String fileName, String caption) {
        SendDocument method = document(chatId, new InputFile(new ByteArrayInputStream(content), fileName), caption);
        return call("uploadDocument", () -> client.execute(method).getDocument().getFileId());
    }

    private SendDocument document(long chatId, InputFile file, String caption) {
        return SendDocument.builder()
                .chatId(chatId)
                .document(file)
                .caption(caption)
                .parseMode("HTML")
                .build();
    }

    @Override
    public byte[] downloadFile(String fileId) {
        return call("downloadFile", () -> {
            var file = client.execute(GetFile.builder().fileId(fileId).build());
            // Kutubxona yuklab olishda api.telegram.org'ni qotirib qo'ygan, shuning uchun o'zimiz olamiz.
            AppProp.Telegram telegram = appProp.getTelegram();
            Request request = new Request.Builder()
                    .url(telegram.getApiUrl() + "/file/bot" + telegram.getBotToken() + "/" + file.getFilePath())
                    .build();
            try (Response response = httpClient.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    throw new TelegramCallException("Telegram downloadFile failed: code=" + response.code());
                }
                return response.body().bytes();
            }
        });
    }

    @Override
    public void setWebhook(String url, String secretToken, List<String> allowedUpdates) {
        SetWebhook method = SetWebhook.builder()
                .url(url)
                .secretToken(secretToken)
                .allowedUpdates(allowedUpdates)
                .build();
        call("setWebhook", () -> client.execute(method));
    }

    private interface TelegramCall<T> {

        T run() throws TelegramApiException, IOException;
    }

    // Xabarda token va URL bo'lmasligi uchun faqat metod nomi va xato kodi/tavsifi olinadi.
    private <T> T call(String method, TelegramCall<T> call) {
        try {
            return call.run();
        } catch (TelegramApiRequestException e) {
            throw new TelegramCallException("Telegram " + method + " failed: code=" + e.getErrorCode()
                    + ", description=" + description(e));
        } catch (TelegramCallException e) {
            throw e;
        } catch (TelegramApiException e) {
            // Kutubxona xabarida Telegram javobi bo'ladi (sabab shu yerda); token ko'rinishi yashiriladi
            throw new TelegramCallException("Telegram " + method + " failed: TelegramApiException, cause="
                    + causeOf(e));
        } catch (IOException | RuntimeException e) {
            throw new TelegramCallException("Telegram " + method + " failed: " + e.getClass().getSimpleName());
        }
    }

    private static String causeOf(Throwable e) {
        Throwable root = e;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        String message = String.valueOf(root.getMessage()).replaceAll("bot\\d+:[\\w-]+", "bot***");
        return root.getClass().getSimpleName() + ": "
                + (message.length() > 300 ? message.substring(0, 300) : message);
    }

    private String description(TelegramApiRequestException e) {
        return e.getApiResponse() == null ? "unknown" : e.getApiResponse();
    }
}
