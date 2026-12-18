package org.platform.life_log.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldNameConstants;

/**
 * Created by: Abdulbosit
 * DateTime: 12/15/26 10:00
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "app_setting")
@FieldNameConstants
public class AppSetting {

    @Id
    @Column(name = "setting_key")
    private String key;

    @Column(nullable = false)
    private String value;

    @Column(nullable = false)
    private Instant updatedAt;
}
