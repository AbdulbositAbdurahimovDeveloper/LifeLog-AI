package org.platform.life_log.payload.records;

import java.util.List;
import org.platform.life_log.enums.AiProvider;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:10
 */
// provider == null: katalog keshi tugagan; listId: botdagi saqlangan ro'yxat, web uchun null
public record CatalogPage(
        String listId,
        AiProvider provider,
        List<String> ids,
        int page,
        int totalPages,
        int firstIndex) {

    public boolean expired() {
        return provider == null;
    }
}
