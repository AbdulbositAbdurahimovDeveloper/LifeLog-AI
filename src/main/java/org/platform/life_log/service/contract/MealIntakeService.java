package org.platform.life_log.service.contract;

import java.util.List;
import org.platform.life_log.entity.AppUser;
import org.telegram.telegrambots.meta.api.objects.photo.PhotoSize;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:59
 */
public interface MealIntakeService {

    void processPhotos(
            AppUser u,
            long chatId,
            String mediaGroupId,
            List<List<PhotoSize>> photos,
            String caption);

    void processText(AppUser u, long chatId, String text);
}
