package org.platform.life_log.support;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import org.platform.life_log.exception.TelegramCallException;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboard;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 10:05
 */
@Primary
@Component
public class FakeTelegramApi implements TelegramApi {

    private final AtomicLong nextMessageId = new AtomicLong(1000);

    public final List<Sent> sent = new CopyOnWriteArrayList<>();
    public final List<Edited> edited = new CopyOnWriteArrayList<>();
    public final List<Answered> answered = new CopyOnWriteArrayList<>();
    public final List<SentPhoto> photos = new CopyOnWriteArrayList<>();
    public final List<byte[]> images = new CopyOnWriteArrayList<>();

    public final Set<Long> failingChats = ConcurrentHashMap.newKeySet();

    public record Sent(long chatId, String text, ReplyKeyboard markup) {}

    public record Edited(long chatId, long messageId, String text, InlineKeyboardMarkup markup) {}

    public record Answered(String callbackQueryId, String text) {}

    public record SentPhoto(long chatId, String fileId, String caption, InlineKeyboardMarkup markup) {}

    public void reset() {
        sent.clear();
        edited.clear();
        answered.clear();
        photos.clear();
        images.clear();
        failingChats.clear();
    }

    @Override
    public long sendMessage(long chatId, String text, ReplyKeyboard markup) {
        if (failingChats.contains(chatId)) {
            throw new TelegramCallException("forced failure");
        }
        sent.add(new Sent(chatId, text, markup));
        return nextMessageId.incrementAndGet();
    }

    @Override
    public long sendHtml(long chatId, String html, ReplyKeyboard markup) {
        return sendMessage(chatId, html, markup);
    }

    @Override
    public void editMessageText(long chatId, long messageId, String text, InlineKeyboardMarkup markup) {
        edited.add(new Edited(chatId, messageId, text, markup));
    }

    @Override
    public void editHtml(long chatId, long messageId, String html, InlineKeyboardMarkup markup) {
        edited.add(new Edited(chatId, messageId, html, markup));
    }

    @Override
    public void editMessageReplyMarkup(long chatId, long messageId, InlineKeyboardMarkup markup) {
    }

    @Override
    public void deleteMessage(long chatId, long messageId) {
    }

    @Override
    public void answerCallbackQuery(String callbackQueryId, String text) {
        answered.add(new Answered(callbackQueryId, text));
    }

    @Override
    public long sendPhoto(long chatId, String fileId, String caption, InlineKeyboardMarkup markup) {
        photos.add(new SentPhoto(chatId, fileId, caption, markup));
        return nextMessageId.incrementAndGet();
    }

    @Override
    public long sendImage(long chatId, byte[] png, String caption, InlineKeyboardMarkup markup) {
        images.add(png);
        return nextMessageId.incrementAndGet();
    }

    @Override
    public void editImage(
            long chatId,
            long messageId,
            byte[] png,
            String caption,
            InlineKeyboardMarkup markup) {
        images.add(png);
    }

    @Override
    public void editCaption(
            long chatId,
            long messageId,
            String caption,
            InlineKeyboardMarkup markup) {
    }

    @Override
    public void sendDocument(long chatId, String fileId, String caption) {
    }

    @Override
    public String uploadDocument(long chatId, byte[] content, String fileName, String caption) {
        return "file-id";
    }

    @Override
    public byte[] downloadFile(String fileId) {
        return new byte[0];
    }

    @Override
    public String botUsername() {
        return "test_bot";
    }

    @Override
    public void setWebhook(String url, String secretToken, List<String> allowedUpdates) {
    }
}
