package org.platform.life_log.service.ai.food;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.platform.life_log.enums.GramsSource;
import org.platform.life_log.enums.InputKind;
import org.platform.life_log.enums.QuestionType;
import org.platform.life_log.exception.AnalysisParseException;
import org.platform.life_log.payload.ai.food.AnalysisResult;
import tools.jackson.databind.json.JsonMapper;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:30
 */
class AnalysisParserTest {

    private final AnalysisParser parser = new AnalysisParser(JsonMapper.builder().build());

    private static String item(String grams, String kcal, String confidence) {
        return """
                {"name":"Palov","canonical_name":"plov","grams":%s,"grams_source":"ESTIMATED",
                 "per_100g":{"kcal":%s,"protein":5,"fat":7,"carbs":20},
                 "identification_confidence":%s,"portion_confidence":45}"""
                .formatted(grams, kcal, confidence);
    }

    private static String food(String items, String questions) {
        return """
                {"is_food":true,"kind":"DISH","items":[%s],"questions":[%s],"note":"izoh"}"""
                .formatted(items, questions);
    }

    @Test
    void stripsCodeFences() {
        AnalysisResult result = parser.parse("Mana:\n```json\n" + food(item("300", "160", "85"), "") + "\n```\n");

        assertThat(result.isFood()).isTrue();
        assertThat(result.kind()).isEqualTo(InputKind.DISH);
        assertThat(result.note()).isEqualTo("izoh");
        assertThat(result.rawJson()).startsWith("{").endsWith("}");
        assertThat(result.items()).singleElement().satisfies(i -> {
            assertThat(i.canonicalName()).isEqualTo("plov");
            assertThat(i.grams()).isEqualByComparingTo("300");
            assertThat(i.gramsSource()).isEqualTo(GramsSource.ESTIMATED);
            assertThat(i.per100g().kcal()).isEqualByComparingTo("160");
        });
    }

    @Test
    void clampsConfidence() {
        AnalysisResult result = parser.parse(food(item("300", "160", "250"), ""));

        assertThat(result.items().get(0).identificationConfidence()).isEqualTo(100);
        assertThat(parser.parse(food(item("300", "160", "-5"), "")).items().get(0).identificationConfidence())
                .isZero();
    }

    @Test
    void dropsItemGramsOver5000_orKcalOver900() {
        String items = String.join(",",
                item("5001", "160", "80"),
                item("0", "160", "80"),
                item("300", "901", "80"),
                item("300", "160", "80"));

        assertThat(parser.parse(food(items, "")).items()).hasSize(1);
    }

    @Test
    void dropsQuestionWithBadIndex_trimsOptionsTo6() {
        String questions = """
                {"item_index":3,"type":"TEXT","text":"Yomon indeks","options":[]},
                {"item_index":0,"type":"GRAMS","text":"Qancha?","options":[100,200,300,400,500,600,700,800]}""";

        AnalysisResult result = parser.parse(food(item("300", "160", "80"), questions));

        assertThat(result.questions()).singleElement().satisfies(q -> {
            assertThat(q.type()).isEqualTo(QuestionType.GRAMS);
            assertThat(q.options()).containsExactly("100", "200", "300", "400", "500", "600");
        });
    }

    @Test
    void notFood_allowsEmptyItems() {
        AnalysisResult result = parser.parse("{\"is_food\":false,\"items\":[],\"note\":\"Bu ovqat emas\"}");

        assertThat(result.isFood()).isFalse();
        assertThat(result.items()).isEmpty();
    }

    @Test
    void foodWithoutValidItems_throws() {
        assertThatThrownBy(() -> parser.parse(food(item("9000", "160", "80"), "")))
                .isInstanceOf(AnalysisParseException.class);
        assertThatThrownBy(() -> parser.parse("bu JSON emas")).isInstanceOf(AnalysisParseException.class);
    }
}
