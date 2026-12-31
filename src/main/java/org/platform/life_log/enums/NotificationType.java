package org.platform.life_log.enums;

import java.time.Duration;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Created by: Abdulbosit
 * DateTime: 12/31/26 17:27
 */
@Getter
@RequiredArgsConstructor
public enum NotificationType {
    // kunlik eslatma: o'chiq turgan qurilma kechki eslatmani ertalab olmasin
    DAILY_REMINDER(Duration.ofHours(3)),
    // admin yuborgan e'lon yoki reklama
    ANNOUNCEMENT(Duration.ofDays(1));

    // qurilma o'chiq bo'lsa, Firebase xabarni shuncha vaqt saqlab turadi
    private final Duration pushTtl;
}
