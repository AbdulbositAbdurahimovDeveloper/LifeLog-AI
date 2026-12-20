package org.platform.life_log.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldNameConstants;
import org.platform.life_log.enums.AiProvider;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 20:00
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "ai_settings_change")
@FieldNameConstants
public class AiSettingsChange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // null — o'zgartirgan admin keyin o'chirilgan
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "changed_by")
    private AppUser changedBy;

    @Enumerated(EnumType.STRING)
    private AiProvider oldProvider;

    private String oldModel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AiProvider newProvider;

    @Column(nullable = false)
    private String newModel;

    @Column(nullable = false)
    private Instant changedAt;
}
