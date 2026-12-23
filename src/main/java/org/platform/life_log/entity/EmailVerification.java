package org.platform.life_log.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.platform.life_log.entity.base.AbsLongEntity;

/**
 * Emailga yuborilgan, hali ishlatilmagan kod va havola. Tasdiqlangach qator o'chiriladi.
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/23/26 12:00
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "email_verification")
public class EmailVerification extends AbsLongEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Column(nullable = false, length = 254)
    private String email;

    // tasdiqlangandan keyin app_user'ga ko'chadi; null — parol o'zgarmaydi
    @Column(length = 100)
    private String passwordHash;

    @Column(nullable = false, length = 100)
    private String codeHash;

    @Column(nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(nullable = false)
    private int attempts;

    @Column(nullable = false)
    private Instant expiresAt;
}
