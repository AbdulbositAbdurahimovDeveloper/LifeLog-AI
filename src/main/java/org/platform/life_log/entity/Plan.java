package org.platform.life_log.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldNameConstants;
import org.platform.life_log.entity.base.AbsLongEntity;

/**
 * Created by: Abdulbosit
 * DateTime: 12/15/26 10:00
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "plan")
@FieldNameConstants
public class Plan extends AbsLongEntity {

    public static final String FREE = "FREE";

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private int dailyTokenLimit;

    @Column(nullable = false)
    private int maxPhotosPerMessage;

    @Column(nullable = false)
    private boolean active = true;
}
