package org.platform.life_log.service.contract;

import java.util.Map;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AdminAction;
import org.platform.life_log.payload.api.AdminDTO;
import org.platform.life_log.payload.response.PageDTO;

/**
 * Created by: Abdulbosit
 * DateTime: 12/20/26 10:00
 */
public interface AdminAuditService {

    /** Amal bilan bir tranzaksiyada yoziladi. details'ga parol/token qo'yilmaydi. */
    void record(AppUser admin, Long targetUserId, AdminAction action, Map<String, Object> details);

    /** Yangisi birinchi. targetUserId null: butun jurnal, AI va umumiy sozlamalar bilan. */
    PageDTO<AdminDTO.AuditDTO> page(Long targetUserId, int page, int size);
}
