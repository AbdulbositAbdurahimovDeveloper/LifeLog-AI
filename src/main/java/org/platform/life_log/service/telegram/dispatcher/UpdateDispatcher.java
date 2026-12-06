package org.platform.life_log.service.telegram.dispatcher;

import jakarta.annotation.PreDestroy;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.Update;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 17:32
 */
@Slf4j
@Component
public class UpdateDispatcher {

    private static final int STRIPES = 8;

    private final ObjectProvider<UpdateSink> sinkProvider;
    private final List<ExecutorService> executors = IntStream.range(0, STRIPES)
            .mapToObj(i -> Executors.newSingleThreadExecutor())
            .toList();

    public UpdateDispatcher(ObjectProvider<UpdateSink> sinkProvider) {
        this.sinkProvider = sinkProvider;
    }

    public void dispatch(Update update) {
        submitForUser(userId(update), () -> {
            UpdateSink sink = sinkProvider.getIfAvailable();
            if (sink == null) {
                log.warn("No UpdateSink bean, update dropped. updateId={}", update.getUpdateId());
                return;
            }
            sink.handle(update);
        });
    }

    /** Bitta foydalanuvchining vazifalari bir stripe'da, yuborilgan tartibda ishlaydi. */
    public void submitForUser(long telegramUserId, Runnable task) {
        executors.get((int) Math.floorMod(telegramUserId, (long) STRIPES)).execute(() -> {
            try {
                task.run();
            } catch (RuntimeException e) {
                log.error(
                        "Update task failed. telegramUserId={}, error={}",
                        telegramUserId,
                        e.getClass().getSimpleName());
            }
        });
    }

    @PreDestroy
    void shutdown() {
        executors.forEach(ExecutorService::shutdown);
    }

    private long userId(Update update) {
        if (update.hasMessage() && update.getMessage().getFrom() != null) {
            return update.getMessage().getFrom().getId();
        }
        if (update.hasCallbackQuery()) {
            return update.getCallbackQuery().getFrom().getId();
        }
        return 0L;
    }
}
