package org.platform.life_log.service.contract;

import java.util.UUID;
import org.platform.life_log.entity.AppUser;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 22:00
 */
public interface RefreshTokenService {

    /** Yangi login seansi (sessionId — yangi family) uchun refresh token; qiymat faqat shu yerda ochiq ko'rinadi. */
    String issue(AppUser u, UUID sessionId);

    /**
     * Tokenni aylantiradi: eskisi ishlatilgan deb belgilanadi, shu familyda yangisi beriladi.
     * Yaroqsiz yoki eskirgan bo'lsa UNAUTHORIZED. Ishlatilgan token 30 soniya ichida qayta kelsa yana yangisi
     * beriladi; keyinroq kelsa yoki bekor qilingan bo'lsa butun family bekor.
     */
    Rotated rotate(String refreshToken);

    /** Seansni yopadi; shu qurilmaga bildirishnoma ham bormaydi. */
    void revoke(String refreshToken);

    /** Odamning hamma seanslari va bildirishnoma qurilmalari. */
    void revokeAll(long userId);

    /** Seans yopilmagan va muddati o'tmagan. */
    boolean isActive(UUID sessionId);

    /** Odam sayt yoki ilovaga kirgan (muddati o'tmagan seansi bor). */
    boolean hasActiveSession(long userId);

    record Rotated(AppUser user, String refreshToken, UUID sessionId) {
    }
}
