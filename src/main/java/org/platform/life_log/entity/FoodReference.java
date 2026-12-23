package org.platform.life_log.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldNameConstants;
import org.platform.life_log.entity.base.AbsLongEntity;
import org.platform.life_log.enums.FoodSource;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:00
 *
 * O'zimizning taomlar bazamiz: hozircha faqat yig'iladi, kaloriya hisobida ishlatilmaydi. Har ovqatni AI alohida
 * baholaydi va qiymatlar meal_item'da turadi. Kelajakda tekshirilgan yozuvlar AI o'rnida ishlatilishi mumkin.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "food_reference")
@FieldNameConstants
public class FoodReference extends AbsLongEntity {

    @Column(nullable = false, unique = true)
    private String canonicalName;

    @Column(nullable = false)
    private String displayName;

    @Column(name = "kcal_per100", nullable = false)
    private BigDecimal kcalPer100;

    @Column(name = "protein_per100", nullable = false)
    private BigDecimal proteinPer100;

    @Column(name = "fat_per100", nullable = false)
    private BigDecimal fatPer100;

    @Column(name = "carbs_per100", nullable = false)
    private BigDecimal carbsPer100;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FoodSource source;

    @Column(nullable = false)
    private boolean trusted;

    @Column(nullable = false)
    private int timesUsed;

    @Column(nullable = false)
    private int userCorrectedCount;

    private String lastModel;
}
