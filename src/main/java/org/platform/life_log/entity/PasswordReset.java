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
 * Parolni tiklash kodi. email_verification'dan alohida: bittasining kodi ikkinchisida ishlamaydi.
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/25/26 12:00
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "password_reset")
public class PasswordReset extends AbsLongEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    // kod shu manzilga ketgan: akkaunt emaili almashsa kod yaroqsiz
    @Column(nullable = false, length = 254)
    private String email;

    @Column(nullable = false, length = 100)
    private String codeHash;

    @Column(nullable = false)
    private int attempts;

    @Column(nullable = false)
    private Instant expiresAt;
}
