package org.platform.life_log.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldNameConstants;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.platform.life_log.enums.AdminAction;

/**
 * Admin amallari jurnali. adminId/targetUserId bog'lanish emas: odam o'chirilganda DB ularni NULL qiladi.
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/20/26 10:00
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "admin_audit_log")
@FieldNameConstants
public class AdminAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long adminId;

    private Long targetUserId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private AdminAction action;

    // nima o'zgargan (eski/yangi qiymat); parol va token hech qachon yozilmaydi
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> details;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}
