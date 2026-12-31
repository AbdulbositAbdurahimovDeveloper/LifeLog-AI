package org.platform.life_log.service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.Notification;
import org.platform.life_log.entity.base.AbsLongEntity;
import org.platform.life_log.enums.NotificationType;
import org.platform.life_log.mapper.NotificationMapper;
import org.platform.life_log.payload.api.NotificationDTO;
import org.platform.life_log.payload.response.PageDTO;
import org.platform.life_log.repository.NotificationRepository;
import org.platform.life_log.repository.PushTokenRepository;
import org.platform.life_log.service.contract.NotificationService;
import org.platform.life_log.service.push.FcmClient;
import org.springframework.core.task.TaskExecutor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by: Abdulbosit
 * DateTime: 12/31/26 18:09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, AbsLongEntity.Fields.createdAt, AbsLongEntity.Fields.id);

    private final NotificationRepository repository;
    private final NotificationMapper mapper;
    private final Clock clock;
    private final PushTokenRepository pushTokens;
    private final FcmClient fcm;
    private final AppProp appProp;
    private final TaskExecutor applicationTaskExecutor;

    @Override
    @Transactional(readOnly = true)
    public PageDTO<NotificationDTO.ItemDTO> list(AppUser u, int page, int size) {
        Page<Notification> found = repository.findByUserId(u.getId(), PageRequest.of(page, size, NEWEST_FIRST));
        return new PageDTO<>(mapper.toDTO(found.getContent()), found);
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationDTO.UnreadDTO unreadCount(AppUser u) {
        return new NotificationDTO.UnreadDTO(repository.countByUserIdAndReadAtIsNull(u.getId()));
    }

    @Override
    @Transactional
    public void markAllRead(AppUser u) {
        repository.markAllRead(u.getId(), Instant.now(clock));
    }

    @Override
    public void send(AppUser u, NotificationType type, String title, String body, String link) {
        send(List.of(u), type, title, body, link);
    }

    @Override
    public void send(List<AppUser> users, NotificationType type, String title, String body, String link) {
        List<Notification> saved = repository.saveAll(users.stream()
                .map(u -> notification(u, type, title, body, link))
                .toList());
        if (fcm.isConfigured()) {
            // Bitta vazifada ketma-ket: umumiy oqimlar band bo'lib qolmasin. Minglab qurilmada sekinlashsa, parallel qilinadi
            applicationTaskExecutor.execute(() -> saved.forEach(n -> push(n.getUser().getId(), n)));
        }
    }

    @Override
    public long devices(Long userId) {
        return userId == null
                ? pushTokens.countByLastSeenAtAfter(activeSince())
                : pushTokens.countByUserIdAndLastSeenAtAfter(userId, activeSince());
    }

    private Notification notification(AppUser u, NotificationType type, String title, String body, String link) {
        Notification n = new Notification();
        n.setUser(u);
        n.setType(type);
        n.setTitle(title);
        n.setBody(body);
        n.setLink(link);
        return n;
    }

    // uzoq ochilmagan qurilmaning seansi ham tugagan
    private Instant activeSince() {
        return Instant.now(clock).minus(appProp.getWeb().getRefreshTtl());
    }

    private void push(long userId, Notification n) {
        try {
            List<String> tokens = pushTokens.findTokens(userId, activeSince());
            int sent = 0;
            for (String token : tokens) {
                switch (fcm.send(token, n)) {
                    case SENT -> sent++;
                    case DEAD -> pushTokens.deleteByToken(token);
                    case FAILED -> {
                        // sababini FcmClient loglaydi; xabar 🔔 da turibdi
                    }
                }
            }
            if (!tokens.isEmpty()) {
                log.info("Push done. userId={}, type={}, devices={}, sent={}", userId, n.getType(), tokens.size(), sent);
            }
        } catch (RuntimeException e) {
            log.error("Push failed. userId={}, notificationId={}, error={}", userId, n.getId(), e.getClass().getSimpleName());
        }
    }
}
