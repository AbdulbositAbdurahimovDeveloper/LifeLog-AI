package org.platform.life_log.service.telegram.session;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.UserProfile;
import org.platform.life_log.payload.records.PeopleCounts;
import org.platform.life_log.payload.telegram.MessageRef;
import org.platform.life_log.payload.telegram.RenderedCard;
import org.platform.life_log.service.contract.ProfileService;
import org.platform.life_log.service.contract.StatsService;
import org.platform.life_log.service.contract.UserService;
import org.platform.life_log.service.telegram.mapper.PeopleImageRenderer;
import org.platform.life_log.service.telegram.mapper.PersonCardRenderer;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 01:45
 *
 * Admin "Odamlar" bo'limi: umumiy rasm (jami, rollar) ostida ro'yxat; odam tanlanganda uning rasmi va
 * batafsil izohi. Ro'yxat sahifalari faqat izohni almashtiradi.
 */
@Component
@RequiredArgsConstructor
public class PeopleFlow {

    private static final int NEW_DAYS = 7;

    private final UserService userService;
    private final ProfileService profileService;
    private final StatsService statsService;
    private final PersonCardRenderer renderer;
    private final PeopleImageRenderer images;
    private final CardMessenger messenger;
    private final Clock clock;

    /** pageOnly: ro'yxat ichida sahifa almashdi, rasm joyida qoladi. */
    public void list(
            AppUser admin,
            long chatId,
            MessageRef at,
            int page,
            boolean pageOnly) {
        ZoneId zone = zone(admin);
        RenderedCard card = renderer.list(userService.list(page, PersonCardRenderer.PAGE_SIZE), zone);
        if (pageOnly) {
            messenger.caption(
                    chatId,
                    at,
                    () -> images.overview(counts(zone)),
                    card.text(),
                    card.keyboard());
            return;
        }
        PeopleCounts counts = counts(zone);
        messenger.image(
                chatId,
                at,
                () -> images.overview(counts),
                card.text(),
                card.keyboard());
    }

    public void person(
            AppUser admin,
            long chatId,
            MessageRef at,
            long userId) {
        ZoneId zone = zone(admin);
        AppUser u = userService.get(userId);
        UserProfile p = profileService.getOrCreate(u);
        LocalDate today = LocalDate.now(clock.withZone(zone));
        long todayRequests = statsService.forUser(u.getId(), today, today, zone).requests();
        long monthRequests = statsService.forUser(u.getId(), today.withDayOfMonth(1), today, zone).requests();
        RenderedCard card = renderer.card(
                u,
                p,
                todayRequests,
                monthRequests,
                zone);
        messenger.image(
                chatId,
                at,
                () -> images.person(u, todayRequests, monthRequests, renderer.limit(u)),
                card.text(),
                card.keyboard());
    }

    private PeopleCounts counts(ZoneId zone) {
        LocalDate today = LocalDate.now(clock.withZone(zone));
        return userService.counts(
                today.atStartOfDay(zone).toInstant(),
                today.minusDays(NEW_DAYS - 1L).atStartOfDay(zone).toInstant());
    }

    private ZoneId zone(AppUser admin) {
        return ZoneId.of(admin.getTimezone());
    }
}
