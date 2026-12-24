package org.platform.life_log.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.enums.AiPurpose;
import org.platform.life_log.payload.ai.AiCompletion;
import org.platform.life_log.payload.records.ModelSelection;
import org.platform.life_log.payload.records.UsageRecord;
import org.platform.life_log.service.contract.AiUsageService;
import org.platform.life_log.service.contract.PriceService;
import org.platform.life_log.service.contract.UserService;
import org.platform.life_log.support.AbstractIntegrationTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.telegram.telegrambots.meta.api.objects.User;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 21:00
 */
class AiUsageServiceTest extends AbstractIntegrationTest {

    private static final ModelSelection MODEL = new ModelSelection(AiProvider.OPENAI, "gpt-4o", false);

    @Autowired
    AiUsageService usage;

    @Autowired
    PriceService prices;

    @Autowired
    UserService userService;

    @Autowired
    JdbcClient jdbc;

    AppUser user;

    @BeforeEach
    void reset() {
        // app_user CASCADE ai_usage_log'ni ham tozalaydi
        jdbc.sql("TRUNCATE app_user CASCADE").update();
        jdbc.sql("DELETE FROM ai_model_price").update();
        user = userService.upsertFromTelegram(User.builder().id(100L).firstName("Ali").isBot(false).build()).user();
    }

    @Test
    void usage_prefersReportedCost_elsePrice_elseNull() {
        usage.record(record(new AiCompletion("t", 1000, 500, new BigDecimal("0.123"), 250)));
        usage.record(record(new AiCompletion("t", 1000, 500, null, 300)));
        prices.saveManual(AiProvider.OPENAI, "gpt-4o", new BigDecimal("2.5"), BigDecimal.TEN,
                LocalDate.of(2020, 1, 1), user);
        usage.record(record(new AiCompletion("t", 1000, 500, null, 300)));
        // ai_usage_log.meal_id endi meal'ga FK: haqiqiy ovqat kerak
        long mealId = jdbc.sql("""
                INSERT INTO meal (user_id, status, meal_type, input_type, eaten_at, local_date, created_at, updated_at)
                VALUES (?, 'DRAFT', 'LUNCH', 'TEXT', now(), current_date, now(), now())
                RETURNING id
                """)
                .param(user.getId())
                .query(Long.class)
                .single();
        usage.record(new UsageRecord(user, MODEL, AiPurpose.ANALYZE, null, false, "TIMEOUT", mealId));

        List<Map<String, Object>> rows = jdbc.sql("SELECT * FROM ai_usage_log ORDER BY id").query().listOfRows();
        assertThat(rows).hasSize(4);
        assertThat((BigDecimal) rows.get(0).get("cost_usd")).isEqualByComparingTo("0.123");
        assertThat(rows.get(0))
                .containsEntry("user_id", user.getId())
                .containsEntry("provider", "OPENAI")
                .containsEntry("model", "gpt-4o")
                .containsEntry("purpose", "ANALYZE")
                .containsEntry("input_tokens", 1000)
                .containsEntry("output_tokens", 500)
                .containsEntry("latency_ms", 250L)
                .containsEntry("success", true);
        assertThat(rows.get(1).get("cost_usd")).isNull();
        assertThat((BigDecimal) rows.get(2).get("cost_usd")).isEqualByComparingTo("0.0075");
        assertThat(rows.get(3))
                .containsEntry("success", false)
                .containsEntry("error_code", "TIMEOUT")
                .containsEntry("meal_id", mealId)
                .containsEntry("input_tokens", 0)
                .containsEntry("latency_ms", 0L);
        assertThat(rows.get(3).get("cost_usd")).isNull();
    }

    private UsageRecord record(AiCompletion completion) {
        return new UsageRecord(user, MODEL, AiPurpose.ANALYZE, completion, true, null, null);
    }
}
