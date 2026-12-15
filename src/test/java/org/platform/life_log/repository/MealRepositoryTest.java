package org.platform.life_log.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.entity.MealItem;
import org.platform.life_log.enums.GramsSource;
import org.platform.life_log.enums.MealInputType;
import org.platform.life_log.enums.MealStatus;
import org.platform.life_log.enums.MealType;
import org.platform.life_log.support.AbstractIntegrationTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;
import jakarta.persistence.EntityManager;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:00
 */
class MealRepositoryTest extends AbstractIntegrationTest {

    private static final long TELEGRAM_ID = 130_001L;

    @Autowired
    MealRepository meals;

    @Autowired
    AppUserRepository users;

    @Autowired
    org.platform.life_log.service.contract.PlanService plans;

    @Autowired
    EntityManager em;

    @Autowired
    TransactionTemplate tx;

    @Autowired
    JdbcClient jdbc;

    @AfterEach
    void cleanup() {
        jdbc.sql("""
                DELETE FROM meal_item
                WHERE meal_id IN (
                    SELECT m.id FROM meal m JOIN app_user u ON u.id = m.user_id WHERE u.telegram_id = ?)
                """)
                .param(TELEGRAM_ID)
                .update();
        jdbc.sql("DELETE FROM meal WHERE user_id IN (SELECT id FROM app_user WHERE telegram_id = ?)")
                .param(TELEGRAM_ID)
                .update();
        jdbc.sql("DELETE FROM app_user WHERE telegram_id = ?").param(TELEGRAM_ID).update();
    }

    @Test
    void meal_savedWithItems_cascade_andRawJsonRoundTrip() {
        Long mealId = tx.execute(status -> {
            AppUser user = new AppUser();
            user.setTelegramId(TELEGRAM_ID);
            user.setPlan(plans.free());
            users.save(user);

            Meal meal = new Meal();
            meal.setUser(user);
            meal.setStatus(MealStatus.DRAFT);
            meal.setMealType(MealType.LUNCH);
            meal.setInputType(MealInputType.TEXT);
            meal.setEatenAt(Instant.now());
            meal.setLocalDate(LocalDate.of(2026, 12, 6));
            meal.setAiRawResponse("{\"items\":[1,2]}");
            // ataylab teskari tartibda qo'shiladi: @OrderBy position bo'yicha tartiblashi kerak
            meal.addItem(item(2, "Guruch"));
            meal.addItem(item(1, "Go'sht"));
            return meals.save(meal).getId();
        });
        em.clear();

        tx.executeWithoutResult(status -> {
            Meal loaded = meals.findById(mealId).orElseThrow();

            assertThat(loaded.getItems()).extracting(MealItem::getName).containsExactly("Go'sht", "Guruch");
            assertThat(loaded.getQuestionIndex()).isZero();
            assertThat(loaded.isTestRun()).isFalse();
            assertThat(loaded.getAiRawResponse().replace(" ", "")).isEqualTo("{\"items\":[1,2]}");
        });
    }

    private static MealItem item(int position, String name) {
        MealItem item = new MealItem();
        item.setPosition(position);
        item.setName(name);
        item.setCanonicalName(name.toLowerCase());
        item.setGrams(new BigDecimal("100"));
        item.setGramsSource(GramsSource.ESTIMATED);
        item.setKcalPer100(new BigDecimal("100"));
        item.setProteinPer100(new BigDecimal("10"));
        item.setFatPer100(new BigDecimal("5"));
        item.setCarbsPer100(new BigDecimal("20"));
        item.setIdentificationConfidence(80);
        item.setPortionConfidence(70);
        return item;
    }
}
