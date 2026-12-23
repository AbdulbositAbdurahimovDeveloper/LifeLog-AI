package org.platform.life_log.service.ai.food;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.enums.GramsSource;
import org.platform.life_log.enums.InputKind;
import org.platform.life_log.enums.MealType;
import org.platform.life_log.enums.QuestionType;
import org.platform.life_log.exception.AnalysisParseException;
import org.platform.life_log.payload.ai.food.AiQuestion;
import org.platform.life_log.payload.ai.food.AnalysisResult;
import org.platform.life_log.payload.ai.food.FoodItemEstimate;
import org.platform.life_log.payload.ai.food.Per100g;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:00
 */
@Component
@RequiredArgsConstructor
public class AnalysisParser {

    private static final BigDecimal MAX_GRAMS = BigDecimal.valueOf(5000);
    private static final BigDecimal MAX_KCAL_PER_100G = BigDecimal.valueOf(900);
    private static final BigDecimal MAX_MACRO_PER_100G = BigDecimal.valueOf(100);
    // meal_item va food_reference ustunlari: varchar(255)
    private static final int MAX_NAME = 255;
    private static final int MAX_OPTIONS = 6;
    private static final int DEFAULT_CONFIDENCE = 50;

    private final JsonMapper jsonMapper;

    public AnalysisResult parse(String raw) {
        String json = extractObject(raw);
        JsonNode root;
        try {
            root = jsonMapper.readTree(json);
        } catch (RuntimeException e) {
            // cause qo'shilmaydi: Jackson xabarida model javobidan parcha bo'ladi
            throw new AnalysisParseException("AI response is not valid JSON");
        }
        boolean isFood = root.path("is_food").asBoolean(false);
        InputKind kind = enumOf(InputKind.class, root.path("kind"), InputKind.DISH);

        // asl indeks -> tashlanmagan taomlar ro'yxatidagi indeks
        Map<Integer, Integer> indexMap = new HashMap<>();
        List<FoodItemEstimate> items = new ArrayList<>();
        int originalIndex = 0;
        for (JsonNode node : root.path("items")) {
            FoodItemEstimate item = parseItem(node);
            if (item != null) {
                indexMap.put(originalIndex, items.size());
                items.add(item);
            }
            originalIndex++;
        }
        if (isFood && items.isEmpty()) {
            throw new AnalysisParseException("AI response has no valid food items");
        }
        List<AiQuestion> questions = new ArrayList<>();
        for (JsonNode node : root.path("questions")) {
            AiQuestion question = parseQuestion(node, indexMap);
            if (question != null) {
                questions.add(question);
            }
        }
        String note = root.path("note").isString() ? root.path("note").asString() : null;
        return new AnalysisResult(isFood, kind, items, questions, note, json);
    }

    /**
     * Natijaning bir qismi (bitta ovqat): faqat indexes'dagi taomlar va ularga tegishli savollar, item_index
     * yangi tartib bo'yicha. rawJson ham shu qismdan iborat: savollar va aniqlashtirish keyin shu ovqat
     * doirasida qoladi (boshqa ovqatning taomi aralashmaydi).
     */
    public AnalysisResult subset(AnalysisResult result, List<Integer> indexes) {
        JsonNode root = jsonMapper.readTree(result.rawJson());
        // tashlanmagan taomlar tartibidagi asl JSON tugunlari va asl indeks -> shu tartibdagi indeks
        List<JsonNode> valid = new ArrayList<>();
        Map<Integer, Integer> indexMap = new HashMap<>();
        int originalIndex = 0;
        for (JsonNode node : root.path("items")) {
            if (parseItem(node) != null) {
                indexMap.put(originalIndex, valid.size());
                valid.add(node);
            }
            originalIndex++;
        }
        ObjectNode part = ((ObjectNode) root).deepCopy();
        ArrayNode items = part.putArray("items");
        indexes.forEach(i -> items.add(valid.get(i)));
        ArrayNode questions = part.putArray("questions");
        for (JsonNode node : root.path("questions")) {
            Integer validIndex = node.path("item_index").isInt() ? indexMap.get(node.path("item_index").asInt()) : null;
            int position = validIndex == null ? -1 : indexes.indexOf(validIndex);
            if (position >= 0) {
                ObjectNode question = ((ObjectNode) node).deepCopy();
                question.put("item_index", position);
                questions.add(question);
            }
        }
        return parse(jsonMapper.writeValueAsString(part));
    }

    private FoodItemEstimate parseItem(JsonNode node) {
        BigDecimal grams = decimalOf(node.path("grams"));
        JsonNode nutrition = node.path("per_100g");
        BigDecimal kcal = decimalOf(nutrition.path("kcal"));
        String name = nameOf(node.path("name"));
        if (name.isEmpty() || grams == null || kcal == null) {
            return null;
        }
        if (grams.signum() <= 0 || grams.compareTo(MAX_GRAMS) > 0) {
            return null;
        }
        if (kcal.signum() < 0 || kcal.compareTo(MAX_KCAL_PER_100G) > 0) {
            return null;
        }
        Per100g per100g = new Per100g(
                kcal,
                macroOf(nutrition.path("protein")),
                macroOf(nutrition.path("fat")),
                macroOf(nutrition.path("carbs")));
        String canonical = nameOf(node.path("canonical_name"));
        return new FoodItemEstimate(
                name,
                canonical.isEmpty() ? name.toLowerCase(Locale.ROOT) : canonical,
                grams,
                enumOf(GramsSource.class, node.path("grams_source"), GramsSource.ESTIMATED),
                per100g,
                confidenceOf(node.path("identification_confidence")),
                confidenceOf(node.path("portion_confidence")),
                enumOf(MealType.class, node.path("meal_type"), null),
                node.path("position").isInt() ? node.path("position").asInt() : null);
    }

    private AiQuestion parseQuestion(JsonNode node, Map<Integer, Integer> indexMap) {
        Integer itemIndex = node.path("item_index").isInt() ? indexMap.get(node.path("item_index").asInt()) : null;
        QuestionType type = enumOf(QuestionType.class, node.path("type"), null);
        String text = node.path("text").asString("").strip();
        if (itemIndex == null || type == null || text.isEmpty()) {
            return null;
        }
        List<String> options = new ArrayList<>();
        List<String> sizes = new ArrayList<>();
        int index = 0;
        for (JsonNode option : node.path("options")) {
            if (options.size() < MAX_OPTIONS && (option.isNumber() || option.isString())) {
                options.add(option.asString());
                sizes.add(node.path("option_labels").path(index).asString("").strip());
            }
            index++;
        }
        return new AiQuestion(itemIndex, type, text, options, sizes);
    }

    // kod to'siqlari (```) va ortiqcha matn: eng tashqi {...} olinadi
    private static String extractObject(String raw) {
        int start = raw == null ? -1 : raw.indexOf('{');
        int end = raw == null ? -1 : raw.lastIndexOf('}');
        if (start < 0 || end < start) {
            throw new AnalysisParseException("AI response has no JSON object");
        }
        return raw.substring(start, end + 1);
    }

    private static BigDecimal decimalOf(JsonNode node) {
        return node.isNumber() ? node.decimalValue() : null;
    }

    // 100 g da 0..100 g bo'lishi shart: aks holda butun javob yaroqsiz va FoodAnalyzer AI'dan qayta so'raydi
    private static BigDecimal macroOf(JsonNode node) {
        BigDecimal value = decimalOf(node);
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value.signum() < 0 || value.compareTo(MAX_MACRO_PER_100G) > 0) {
            throw new AnalysisParseException("AI response has a macro out of 0..100 per 100 g");
        }
        return value;
    }

    private static String nameOf(JsonNode node) {
        String name = node.asString("").strip();
        return name.codePointCount(0, name.length()) <= MAX_NAME
                ? name
                : name.substring(0, name.offsetByCodePoints(0, MAX_NAME)).strip();
    }

    private static int confidenceOf(JsonNode node) {
        return node.isNumber() ? Math.max(0, Math.min(100, node.asInt())) : DEFAULT_CONFIDENCE;
    }

    private static <E extends Enum<E>> E enumOf(Class<E> type, JsonNode node, E fallback) {
        if (!node.isString()) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, node.asString().strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
