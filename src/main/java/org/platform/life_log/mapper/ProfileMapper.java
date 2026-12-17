package org.platform.life_log.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.UserProfile;
import org.platform.life_log.payload.api.ProfileDTO;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 23:00
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ProfileMapper {

    @Mapping(target = "age", source = "age")
    @Mapping(target = "timezone", source = "user.timezone")
    @Mapping(target = "reminderEnabled", source = "user.reminderEnabled")
    @Mapping(target = "reminderTime", source = "user.reminderTime")
    @Mapping(target = "belowFloor", source = "belowFloor")
    ProfileDTO.ResponseDTO toDTO(UserProfile profile, AppUser user, Integer age, Boolean belowFloor);

    ProfileDTO.LimitsDTO toDTO(String plan, java.time.Instant planExpiresAt, int dailyTokenLimit, long usedToday);
}
