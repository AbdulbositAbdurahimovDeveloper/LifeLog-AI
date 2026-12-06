package org.platform.life_log.service;

import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.payload.ai.ModelInfo;
import org.platform.life_log.payload.records.CatalogPage;
import org.platform.life_log.service.ai.AiClient;
import org.platform.life_log.service.contract.ModelCatalogService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:10
 */
@Service
@RequiredArgsConstructor
public class ModelCatalogServiceImpl implements ModelCatalogService {

    private static final String KEY = "lifelog:admin:%d:catalog";
    private static final Duration TTL = Duration.ofHours(1);
    private static final int PAGE_SIZE = 8;
    private static final CatalogPage EXPIRED = new CatalogPage(
            null,
            List.of(),
            0,
            0,
            0);
    // Matn bilan ishlamaydigan modellar (spec §7.6)
    private static final List<String> NOT_CHAT = List.of(
            "embedding",
            "tts",
            "whisper",
            "dall-e",
            "moderation",
            "audio",
            "realtime",
            "transcribe",
            "image-gen");

    private final AiClient aiClient;
    private final StringRedisTemplate redis;
    private final JsonMapper jsonMapper;

    record Cache(AiProvider provider, List<String> ids) {
    }

    @Override
    public CatalogPage load(AppUser admin, AiProvider provider) {
        List<String> ids = aiClient.listModels(provider).stream()
                .filter(m -> !Boolean.FALSE.equals(m.supportsImages()))
                .map(ModelInfo::id)
                .filter(id -> NOT_CHAT.stream().noneMatch(id.toLowerCase(Locale.ROOT)::contains))
                .sorted(Comparator.naturalOrder())
                .toList();
        Cache cache = new Cache(provider, ids);
        write(admin, cache);
        return slice(cache, 0);
    }

    @Override
    public CatalogPage page(AppUser admin, int page) {
        return read(admin)
                .map(c -> slice(c, page))
                .orElse(EXPIRED);
    }

    @Override
    public CatalogPage search(AppUser admin, String query) {
        String needle = query.trim().toLowerCase(Locale.ROOT);
        return read(admin)
                .map(c -> {
                    Cache found = new Cache(
                            c.provider(),
                            c.ids().stream()
                                    .filter(id -> id.toLowerCase(Locale.ROOT).contains(needle))
                                    .toList());
                    write(admin, found);
                    return slice(found, 0);
                })
                .orElse(EXPIRED);
    }

    @Override
    public Optional<String> select(AppUser admin, int index) {
        return read(admin)
                .filter(c -> index >= 0 && index < c.ids().size())
                .map(c -> c.ids().get(index));
    }

    @Override
    public Optional<AiProvider> provider(AppUser admin) {
        return read(admin).map(Cache::provider);
    }

    private CatalogPage slice(Cache cache, int page) {
        int total = Math.max(1, (cache.ids().size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int current = Math.min(Math.max(page, 0), total - 1);
        int from = current * PAGE_SIZE;
        return new CatalogPage(
                cache.provider(),
                cache.ids().subList(from, Math.min(from + PAGE_SIZE, cache.ids().size())),
                current,
                total,
                from);
    }

    private Optional<Cache> read(AppUser admin) {
        String raw = redis.opsForValue().get(KEY.formatted(admin.getTelegramId()));
        return Optional.ofNullable(raw).map(r -> jsonMapper.readValue(r, Cache.class));
    }

    private void write(AppUser admin, Cache cache) {
        redis.opsForValue().set(
                KEY.formatted(admin.getTelegramId()),
                jsonMapper.writeValueAsString(cache),
                TTL);
    }
}
