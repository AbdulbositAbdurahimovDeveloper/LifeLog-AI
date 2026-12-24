package org.platform.life_log.service.telegram.dispatcher;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.Update;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 17:32
 */
@Slf4j
@Component
public class UpdateDispatcher implements SmartLifecycle {

    // Bitta sekin AI so'rovi faqat o'z stripe'ini kuttiradi; oqim birinchi vazifada ochiladi
    private static final int STRIPES = 64;
    // AI timeout 60 soniya; deploy/docker-compose.yml dagi stop_grace_period bundan uzun bo'lishi shart
    private static final Duration DRAIN_TIMEOUT = Duration.ofSeconds(70);
    private static final long DRAIN_POLL_MS = 100;

    private final ObjectProvider<UpdateSink> sinkProvider;
    private final List<ScheduledExecutorService> executors = IntStream.range(0, STRIPES)
            .mapToObj(i -> Executors.newSingleThreadScheduledExecutor())
            .toList();
    private final AtomicInteger unfinished = new AtomicInteger();
    private volatile boolean running;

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
        submitForUser(telegramUserId, Duration.ZERO, task);
    }

    /** Kechiktirilgan vazifa ham shu stripe'da ishlaydi, kutish paytida stripe band bo'lmaydi. */
    public void submitForUser(long telegramUserId, Duration delay, Runnable task) {
        unfinished.incrementAndGet();
        executors.get((int) Math.floorMod(telegramUserId, (long) STRIPES)).schedule(() -> {
            try {
                task.run();
            } catch (RuntimeException e) {
                log.error(
                        "Update task failed. telegramUserId={}, error={}",
                        telegramUserId,
                        e.getClass().getSimpleName());
            } finally {
                unfinished.decrementAndGet();
            }
        }, delay.toMillis(), TimeUnit.MILLISECONDS);
    }

    @Override
    public void start() {
        running = true;
    }

    /** Ilova o'chayotganda: Telegram'ga "olindi" deyilgan xabarlar yo'qolmasin, navbat tugashi kutiladi. */
    @Override
    public void stop() {
        running = false;
        long deadline = System.nanoTime() + DRAIN_TIMEOUT.toNanos();
        try {
            while (unfinished.get() > 0 && System.nanoTime() < deadline) {
                Thread.sleep(DRAIN_POLL_MS);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        if (unfinished.get() > 0) {
            log.warn("Update queue not drained on shutdown. unfinished={}", unfinished.get());
        }
        executors.forEach(ExecutorService::shutdown);
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    // Web server to'xtagandan keyin (yangi xabar kelmaydi), Redis va baza yopilishidan oldin
    @Override
    public int getPhase() {
        return WebServerApplicationContext.START_STOP_LIFECYCLE_PHASE - 1024;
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
