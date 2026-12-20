package org.platform.life_log.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.api.AdminDTO;
import org.platform.life_log.payload.records.UsageSummary;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 23:30
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface AdminMapper {

    @Mapping(target = "plan", source = "plan.code")
    @Mapping(target = "blocked", expression = "java(user.getRole() == org.platform.life_log.enums.Role.BLOCKED)")
    @Mapping(target = "linked", expression = "java(linked(user))")
    @Mapping(target = "usedToday", ignore = true)
    AdminDTO.UserDTO toDTO(AppUser user);

    @Mapping(target = "plan", source = "plan.code")
    @Mapping(target = "blocked", expression = "java(user.getRole() == org.platform.life_log.enums.Role.BLOCKED)")
    @Mapping(target = "linked", expression = "java(linked(user))")
    @Mapping(target = "usedToday", ignore = true)
    @Mapping(target = "profile", ignore = true)
    @Mapping(target = "usage", ignore = true)
    @Mapping(target = "counts", ignore = true)
    AdminDTO.UserDetailDTO toDetailDTO(AppUser user);

    default AdminDTO.LinkedDTO linked(AppUser user) {
        return new AdminDTO.LinkedDTO(
                user.getTelegramId() != null, user.getTelegramId(), user.getGoogleId() != null, user.getPasswordHash() != null);
    }

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "firstName", source = "user.firstName")
    @Mapping(target = "username", source = "user.username")
    AdminDTO.UserUsageDTO toDTO(AppUser user, UsageSummary usage);
}
