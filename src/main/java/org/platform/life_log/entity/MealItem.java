package org.platform.life_log.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldNameConstants;
import org.platform.life_log.entity.base.AbsLongEntity;
import org.platform.life_log.enums.GramsSource;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:00
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "meal_item")
@FieldNameConstants
public class MealItem extends AbsLongEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "meal_id", nullable = false)
    private Meal meal;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String canonicalName;

    @Column(nullable = false)
    private BigDecimal grams;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GramsSource gramsSource;

    // AI bergan qiymatlarning nusxasi
    @Column(name = "kcal_per100", nullable = false)
    private BigDecimal kcalPer100;

    @Column(name = "protein_per100", nullable = false)
    private BigDecimal proteinPer100;

    @Column(name = "fat_per100", nullable = false)
    private BigDecimal fatPer100;

    @Column(name = "carbs_per100", nullable = false)
    private BigDecimal carbsPer100;

    @Column(nullable = false)
    private int identificationConfidence;

    @Column(nullable = false)
    private int portionConfidence;

    @Column(nullable = false)
    private boolean userCorrected;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "food_reference_id")
    private FoodReference foodReference;
}
