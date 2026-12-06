package org.platform.life_log.service.contract;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.records.UsageSummary;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:10
 */
public interface StatsService {

    UsageSummary forUser(
            long userId,
            LocalDate from,
            LocalDate to,
            ZoneId zone);

    UsageSummary overall(LocalDate from, LocalDate to, ZoneId zone);

    // Kalit "provider/model" (provayder kichik harfda)
    Map<String, UsageSummary> perModel(LocalDate from, LocalDate to, ZoneId zone);

    // Xarajat kamayish tartibida (LinkedHashMap)
    Map<AppUser, UsageSummary> topUsers(
            LocalDate from,
            LocalDate to,
            ZoneId zone,
            int limit);
}
