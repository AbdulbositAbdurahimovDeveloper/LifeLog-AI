package org.platform.life_log.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.records.UsageSummary;
import org.platform.life_log.repository.AiUsageLogRepository;
import org.platform.life_log.service.contract.StatsService;
import org.platform.life_log.service.contract.UserService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:10
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StatsServiceImpl implements StatsService {

    private final AiUsageLogRepository repository;
    private final UserService userService;

    @Override
    public UsageSummary forUser(
            long userId,
            LocalDate from,
            LocalDate to,
            ZoneId zone) {
        return repository.forUser(userId, start(from, zone), end(to, zone));
    }

    @Override
    public UsageSummary overall(LocalDate from, LocalDate to, ZoneId zone) {
        return repository.overall(start(from, zone), end(to, zone));
    }

    @Override
    public Map<String, UsageSummary> perModel(LocalDate from, LocalDate to, ZoneId zone) {
        Map<String, UsageSummary> result = new LinkedHashMap<>();
        for (Object[] row : repository.perModel(start(from, zone), end(to, zone))) {
            String key = ((Enum<?>) row[0]).name().toLowerCase(Locale.ROOT) + "/" + row[1];
            result.put(key, (UsageSummary) row[2]);
        }
        return result;
    }

    @Override
    public Map<AppUser, UsageSummary> topUsers(
            LocalDate from,
            LocalDate to,
            ZoneId zone,
            int limit) {
        Map<AppUser, UsageSummary> result = new LinkedHashMap<>();
        for (Object[] row : repository.topUsers(start(from, zone), end(to, zone), PageRequest.ofSize(limit))) {
            result.put(userService.get((Long) row[0]), (UsageSummary) row[1]);
        }
        return result;
    }

    private Instant start(LocalDate date, ZoneId zone) {
        return date.atStartOfDay(zone).toInstant();
    }

    private Instant end(LocalDate date, ZoneId zone) {
        return date.plusDays(1).atStartOfDay(zone).toInstant();
    }
}
