package org.platform.life_log.payload.ai.food;

import java.util.List;
import java.util.stream.IntStream;
import org.platform.life_log.enums.QuestionType;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:00
 */
// options: GRAMS uchun ham matn ko'rinishida ("300")
// sizes: options bilan bir xil sonda, "Kichik likop" kabi; AI bermagan bo'lsa bo'sh matn
public record AiQuestion(int itemIndex, QuestionType type, String text, List<String> options, List<String> sizes) {

    /** Tugmalar yozuvi, options bilan bir xil tartibda: "Kichik likop · 200 g", "200 g" yoki variantning o'zi. */
    public List<String> optionLabels() {
        if (type != QuestionType.GRAMS) {
            return options;
        }
        return IntStream.range(0, options.size())
                .mapToObj(i -> (sizes.get(i).isEmpty() ? "" : sizes.get(i) + " · ") + options.get(i) + " g")
                .toList();
    }

    public AiQuestion withItemIndex(int index) {
        return new AiQuestion(index, type, text, options, sizes);
    }
}
