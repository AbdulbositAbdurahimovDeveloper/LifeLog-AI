package org.platform.life_log.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.OptionalInt;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.UserProfile;
import org.platform.life_log.enums.ActivityLevel;
import org.platform.life_log.enums.Goal;
import org.platform.life_log.enums.Sex;
import org.platform.life_log.payload.records.ManualTargetResult;
import org.platform.life_log.repository.AppUserRepository;
import org.platform.life_log.repository.UserProfileRepository;
import org.platform.life_log.service.contract.ProfileService;
import org.platform.life_log.service.profile.NormCalculator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by: Abdulbosit
 * DateTime: 12/8/26 10:20
 */
@Service
@RequiredArgsConstructor
public class ProfileServiceImpl implements ProfileService {

    private final UserProfileRepository profileRepository;
    private final AppUserRepository userRepository;
    private final NormCalculator normCalculator;
    private final AppProp appProp;
    private final Clock clock;

    @Override
    @Transactional
    public UserProfile getOrCreate(AppUser u) {
        return load(u);
    }

    @Override
    @Transactional(readOnly = true)
    public OptionalInt dailyTarget(AppUser u) {
        return profileRepository.findByUserId(u.getId())
                .map(UserProfile::getDailyTargetKcal)
                .map(OptionalInt::of)
                .orElse(OptionalInt.empty());
    }

    @Override
    @Transactional(readOnly = true)
    public int age(UserProfile p) {
        return currentYear(userRepository.findByIdOrElseThrow(p.getUserId())) - p.getBirthYear();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isUnderage(UserProfile p) {
        return p.getBirthYear() != null && age(p) < appProp.getNorm().getMinAge();
    }

    @Override
    @Transactional
    public OptionalInt recalcTarget(AppUser u) {
        return recalc(load(u));
    }

    @Override
    @Transactional
    public ManualTargetResult setManualTarget(AppUser u, int kcal) {
        UserProfile p = load(u);
        p.setDailyTargetKcal(kcal);
        p.setTargetManual(true);
        return new ManualTargetResult(kcal < normCalculator.loseFloor(p.getSex()));
    }

    @Override
    @Transactional
    public OptionalInt clearManualTarget(AppUser u) {
        UserProfile p = load(u);
        p.setTargetManual(false);
        return recalc(p);
    }

    @Override
    @Transactional
    public void setSex(AppUser u, Sex sex) {
        load(u).setSex(sex);
    }

    @Override
    @Transactional
    public void setAge(AppUser u, int age) {
        load(u).setBirthYear(currentYear(u) - age);
    }

    @Override
    @Transactional
    public void setHeight(AppUser u, int heightCm) {
        load(u).setHeightCm(heightCm);
    }

    @Override
    @Transactional
    public void setWeight(AppUser u, BigDecimal weightKg) {
        load(u).setWeightKg(weightKg);
    }

    @Override
    @Transactional
    public void setActivity(AppUser u, ActivityLevel activity) {
        load(u).setActivity(activity);
    }

    @Override
    @Transactional
    public void setGoal(AppUser u, Goal goal) {
        load(u).setGoal(goal);
    }

    @Override
    @Transactional
    public void completeOnboarding(AppUser u) {
        load(u).setOnboardingCompleted(true);
    }

    @Override
    @Transactional
    public void setTimezone(AppUser u, String zoneId) {
        userRepository.updateTimezone(u.getId(), zoneId);
        u.setTimezone(zoneId);
    }

    @Override
    @Transactional
    public void setReminderTime(AppUser u, LocalTime time) {
        // Sekundsiz: job daqiqa boshida ishlaydi, 23:59:30 yangi kunga o'tib ketardi
        LocalTime minute = time.truncatedTo(ChronoUnit.MINUTES);
        userRepository.updateReminder(u.getId(), minute, true);
        u.setReminderTime(minute);
        u.setReminderEnabled(true);
    }

    @Override
    @Transactional
    public void enableReminder(AppUser u) {
        userRepository.updateReminder(u.getId(), u.getReminderTime(), true);
        u.setReminderEnabled(true);
    }

    @Override
    @Transactional
    public void disableReminder(AppUser u) {
        userRepository.updateReminder(u.getId(), u.getReminderTime(), false);
        u.setReminderEnabled(false);
    }

    // Tranzaksiyada yuklanadi: o'zgarishlar dirty checking bilan yoziladi, AppUser nusxasi saqlanmaydi
    private UserProfile load(AppUser u) {
        return profileRepository.findByUserId(u.getId()).orElseGet(() -> {
            profileRepository.insertIfAbsent(u.getId());
            return profileRepository.findByUserId(u.getId()).orElseThrow();
        });
    }

    private OptionalInt recalc(UserProfile p) {
        if (p.isTargetManual()) {
            return p.getDailyTargetKcal() == null ? OptionalInt.empty() : OptionalInt.of(p.getDailyTargetKcal());
        }
        OptionalInt target = OptionalInt.empty();
        if (p.getSex() != null
                && p.getBirthYear() != null
                && p.getHeightCm() != null
                && p.getWeightKg() != null
                && p.getActivity() != null
                && p.getGoal() != null) {
            target = normCalculator.calculate(
                    p.getSex(),
                    age(p),
                    p.getHeightCm(),
                    p.getWeightKg(),
                    p.getActivity(),
                    p.getGoal());
        }
        p.setDailyTargetKcal(target.isPresent() ? target.getAsInt() : null);
        return target;
    }

    private int currentYear(AppUser u) {
        return clock.instant().atZone(ZoneId.of(u.getTimezone())).getYear();
    }
}
