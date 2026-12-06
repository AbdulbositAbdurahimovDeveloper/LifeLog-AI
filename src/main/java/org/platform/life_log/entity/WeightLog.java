package org.platform.life_log.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldNameConstants;
import org.platform.life_log.entity.base.AbsLongEntity;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 20:10
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "weight_log")
@FieldNameConstants
public class WeightLog extends AbsLongEntity {

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal weightKg;

    @Column(nullable = false)
    private Instant loggedAt;
}
