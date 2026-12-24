package org.platform.life_log.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.payload.ai.ModelInfo;
import org.platform.life_log.payload.records.Price;
import org.platform.life_log.service.contract.PriceService;
import org.platform.life_log.support.AbstractIntegrationTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 21:00
 */
class PriceServiceTest extends AbstractIntegrationTest {

    private static final LocalDate DAY1 = LocalDate.of(2026, 12, 1);
    private static final LocalDate DAY2 = DAY1.plusDays(1);
    private static final LocalDate DAY3 = DAY1.plusDays(2);

    @Autowired
    PriceService prices;

    @Autowired
    JdbcClient jdbc;

    @BeforeEach
    void reset() {
        jdbc.sql("DELETE FROM ai_model_price").update();
    }

    @Test
    void sync_insertsOnlyWhenChanged_keepsHistory() {
        List<ModelInfo> catalog = List.of(info("openai/gpt-4o", "2.5", "10"), info("google/gemini-x", "0.3", "2.5"));

        assertThat(prices.syncFromOpenRouter(catalog, DAY1)).isEqualTo(2);
        assertThat(count()).isEqualTo(2);

        assertThat(prices.syncFromOpenRouter(catalog, DAY2)).isZero();
        assertThat(count()).isEqualTo(2);

        List<ModelInfo> changed = List.of(info("openai/gpt-4o", "5", "10"), info("google/gemini-x", "0.3", "2.5"));
        assertThat(prices.syncFromOpenRouter(changed, DAY3)).isEqualTo(1);
        assertThat(count()).isEqualTo(3);
        assertThat(prices.priceFor(AiProvider.OPENROUTER, "openai/gpt-4o", DAY2).orElseThrow().inputPerM())
                .isEqualByComparingTo("2.5");
        assertThat(prices.priceFor(AiProvider.OPENROUTER, "openai/gpt-4o", DAY3).orElseThrow().inputPerM())
                .isEqualByComparingTo("5");
    }

    @Test
    void sync_skipsVariableAndMissingPrices_andUpdatesSameDayRow() {
        List<ModelInfo> catalog = List.of(info("openrouter/auto", "-1", "-1"), info("m/none", null, null));
        assertThat(prices.syncFromOpenRouter(catalog, DAY1)).isZero();
        assertThat(count()).isZero();

        prices.syncFromOpenRouter(List.of(info("m/a", "1", "2")), DAY1);
        assertThat(prices.syncFromOpenRouter(List.of(info("m/a", "3", "2")), DAY1)).isZero();

        assertThat(count()).isEqualTo(1);
        assertThat(prices.priceFor(AiProvider.OPENROUTER, "m/a", DAY1).orElseThrow().inputPerM())
                .isEqualByComparingTo("3");
    }

    @Test
    void priceFor_directFallsBackToMappedOpenRouter_manualWins_latestOnOrBeforeDate() {
        prices.syncFromOpenRouter(List.of(info("openai/gpt-4o", "2.5", "10")), DAY1);

        Price viaOpenRouter = prices.priceFor(AiProvider.OPENAI, "gpt-4o", DAY2).orElseThrow();
        assertThat(viaOpenRouter.inputPerM()).isEqualByComparingTo("2.5");
        assertThat(viaOpenRouter.source()).isEqualTo("OPENROUTER");
        assertThat(prices.priceFor(AiProvider.OPENAI, "gpt-4o", DAY1.minusDays(1))).isEmpty();

        prices.saveManual(AiProvider.OPENAI, "gpt-4o", new BigDecimal("1"), new BigDecimal("4"), DAY2, new AppUser());
        prices.saveManual(AiProvider.OPENAI, "gpt-4o", new BigDecimal("1.5"), new BigDecimal("4"), DAY2, new AppUser());

        Price manual = prices.priceFor(AiProvider.OPENAI, "gpt-4o", DAY3).orElseThrow();
        assertThat(manual.inputPerM()).isEqualByComparingTo("1.5");
        assertThat(manual.source()).isEqualTo("ADMIN");
        assertThat(prices.priceFor(AiProvider.OPENAI, "gpt-4o", DAY1).orElseThrow().source())
                .isEqualTo("OPENROUTER");
    }

    private int count() {
        return jdbc.sql("SELECT count(*) FROM ai_model_price").query(Integer.class).single();
    }

    private static ModelInfo info(String id, String in, String out) {
        return new ModelInfo(id, id, null, in == null ? null : new BigDecimal(in),
                out == null ? null : new BigDecimal(out));
    }
}
