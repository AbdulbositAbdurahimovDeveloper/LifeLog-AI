package org.platform.life_log.service.contract;

import java.time.Instant;
import java.util.List;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.Role;
import org.platform.life_log.payload.records.PeopleCounts;
import org.platform.life_log.payload.records.UpsertResult;
import org.springframework.data.domain.Page;
import org.telegram.telegrambots.meta.api.objects.User;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 18:22
 */
public interface UserService {

    /** Username doim Telegram'dan yangilanadi; ism va familiya faqat ism hali bo'sh bo'lsa olinadi. */
    UpsertResult upsertFromTelegram(User tg);

    AppUser get(long userId);

    boolean isEnvAdmin(AppUser user);

    List<AppUser> admins();

    AppUser approve(long userId, AppUser admin);

    AppUser reject(long userId, AppUser admin);

    /**
     * Bot va web uchun yagona yo'l: jurnalga yozadi, bloklaganda seanslarni bekor qiladi. Env-adminni, o'zini va
     * oxirgi adminni ADMIN'dan tushirib bo'lmaydi (IllegalRoleChangeException).
     */
    AppUser changeRole(long userId, Role role, AppUser admin);

    void touch(AppUser user);

    Page<AppUser> list(int page, int size);

    /** activeSince: bugun boshlangan payt; joinedSince: 7 kun oldin. */
    PeopleCounts counts(Instant activeSince, Instant joinedSince);

    /** limit null: alohida limit olib tashlanadi. Jurnalga yoziladi. */
    void setDailyLimit(long userId, Integer limit, AppUser admin);
}
