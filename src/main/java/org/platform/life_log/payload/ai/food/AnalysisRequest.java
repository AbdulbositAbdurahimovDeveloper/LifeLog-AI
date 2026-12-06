package org.platform.life_log.payload.ai.food;

import java.util.List;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AiPurpose;
import org.platform.life_log.payload.ai.ImageInput;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:00
 */
// images, text va context ixtiyoriy (null bo'lishi mumkin)
public record AnalysisRequest(
        AppUser user,
        List<ImageInput> images,
        String text,
        AnalysisContext context,
        AiPurpose purpose,
        Long mealId) {
}
