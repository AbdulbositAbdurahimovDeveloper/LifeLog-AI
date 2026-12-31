package org.platform.life_log.service;

import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AdminAction;
import org.platform.life_log.enums.AnnouncementAudience;
import org.platform.life_log.enums.NotificationType;
import org.platform.life_log.enums.Role;
import org.platform.life_log.payload.api.NotificationDTO;
import org.platform.life_log.repository.AppUserRepository;
import org.platform.life_log.service.contract.AdminAuditService;
import org.platform.life_log.service.contract.AdminNotificationService;
import org.platform.life_log.service.contract.NotificationService;
import org.platform.life_log.service.push.AnnouncementWriter;
import org.springframework.stereotype.Service;

/**
 * Created by: Abdulbosit
 * DateTime: 12/31/26 19:11
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminNotificationServiceImpl implements AdminNotificationService {

    private final NotificationService notifications;
    private final AppUserRepository userRepository;
    private final AdminAuditService audit;
    private final AnnouncementWriter writer;
    private final Clock clock;

    @Override
    public NotificationDTO.ReachDTO reach(AppUser admin, AnnouncementAudience audience) {
        return reach(admin, audience, recipients(admin, audience));
    }

    @Override
    public NotificationDTO.DraftResultDTO draft(AppUser admin, NotificationDTO.DraftDTO dto) {
        String title = trim(dto.getTitle());
        String body = trim(dto.getBody());
        String prompt = trim(dto.getPrompt());
        if (prompt.isEmpty()) {
            return new NotificationDTO.DraftResultDTO(title, body, false);
        }
        AnnouncementWriter.Text text = writer.write(admin, title, body, prompt);
        return new NotificationDTO.DraftResultDTO(text.title(), text.body(), true);
    }

    @Override
    public NotificationDTO.ReachDTO announce(AppUser admin, NotificationDTO.AnnounceDTO dto) {
        List<AppUser> users = recipients(admin, dto.getAudience());
        NotificationDTO.ReachDTO reach = reach(admin, dto.getAudience(), users);
        String title = dto.getTitle().trim();
        String body = dto.getBody().trim();
        if (dto.getAudience() == AnnouncementAudience.ALL) {
            // yuborishdan oldin: jurnalga yozilmagan e'lon ketib qolmasin
            Map<String, Object> details = new HashMap<>();
            details.put("title", title);
            details.put("body", body);
            details.put("link", dto.getLink());
            details.put("users", reach.getUsers());
            details.put("devices", reach.getDevices());
            audit.record(admin, null, AdminAction.ANNOUNCEMENT_SENT, details);
        }
        notifications.send(users, NotificationType.ANNOUNCEMENT, title, body, dto.getLink());
        log.info("Announcement sent. adminId={}, audience={}, users={}, devices={}",
                admin.getId(), dto.getAudience(), reach.getUsers(), reach.getDevices());
        return reach;
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private List<AppUser> recipients(AppUser admin, AnnouncementAudience audience) {
        return audience == AnnouncementAudience.ME
                ? List.of(admin)
                : userRepository.findSignedIn(List.of(Role.USER, Role.ADMIN), Instant.now(clock));
    }

    private NotificationDTO.ReachDTO reach(AppUser admin, AnnouncementAudience audience, List<AppUser> users) {
        Long userId = audience == AnnouncementAudience.ME ? admin.getId() : null;
        return new NotificationDTO.ReachDTO(users.size(), notifications.devices(userId));
    }
}
