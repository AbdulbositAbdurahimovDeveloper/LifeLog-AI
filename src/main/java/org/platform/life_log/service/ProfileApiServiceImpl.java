package org.platform.life_log.service;

import java.math.BigDecimal;
import java.time.DateTimeException;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.UserProfile;
import org.platform.life_log.exception.ErrorMessageException;
import org.platform.life_log.mapper.ProfileMapper;
import org.platform.life_log.payload.api.ProfileDTO;
import org.platform.life_log.service.contract.DailyLimitService;
import org.platform.life_log.service.contract.PlanService;
import org.platform.life_log.service.contract.ProfileApiService;
import org.platform.life_log.service.contract.ProfileService;
import org.platform.life_log.service.contract.WeightService;
import org.platform.life_log.utils.ProfileLimits;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 23:00
 */
@Service
@RequiredArgsConstructor
public class ProfileApiServiceImpl implements ProfileApiService {

    private final ProfileService profileService;
    private final WeightService weightService;
    private final PlanService planService;
    private final DailyLimitService dailyLimit;
    private final ProfileMapper mapper;

    @Override
    @Transactional
    public ProfileDTO.ResponseDTO get(AppUser u) {
        return view(u, null);
    }

    @Override
    @Transactional
    public ProfileDTO.ResponseDTO update(AppUser u, ProfileDTO.UpdateDTO dto) {
        // vaqt zonasi birinchi: noto'g'ri qiymatda hech narsa yozilmaydi
        String zone = dto.getTimezone() == null ? null : zone(dto.getTimezone());
        // vazn boshqa maydonlardan oldin: tarixsiz eski vaznning sanasi profil.updatedAt dan olinadi
        if (dto.getWeightKg() != null) weight(u, dto.getWeightKg(), Boolean.TRUE.equals(dto.getWeightIsNew()));
        if (dto.getSex() != null) profileService.setSex(u, dto.getSex());
        if (dto.getAge() != null) profileService.setAge(u, dto.getAge());
        if (dto.getHeightCm() != null) profileService.setHeight(u, dto.getHeightCm());
        if (dto.getActivity() != null) profileService.setActivity(u, dto.getActivity());
        if (dto.getGoal() != null) profileService.setGoal(u, dto.getGoal());
        if (zone != null) profileService.setTimezone(u, zone);
        if (dto.getReminderTime() != null) profileService.setReminderTime(u, dto.getReminderTime());
        if (Boolean.TRUE.equals(dto.getReminderEnabled())) profileService.enableReminder(u);
        if (Boolean.FALSE.equals(dto.getReminderEnabled())) profileService.disableReminder(u);
        Boolean belowFloor = null;
        if (dto.getManualTarget() != null) {
            belowFloor = profileService.setManualTarget(u, dto.getManualTarget()).belowFloor();
        } else if (Boolean.TRUE.equals(dto.getAutoTarget())) {
            profileService.clearManualTarget(u);
        }
        profileService.recalcTarget(u);
        return view(u, belowFloor);
    }

    @Override
    @Transactional(readOnly = true)
    public ProfileDTO.LimitsDTO limits(AppUser u) {
        return mapper.toDTO(planService.effective(u).getCode(), u.getPlanExpiresAt(), planService.dailyTokenLimit(u), dailyLimit.usedToday(u));
    }

    private void weight(AppUser u, BigDecimal kg, boolean isNew) {
        if (isNew) {
            weightService.log(u, kg);
        } else {
            weightService.correct(u, kg);
        }
    }

    private ProfileDTO.ResponseDTO view(AppUser u, Boolean belowFloor) {
        UserProfile p = profileService.getOrCreate(u);
        Integer age = p.getBirthYear() == null ? null : profileService.age(p);
        return mapper.toDTO(p, u, age, belowFloor);
    }

    private String zone(String raw) {
        try {
            return ProfileLimits.zone(raw);
        } catch (DateTimeException e) {
            throw new ErrorMessageException("REQUEST_INVALID", HttpStatus.BAD_REQUEST);
        }
    }
}
