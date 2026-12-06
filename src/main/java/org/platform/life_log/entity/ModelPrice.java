package org.platform.life_log.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldNameConstants;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.enums.PriceSource;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 21:00
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "ai_model_price")
@FieldNameConstants
public class ModelPrice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AiProvider provider;

    @Column(nullable = false)
    private String model;

    // 1 million token uchun USD
    @Column(name = "input_per_m", nullable = false)
    private BigDecimal inputPerM;

    @Column(name = "output_per_m", nullable = false)
    private BigDecimal outputPerM;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PriceSource source;

    @Column(nullable = false)
    private LocalDate effectiveFrom;

    @Column(nullable = false)
    private Instant checkedAt;
}
