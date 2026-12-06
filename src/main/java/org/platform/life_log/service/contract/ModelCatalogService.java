package org.platform.life_log.service.contract;

import java.util.Optional;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.payload.records.CatalogPage;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:10
 */
public interface ModelCatalogService {

    /** Provayder katalogini yuklab keshlaydi; AiHttpException'ni yuqoriga uzatadi. */
    CatalogPage load(AppUser admin, AiProvider provider);

    CatalogPage page(AppUser admin, int page);

    CatalogPage search(AppUser admin, String query);

    Optional<String> select(AppUser admin, int index);

    Optional<AiProvider> provider(AppUser admin);
}
