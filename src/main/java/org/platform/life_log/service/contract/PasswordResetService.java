package org.platform.life_log.service.contract;

import org.platform.life_log.entity.AppUser;

/**
 * Created by: Abdulbosit
 * DateTime: 12/25/26 12:00
 */
public interface PasswordResetService {

    /** SMTP sozlanmagan bo'lsa MAIL_NOT_CONFIGURED (503). */
    void requireConfigured();

    /** Akkaunt bo'lsa kod yuboradi. Fonda ishlaydi: javob vaqti va xatosi akkaunt borligini oshkor qilmasin. */
    void request(String email);

    /** Kod to'g'ri bo'lsa parolni almashtiradi va barcha seanslarni bekor qiladi. */
    AppUser reset(String email, String code, String newPassword);
}
