package org.platform.life_log.service;

import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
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

    private static final String KEY = "lifelog:admin:%d:catalog:%s";
    private static final Duration TTL = Duration.ofHours(1);
    private static final int PAGE_SIZE = 8;
    private static final CatalogPage EXPIRED = new CatalogPage(
            null,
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
    public CatalogPage find(AiProvider provider, String query, int page) {
        List<String> ids = fetch(provider);
        return slice(null, new Cache(provider, query == null ? ids : matching(ids, query)), page);
    }

    @Override
    public boolean exists(AiProvider provider, String model) {
        return fetch(provider).contains(model);
    }

    @Override
    public CatalogPage load(AppUser admin, AiProvider provider) {
        return save(admin, new Cache(provider, fetch(provider)));
    }

    @Override
    public CatalogPage page(AppUser admin, String listId, int page) {
        return read(admin, listId)
                .map(c -> slice(listId, c, page))
                .orElse(EXPIRED);
    }

    @Override
    public CatalogPage search(AppUser admin, String listId, String query) {
        return read(admin, listId)
                .map(c -> save(admin, new Cache(c.provider(), matching(c.ids(), query))))
                .orElse(EXPIRED);
    }

    @Override
    public Optional<String> select(AppUser admin, String listId, int index) {
        return read(admin, listId)
                .filter(c -> index >= 0 && index < c.ids().size())
                .map(c -> c.ids().get(index));
    }

    @Override
    public Optional<AiProvider> provider(AppUser admin, String listId) {
        return read(admin, listId).map(Cache::provider);
    }

    private List<String> fetch(AiProvider provider) {
        return aiClient.listModels(provider).stream()
                .filter(m -> !Boolean.FALSE.equals(m.supportsImages()))
                .map(ModelInfo::id)
                .filter(id -> NOT_CHAT.stream().noneMatch(id.toLowerCase(Locale.ROOT)::contains))
                .sorted(Comparator.naturalOrder())
                .toList();
    }

    private List<String> matching(List<String> ids, String query) {
        String needle = query.trim().toLowerCase(Locale.ROOT);
        return ids.stream().filter(id -> id.toLowerCase(Locale.ROOT).contains(needle)).toList();
    }

    private CatalogPage slice(String listId, Cache cache, int page) {
        int total = Math.max(1, (cache.ids().size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int current = Math.min(Math.max(page, 0), total - 1);
        int from = current * PAGE_SIZE;
        return new CatalogPage(
                listId,
                cache.provider(),
                cache.ids().subList(from, Math.min(from + PAGE_SIZE, cache.ids().size())),
                current,
                total,
                from);
    }

    private Optional<Cache> read(AppUser admin, String listId) {
        String raw = redis.opsForValue().get(KEY.formatted(admin.getId(), listId));
        return Optional.ofNullable(raw).map(r -> jsonMapper.readValue(r, Cache.class));
    }

    private CatalogPage save(AppUser admin, Cache cache) {
        // Tugmaga sig'ishi uchun qisqa (callback ko'pi bilan 64 bayt)
        String listId = UUID.randomUUID().toString().substring(0, 8);
        redis.opsForValue().set(
                KEY.formatted(admin.getId(), listId),
                jsonMapper.writeValueAsString(cache),
                TTL);
        return slice(listId, cache, 0);
    }
}
