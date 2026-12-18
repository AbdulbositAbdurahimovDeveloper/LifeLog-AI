package org.platform.life_log.mapper;

import java.util.List;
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
    AdminDTO.UserDTO toDTO(AppUser user);

    List<AdminDTO.UserDTO> toDTO(List<AppUser> users);

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "firstName", source = "user.firstName")
    @Mapping(target = "username", source = "user.username")
    AdminDTO.UserUsageDTO toDTO(AppUser user, UsageSummary usage);
}
