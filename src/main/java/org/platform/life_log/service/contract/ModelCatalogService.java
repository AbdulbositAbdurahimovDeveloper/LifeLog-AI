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

    /** Web uchun: hech narsa saqlanmaydi. query null bo'lsa hammasi. AiHttpException'ni yuqoriga uzatadi. */
    CatalogPage find(AiProvider provider, String query, int page);

    boolean exists(AiProvider provider, String model);

    /**
     * Bot uchun: tugmada faqat tartib raqami turadi, shuning uchun har yuklash va har qidiruv alohida ro'yxat
     * bo'lib saqlanadi (listId, 1 soat). Eski xabardagi tugma ham o'z ro'yxatidan tanlaydi.
     */
    CatalogPage load(AppUser admin, AiProvider provider);

    CatalogPage page(AppUser admin, String listId, int page);

    /** listId ichidan qidiradi; natija yangi ro'yxat, eskisi o'zgarmaydi. */
    CatalogPage search(AppUser admin, String listId, String query);

    Optional<String> select(AppUser admin, String listId, int index);

    Optional<AiProvider> provider(AppUser admin, String listId);
}
