package org.platform.life_log.payload.api;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.platform.life_log.enums.GramsSource;
import org.platform.life_log.enums.MealInputType;
import org.platform.life_log.enums.MealStatus;
import org.platform.life_log.enums.MealType;
import org.platform.life_log.enums.QuestionType;
import org.platform.life_log.payload.records.MealTotals;
import org.platform.life_log.utils.NumberInput;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 22:30
 */
public final class MealDTO {

    private MealDTO() {
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class ResponseDTO {

        private Long id;
        private MealStatus status;
        private MealType mealType;
        private MealInputType inputType;
        private Instant eatenAt;
        private LocalDate localDate;
        private List<ItemDTO> items;
        private MealTotals totals;
        // javob kutayotgan savol, bo'lmasa null
        private QuestionDTO currentQuestion;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class ItemDTO {

        // 1 dan boshlanadi; item endpointlarida shu qiymat ishlatiladi
        private int position;
        private String name;
        private BigDecimal grams;
        private GramsSource gramsSource;
        private int kcal;
        private BigDecimal kcalPer100;
        private BigDecimal proteinPer100;
        private BigDecimal fatPer100;
        private BigDecimal carbsPer100;
        private int confidence;
        private boolean userCorrected;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class QuestionDTO {

        // javob berishda shu kalit yuboriladi; savol o'zgarsa kalit ham o'zgaradi
        private int key;
        // taom indeksi 0 dan boshlanadi (item.position - 1)
        private int itemIndex;
        private QuestionType type;
        private String text;
        private List<String> options;
        // tugma yozuvi, options bilan bir xil tartibda: "Kichik likop · 200 g"
        private List<String> optionLabels;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class TextMealDTO {

        @NotBlank
        @Size(max = 1000)
        private String text;
    }

    // optionIndex yoki text: bittasi kerak
    @Getter
    @Setter
    @NoArgsConstructor
    public static class AnswerDTO {

        @NotNull
        private Integer questionKey;

        @Min(0)
        private Integer optionIndex;

        @Size(max = 500)
        private String text;
    }

    // grams yoki name: bittasi kerak
    @Getter
    @Setter
    @NoArgsConstructor
    public static class ItemPatchDTO {

        @DecimalMin(value = "" + NumberInput.MIN_GRAMS)
        @DecimalMax(value = "" + NumberInput.MAX_GRAMS)
        private BigDecimal grams;

        @Size(max = 100)
        private String name;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class AddItemDTO {

        @NotBlank
        @Size(max = 500)
        private String text;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class MealTypeDTO {

        @NotNull
        private MealType mealType;
    }

    @Getter
    @AllArgsConstructor
    public static class PhotoDTO {

        private String url;
        private Instant expiresAt;
    }
}
