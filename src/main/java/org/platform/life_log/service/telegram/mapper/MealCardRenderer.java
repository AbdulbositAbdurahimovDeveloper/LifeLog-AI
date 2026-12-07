package org.platform.life_log.service.telegram.mapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.entity.MealItem;
import org.platform.life_log.enums.GramsSource;
import org.platform.life_log.enums.QuestionType;
import org.platform.life_log.payload.ai.food.AiQuestion;
import org.platform.life_log.payload.records.MealTotals;
import org.platform.life_log.payload.telegram.RenderedCard;
import org.platform.life_log.service.ai.food.AnalysisParser;
import org.platform.life_log.service.meal.NutritionCalculator;
import org.platform.life_log.service.telegram.util.ButtonStyle;
import org.platform.life_log.service.telegram.util.CallbackData;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:59
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MealCardRenderer {

    private static final int ROW_SIZE = 3;
    private static final String MEAL = "m";

    private final AnalysisParser parser;
    private final Msg msg;

    public RenderedCard render(Meal meal) {
        Optional<AiQuestion> question = currentQuestion(meal);
        List<String> lines = detailLines(meal);
        // Bir xabardan bir necha ovqat chiqishi mumkin: har karta qaysi ovqatligini aytadi
        if (meal.getMealType() != null) {
            lines.add(0, msg.t("meal.type." + meal.getMealType().name()));
        }
        if (meal.isTestRun()) {
            lines.add(msg.t("meal.test_tag", String.valueOf(meal.getProvider()).toLowerCase(), meal.getModel()));
        }
        question.ifPresent(q -> {
            lines.add("");
            lines.add(msg.t("meal.question", q.text()));
        });
        InlineKeyboardMarkup keyboard = InlineKeyboardMarkup.builder()
                .keyboard(keyboardRows(meal, question))
                .build();
        return new RenderedCard(String.join("\n", lines), keyboard);
    }

    /** Karta matni: taom qatorlari va jami (savol va tugmalarsiz). */
    public String details(Meal meal) {
        return String.join("\n", detailLines(meal));
    }

    /** Javob berilmagan joriy savol: savollar ai_raw_response'dan olinadi. */
    public Optional<AiQuestion> currentQuestion(Meal meal) {
        try {
            List<AiQuestion> questions = parser.parse(meal.getAiRawResponse()).questions();
            return meal.getQuestionIndex() < questions.size()
                    ? Optional.of(questions.get(meal.getQuestionIndex()))
                    : Optional.empty();
        } catch (RuntimeException e) {
            log.debug("Questions not parsed. mealId={}", meal.getId());
            return Optional.empty();
        }
    }

    public String itemLine(MealItem item) {
        return msg.t(
                "meal.item_line",
                item.getName(),
                item.getGramsSource() == GramsSource.ESTIMATED ? "~" : "",
                item.getGrams().stripTrailingZeros().toPlainString(),
                String.valueOf(NutritionCalculator.itemKcal(item)),
                String.valueOf(NutritionCalculator.confidence(
                        item.getIdentificationConfidence(),
                        item.getPortionConfidence())));
    }

    private List<String> detailLines(Meal meal) {
        List<String> lines = new ArrayList<>(meal.getItems().stream()
                .map(this::itemLine)
                .toList());
        lines.add("");
        lines.add(totalsLine(meal));
        return lines;
    }

    private String totalsLine(Meal meal) {
        MealTotals totals = NutritionCalculator.totals(meal.getItems());
        return msg.t(
                "meal.totals",
                String.valueOf(totals.kcal()),
                String.valueOf(totals.protein()),
                String.valueOf(totals.fat()),
                String.valueOf(totals.carbs()));
    }

    private List<InlineKeyboardRow> keyboardRows(Meal meal, Optional<AiQuestion> question) {
        List<InlineKeyboardRow> rows = new ArrayList<>();
        long id = meal.getId();
        // Tur raqami qIdx'ga kiradi: eski turdagi tugma yangi savolga tegmasin
        int qIdx = meal.getClarificationRound() * 100 + meal.getQuestionIndex();
        question.ifPresent(q -> rows.addAll(questionRows(q, id, qIdx)));
        rows.add(new InlineKeyboardRow(
                ButtonStyle.success(button(msg.t("meal.btn.confirm"), CallbackData.of(MEAL, "y", id))),
                button(msg.t("meal.btn.edit"), CallbackData.of("e", MEAL, id)),
                ButtonStyle.danger(button(msg.t("meal.btn.cancel"), CallbackData.of(MEAL, "n", id)))));
        return rows;
    }

    private List<InlineKeyboardRow> questionRows(AiQuestion q, long id, int qIdx) {
        List<InlineKeyboardRow> rows = new ArrayList<>();
        if (q.type() != QuestionType.TEXT) {
            List<InlineKeyboardButton> options = IntStream.range(0, q.options().size())
                    .mapToObj(i -> button(optionLabel(q, i), optionData(id, qIdx, i)))
                    .toList();
            for (int i = 0; i < options.size(); i += ROW_SIZE) {
                rows.add(new InlineKeyboardRow(options.subList(i, Math.min(i + ROW_SIZE, options.size()))));
            }
        }
        String otherKey = q.type() == QuestionType.TEXT ? "meal.btn.write_answer" : "meal.btn.other";
        InlineKeyboardRow extra = new InlineKeyboardRow(button(msg.t(otherKey), questionData("o", id, qIdx)));
        if (q.type() != QuestionType.CHOICE) {
            extra.add(button(msg.t("meal.btn.dont_know"), questionData("x", id, qIdx)));
        }
        rows.add(extra);
        return rows;
    }

    private String optionLabel(AiQuestion q, int i) {
        String option = q.options().get(i);
        return q.type() == QuestionType.GRAMS ? msg.t("meal.btn.grams", option) : option;
    }

    private CallbackData optionData(long id, int qIdx, int optIdx) {
        return CallbackData.of(
                MEAL,
                "q",
                id,
                qIdx,
                optIdx);
    }

    private CallbackData questionData(String action, long id, int qIdx) {
        return CallbackData.of(
                MEAL,
                action,
                id,
                qIdx);
    }

    private InlineKeyboardButton button(String label, CallbackData data) {
        return InlineKeyboardButton.builder()
                .text(label)
                .callbackData(data.encode())
                .build();
    }
}
