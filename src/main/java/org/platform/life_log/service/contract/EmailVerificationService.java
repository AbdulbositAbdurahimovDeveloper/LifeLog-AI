package org.platform.life_log.service.contract;

import org.platform.life_log.entity.AppUser;

/**
 * Created by: Abdulbosit
 * DateTime: 12/23/26 12:00
 */
public interface EmailVerificationService {

    /** SMTP sozlanmagan bo'lsa MAIL_NOT_CONFIGURED (503). */
    void requireConfigured();

    /**
     * Yangi kod va havola yuboradi, eskisi ishlamay qoladi. passwordHash tasdiqlangandan keyingina akkauntga yoziladi,
     * null bo'lsa akkauntdagi parol o'zgarmaydi.
     * Tranzaksiya ichida chaqirilmaydi: SMTP javobi kutiladi.
     */
    void send(AppUser user, String email, String passwordHash);

    /** Kodni qayta yuboradi; oldingi so'rovdagi parol saqlanib qoladi. */
    void resend(AppUser user);

    /** Kod to'g'ri bo'lsa email va parolni akkauntga yozadi, aks holda VERIFICATION_CODE_INVALID (400). */
    AppUser confirmCode(long userId, String code);

    AppUser confirmLink(String token);
}
