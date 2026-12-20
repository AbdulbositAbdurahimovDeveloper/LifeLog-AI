package org.platform.life_log.service;

import java.time.Instant;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.records.DailyStat;
import org.platform.life_log.payload.records.UsageSummary;
import org.platform.life_log.repository.AiUsageLogRepository;
import org.platform.life_log.repository.AppUserRepository;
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
    private final AppUserRepository userRepository;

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
    public List<DailyStat> daily(LocalDate from, LocalDate to, ZoneId zone) {
        Instant start = start(from, zone);
        Instant end = end(to, zone);
        Map<LocalDate, Object[]> usage = new HashMap<>();
        for (Object[] row : repository.daily(zone.getId(), start, end)) {
            usage.put(date(row[0]), row);
        }
        Map<LocalDate, Long> signups = new HashMap<>();
        for (Object[] row : userRepository.signupsPerDay(zone.getId(), start, end)) {
            signups.put(date(row[0]), ((Number) row[1]).longValue());
        }
        List<DailyStat> result = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            Object[] r = usage.get(d);
            long newUsers = signups.getOrDefault(d, 0L);
            result.add(r == null
                    ? new DailyStat(d, 0, 0, 0, null, 0, newUsers)
                    : new DailyStat(d, ((Number) r[1]).longValue(), ((Number) r[2]).longValue(),
                            ((Number) r[3]).longValue(), (BigDecimal) r[4], ((Number) r[5]).longValue(), newUsers));
        }
        return result;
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

    private static LocalDate date(Object value) {
        return value instanceof java.sql.Date d ? d.toLocalDate() : LocalDate.parse(value.toString());
    }

    private Instant start(LocalDate date, ZoneId zone) {
        return date.atStartOfDay(zone).toInstant();
    }

    private Instant end(LocalDate date, ZoneId zone) {
        return date.plusDays(1).atStartOfDay(zone).toInstant();
    }
}
