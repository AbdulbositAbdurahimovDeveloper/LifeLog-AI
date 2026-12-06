package org.platform.life_log.payload.ai.food;

import java.util.List;
import org.platform.life_log.enums.QuestionType;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:00
 */
// options: GRAMS uchun ham matn ko'rinishida ("300")
public record AiQuestion(int itemIndex, QuestionType type, String text, List<String> options) {
}
