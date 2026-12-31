package org.platform.life_log.mapper;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import org.platform.life_log.entity.Notification;
import org.platform.life_log.payload.api.NotificationDTO;

/**
 * Created by: Abdulbosit
 * DateTime: 12/31/26 18:09
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface NotificationMapper {

    @Mapping(target = "read", expression = "java(notification.getReadAt() != null)")
    NotificationDTO.ItemDTO toDTO(Notification notification);

    List<NotificationDTO.ItemDTO> toDTO(List<Notification> notifications);
}
