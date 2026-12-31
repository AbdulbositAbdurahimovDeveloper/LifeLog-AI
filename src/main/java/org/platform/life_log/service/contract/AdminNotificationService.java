package org.platform.life_log.service.contract;

import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AnnouncementAudience;
import org.platform.life_log.payload.api.NotificationDTO;

/**
 * Created by: Abdulbosit
 * DateTime: 12/31/26 19:11
 */
public interface AdminNotificationService {

    /** Hozir yuborilsa nechta odam va qurilmaga borishi. */
    NotificationDTO.ReachDTO reach(AppUser admin, AnnouncementAudience audience);

    /** Matnni tayyorlaydi, hech kimga yubormaydi va saqlamaydi. prompt bo'sh bo'lsa matn o'zi qaytadi. */
    NotificationDTO.DraftResultDTO draft(AppUser admin, NotificationDTO.DraftDTO dto);

    /** E'lonni 🔔 ga yozadi va push yuboradi. ALL admin jurnaliga ham yoziladi. */
    NotificationDTO.ReachDTO announce(AppUser admin, NotificationDTO.AnnounceDTO dto);
}
