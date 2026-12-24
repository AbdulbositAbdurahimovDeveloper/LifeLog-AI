package org.platform.life_log.service.telegram.handler.state;

import java.math.BigDecimal;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.enums.UserState;
import org.platform.life_log.payload.records.AiSettingsView;
import org.platform.life_log.payload.records.CatalogPage;
import org.platform.life_log.payload.records.ModelSelection;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.payload.telegram.MessageRef;
import org.platform.life_log.service.contract.AiSettingsService;
import org.platform.life_log.service.contract.ModelCatalogService;
import org.platform.life_log.service.contract.PriceService;
import org.platform.life_log.service.contract.UserStateService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.StateHandler;
import org.platform.life_log.service.telegram.session.ModelAdminFlow;
import org.platform.life_log.utils.Msg;
import org.platform.life_log.utils.NumberInput;
import org.springframework.stereotype.Component;

/**
 * Noto'g'ri narxda holat saqlanadi: admin qayta yozadi.
 *
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:10
 */
@Component
@RequiredArgsConstructor
public class ModelAdminStateHandler implements StateHandler {

    private static final double MAX_PRICE = 1000;

    private final ModelCatalogService catalogService;
    private final AiSettingsService settingsService;
    private final PriceService priceService;
    private final UserStateService stateService;
    private final ModelAdminFlow flow;
    private final TelegramApi api;
    private final Msg msg;

    @Override
    public Set<UserState> states() {
        return Set.of(UserState.ADMIN_MODEL_SEARCH, UserState.ADMIN_PRICE_INPUT);
    }

    @Override
    public void handle(BotContext ctx) {
        AppUser u = ctx.user();
        if (!ctx.isAdmin()) {
            stateService.clear(u);
            api.sendMessage(ctx.chatId(), msg.t("admin.forbidden"), null);
            return;
        }
        switch (u.getState()) {
            case ADMIN_MODEL_SEARCH -> search(ctx);
            case ADMIN_PRICE_INPUT -> price(ctx);
            default -> {
            }
        }
    }

    private void search(BotContext ctx) {
        AppUser u = ctx.user();
        String listId = String.valueOf(stateService.payload(u).get("list"));
        stateService.clear(u);
        CatalogPage page = catalogService.search(u, listId, ctx.text());
        if (page.expired()) {
            api.sendMessage(ctx.chatId(), msg.t("admin.catalog_expired"), null);
            flow.providers(ctx.chatId(), MessageRef.NONE);
            return;
        }
        flow.catalog(ctx.chatId(), MessageRef.NONE, page);
    }

    private void price(BotContext ctx) {
        AppUser u = ctx.user();
        String[] parts = ctx.text().trim().split("\\s+");
        OptionalDouble in = parts.length == 2 ? NumberInput.parse(parts[0]) : OptionalDouble.empty();
        OptionalDouble out = parts.length == 2 ? NumberInput.parse(parts[1]) : OptionalDouble.empty();
        if (in.isEmpty() || out.isEmpty() || in.getAsDouble() > MAX_PRICE || out.getAsDouble() > MAX_PRICE) {
            api.sendMessage(ctx.chatId(), msg.t("admin.price_invalid"), null);
            return;
        }
        Map<String, Object> payload = stateService.payload(u);
        AiSettingsView view = settingsService.view();
        ModelSelection candidate = view.candidate();
        boolean same = candidate != null
                && view.candidateTestOk()
                && candidate.provider() == AiProvider.valueOf(String.valueOf(payload.get("provider")))
                && candidate.model().equals(payload.get("model"));
        stateService.clear(u);
        if (!same) {
            api.sendMessage(ctx.chatId(), msg.t("admin.price_stale"), null);
            return;
        }
        priceService.saveManual(
                candidate.provider(),
                candidate.model(),
                BigDecimal.valueOf(in.getAsDouble()),
                BigDecimal.valueOf(out.getAsDouble()),
                flow.today(u),
                u);
        settingsService.activate(u);
        api.sendMessage(ctx.chatId(), msg.t("admin.activated", candidate.model()), null);
        flow.status(u, ctx.chatId(), MessageRef.NONE);
    }
}
