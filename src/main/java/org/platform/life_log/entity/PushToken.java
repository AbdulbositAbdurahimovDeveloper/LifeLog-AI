package org.platform.life_log.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldNameConstants;
import org.platform.life_log.entity.base.AbsLongEntity;
import org.platform.life_log.enums.PushPlatform;

/**
 * Bildirishnoma yoqilgan bitta qurilma (brauzer yoki ilova). Bir odamda bir nechta bo'lishi mumkin.
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/31/26 17:56
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "push_token")
@FieldNameConstants
public class PushToken extends AbsLongEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    // login seansi (RefreshToken.familyId): bitta seans — bitta qurilma. Chiqilganda yozuv shu orqali o'chiriladi
    @Column(nullable = false)
    private UUID sessionId;

    // Firebase bergan qurilma manzili; logga yozilmaydi. Qurilmada boshqa odam kirsa, yozuv unga o'tadi
    @Column(nullable = false, unique = true, length = 512)
    private String token;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private PushPlatform platform;

    // sayt yoki ilova oxirgi marta ochilgan vaqt: uzoq ochilmagan qurilma o'chiriladi
    @Column(nullable = false)
    private Instant lastSeenAt;
}
