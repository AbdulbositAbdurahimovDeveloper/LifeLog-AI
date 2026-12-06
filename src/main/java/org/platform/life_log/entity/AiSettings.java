package org.platform.life_log.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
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
@Table(name = "ai_settings")
@FieldNameConstants
public class AiSettings {

    // Jadvalda doim bitta qator bor (id = 1), changelog uni yaratadi
    @Id
    private Long id;

    @Enumerated(EnumType.STRING)
    private AiProvider activeProvider;

    private String activeModel;

    @Enumerated(EnumType.STRING)
    private AiProvider candidateProvider;

    private String candidateModel;

    @Column(nullable = false)
    private boolean candidateTestOk;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by")
    private AppUser updatedBy;

    private Instant updatedAt;
}
