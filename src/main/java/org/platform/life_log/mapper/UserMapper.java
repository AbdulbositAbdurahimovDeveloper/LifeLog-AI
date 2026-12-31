package org.platform.life_log.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.api.UserDTO;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 22:00
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface UserMapper {

    @Mapping(target = "telegramLinked", expression = "java(user.getTelegramId() != null)")
    @Mapping(target = "googleLinked", expression = "java(user.getGoogleId() != null)")
    @Mapping(target = "hasPassword", expression = "java(user.getPasswordHash() != null)")
    @Mapping(target = "plan", source = "planCode")
    UserDTO.MeDTO toDTO(AppUser user, String planCode, int dailyTokenLimit, long usedToday, boolean pushTokenRequired);
}
