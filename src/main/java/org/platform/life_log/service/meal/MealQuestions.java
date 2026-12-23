package org.platform.life_log.service.meal;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.entity.MealItem;
import org.platform.life_log.enums.GramsSource;
import org.platform.life_log.enums.MealInputType;
import org.platform.life_log.enums.QuestionType;
import org.platform.life_log.payload.ai.food.AiQuestion;
import org.platform.life_log.service.ai.food.AnalysisParser;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Ovqatning savollari. ai_raw_response'da hozirgi taomlar va ularning savollari turadi: item_index doim
 * taomning position - 1 qiymatiga teng.
 *
 * Created by: Abdulbosit
 * DateTime: 12/23/26 21:00
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MealQuestions {

    private final AnalysisParser parser;
    private final JsonMapper jsonMapper;
    private final AppProp appProp;

    /** Javob kutayotgan savol; savollar tugagan yoki chegaraga yetgan bo'lsa bo'sh. */
    public Optional<AiQuestion> current(Meal meal) {
        if (meal.getQuestionsAsked() >= appProp.getMeal().getMaxQuestions()) {
            return Optional.empty();
        }
        return stored(meal).stream().skip(meal.getQuestionIndex()).findFirst();
    }

    /**
     * Ro'yxat o'zgargach yangi savollar: faqat ishonchi past taomlar, avval kaloriyaga ko'proq ta'sir qiladigani.
     * Raund oshadi, shuning uchun eski tugma yangi savolga tegmaydi.
     */
    public void replace(Meal meal, List<AiQuestion> questions) {
        int left = Math.max(0, appProp.getMeal().getMaxQuestions() - meal.getQuestionsAsked());
        List<AiQuestion> chosen = questions.stream()
                .filter(q -> needed(meal, q))
                .sorted(Comparator.comparingInt((AiQuestion q) -> -uncertainKcal(meal, q))
                        .thenComparingInt(AiQuestion::itemIndex))
                .limit(left)
                .toList();
        meal.setAiRawResponse(json(meal, chosen));
        meal.setClarificationRound(meal.getClarificationRound() + 1);
        meal.setQuestionIndex(0);
    }

    /** Joriy savolga javob berildi yoki u o'tkazib yuborildi. */
    public void advance(Meal meal) {
        meal.setQuestionIndex(meal.getQuestionIndex() + 1);
        meal.setQuestionsAsked(meal.getQuestionsAsked() + 1);
        skipNeedless(meal);
    }

    /** Endi so'rash shart bo'lmagan savollardan o'tadi (masalan gramm qo'lda kiritilgan). */
    public void skipNeedless(Meal meal) {
        List<AiQuestion> questions = stored(meal);
        int index = meal.getQuestionIndex();
        while (index < questions.size() && !needed(meal, questions.get(index))) {
            index++;
        }
        meal.setQuestionIndex(index);
    }

    /** Taom o'chirilib, qolganlari qayta raqamlangach: uning savollari ketadi, qolganlari o'z taomida qoladi. */
    public void itemRemoved(Meal meal, int position) {
        int removed = position - 1;
        replace(meal, stored(meal).stream()
                .skip(meal.getQuestionIndex())
                .filter(q -> q.itemIndex() != removed)
                .map(q -> q.itemIndex() > removed ? q.withItemIndex(q.itemIndex() - 1) : q)
                .toList());
    }

    /** AI'ga yuboriladigan hozirgi ro'yxat: foydalanuvchi tahrirlari bilan. */
    public String currentJson(Meal meal) {
        return json(meal, List.of());
    }

    private List<AiQuestion> stored(Meal meal) {
        try {
            return parser.parse(meal.getAiRawResponse()).questions();
        } catch (RuntimeException e) {
            log.debug("Questions not parsed. mealId={}", meal.getId());
            return List.of();
        }
    }

    private boolean needed(Meal meal, AiQuestion question) {
        return itemOf(meal, question)
                .filter(item -> confidence(item) < appProp.getMeal().getMinConfidence())
                .filter(item -> question.type() != QuestionType.GRAMS
                        || item.getGramsSource() == GramsSource.ESTIMATED)
                .isPresent();
    }

    private int uncertainKcal(Meal meal, AiQuestion question) {
        return itemOf(meal, question)
                .map(item -> NutritionCalculator.itemKcal(item) * (100 - confidence(item)))
                .orElse(0);
    }

    private Optional<MealItem> itemOf(Meal meal, AiQuestion question) {
        return meal.getItems().stream()
                .filter(item -> item.getPosition() == question.itemIndex() + 1)
                .findFirst();
    }

    private int confidence(MealItem item) {
        return NutritionCalculator.confidence(item.getIdentificationConfidence(), item.getPortionConfidence());
    }

    private String json(Meal meal, List<AiQuestion> questions) {
        ObjectNode root = jsonMapper.createObjectNode();
        root.put("is_food", true);
        root.put("kind", meal.getInputType() == MealInputType.LABEL ? "LABEL" : "DISH");
        ArrayNode items = root.putArray("items");
        for (MealItem item : meal.getItems()) {
            ObjectNode node = items.addObject();
            node.put("position", item.getPosition());
            node.put("name", item.getName());
            node.put("canonical_name", item.getCanonicalName());
            node.put("grams", item.getGrams());
            node.put("grams_source", item.getGramsSource().name());
            node.putObject("per_100g")
                    .put("kcal", item.getKcalPer100())
                    .put("protein", item.getProteinPer100())
                    .put("fat", item.getFatPer100())
                    .put("carbs", item.getCarbsPer100());
            node.put("identification_confidence", item.getIdentificationConfidence());
            node.put("portion_confidence", item.getPortionConfidence());
        }
        ArrayNode questionNodes = root.putArray("questions");
        for (AiQuestion question : questions) {
            ObjectNode node = questionNodes.addObject();
            node.put("item_index", question.itemIndex());
            node.put("type", question.type().name());
            node.put("text", question.text());
            question.options().forEach(node.putArray("options")::add);
            question.sizes().forEach(node.putArray("option_labels")::add);
        }
        return jsonMapper.writeValueAsString(root);
    }
}
