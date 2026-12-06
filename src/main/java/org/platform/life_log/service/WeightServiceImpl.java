package org.platform.life_log.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.UserProfile;
import org.platform.life_log.entity.WeightLog;
import org.platform.life_log.payload.records.WeightPoint;
import org.platform.life_log.payload.records.WeightProgress;
import org.platform.life_log.repository.WeightLogRepository;
import org.platform.life_log.service.contract.ProfileService;
import org.platform.life_log.service.contract.WeightService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 20:10
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WeightServiceImpl implements WeightService {

    private static final BigDecimal MIN_KG = BigDecimal.valueOf(25);
    private static final BigDecimal MAX_KG = BigDecimal.valueOf(300);
    private static final Duration WEEK = Duration.ofDays(7);

    private final WeightLogRepository repository;
    private final ProfileService profileService;
    private final Clock clock;

    @Override
    @Transactional
    public WeightProgress log(AppUser u, BigDecimal kg) {
        if (kg.compareTo(MIN_KG) < 0 || kg.compareTo(MAX_KG) > 0) {
            throw new IllegalArgumentException("weight out of range");
        }
        Instant now = Instant.now(clock);
        seedOnboardingWeight(u);
        // Avval o'qiladi, so'ng yoziladi: birinchi yozuvda "boshidan" o'zgarish null bo'lsin
        BigDecimal first = repository.findFirstByUserIdOrderByLoggedAtAsc(u.getId())
                .map(WeightLog::getWeightKg)
                .orElse(null);
        BigDecimal weekAgo = repository
                .findFirstByUserIdAndLoggedAtLessThanEqualOrderByLoggedAtDesc(
                        u.getId(),
                        now.minus(WEEK))
                .map(WeightLog::getWeightKg)
                .orElse(null);
        repository.save(new WeightLog(
                u.getId(),
                kg,
                now));
        profileService.setWeight(u, kg);
        log.info("Weight logged. userId={}", u.getId());
        return new WeightProgress(
                kg,
                diff(kg, first),
                diff(kg, weekAgo),
                profileService.recalcTarget(u));
    }

    @Override
    @Transactional(readOnly = true)
    public List<WeightPoint> history(AppUser u, int days) {
        ZoneId zone = ZoneId.of(u.getTimezone());
        Instant from = Instant.now(clock).minus(Duration.ofDays(days));
        Map<LocalDate, BigDecimal> perDay = new LinkedHashMap<>();
        // Vaqt bo'yicha o'sish tartibida: bir kundagi keyingi yozuv oldingisini almashtiradi
        repository.findByUserIdAndLoggedAtGreaterThanEqualOrderByLoggedAtAsc(u.getId(), from)
                .forEach(w -> perDay.put(w.getLoggedAt().atZone(zone).toLocalDate(), w.getWeightKg()));
        return perDay.entrySet().stream()
                .map(e -> new WeightPoint(e.getKey(), e.getValue()))
                .toList();
    }

    // Onboarding faqat profil vaznini yozadi: boshlang'ich vazn "boshidan" o'zgarish uchun baza bo'lsin
    private void seedOnboardingWeight(AppUser u) {
        if (repository.existsByUserId(u.getId())) {
            return;
        }
        UserProfile profile = profileService.getOrCreate(u);
        if (profile.getWeightKg() != null) {
            repository.save(new WeightLog(
                    u.getId(),
                    profile.getWeightKg(),
                    profile.getUpdatedAt()));
        }
    }

    private BigDecimal diff(BigDecimal current, BigDecimal base) {
        return base == null ? null : current.subtract(base);
    }
}
