package org.platform.life_log.service.contract;

import java.util.List;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.NotificationType;
import org.platform.life_log.payload.api.NotificationDTO;
import org.platform.life_log.payload.response.PageDTO;

/**
 * Created by: Abdulbosit
 * DateTime: 12/31/26 18:09
 */
public interface NotificationService {

    /** Odamning xabarlari, yangisi birinchi. */
    PageDTO<NotificationDTO.ItemDTO> list(AppUser u, int page, int size);

    NotificationDTO.UnreadDTO unreadCount(AppUser u);

    void markAllRead(AppUser u);

    /**
     * Xabarni saqlaydi (🔔) va odamning hamma qurilmasiga push yuboradi. Push fonda ketadi: Firebase sekin yoki
     * ishlamayotgan bo'lsa ham chaqiruvchi kutmaydi. link — bosilganda ochiladigan sahifa, null bo'lishi mumkin.
     */
    void send(AppUser u, NotificationType type, String title, String body, String link);

    /** Xuddi shu, ko'p odamga. */
    void send(List<AppUser> users, NotificationType type, String title, String body, String link);

    /** Push yoqilgan qurilmalar soni; userId null — hamma odamniki. */
    long devices(Long userId);
}
