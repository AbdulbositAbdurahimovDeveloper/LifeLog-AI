package org.platform.life_log.service.telegram.mapper;

import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.entity.MealItem;
import org.platform.life_log.enums.MealType;
import org.platform.life_log.payload.telegram.RenderedCard;
import org.platform.life_log.service.meal.NutritionCalculator;
import org.platform.life_log.service.telegram.util.ButtonStyle;
import org.platform.life_log.service.telegram.util.CallbackData;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 16:10
 */
@Component
@RequiredArgsConstructor
public class MealEditRenderer {

    private static final String EDIT = "e";

    private final MealCardRenderer cardRenderer;
    private final Msg msg;

    public RenderedCard menu(Meal meal) {
        long id = meal.getId();
        List<InlineKeyboardRow> rows = new ArrayList<>(meal.getItems().stream()
                .map(item -> new InlineKeyboardRow(button(
                        msg.t(
                                "meal.edit.item_btn",
                                item.getName(),
                                String.valueOf(NutritionCalculator.itemKcal(item))),
                        CallbackData.of(
                                EDIT,
                                "i",
                                id,
                                item.getPosition()))))
                .toList());
        rows.add(new InlineKeyboardRow(
                ButtonStyle.primary(button(msg.t("meal.edit.add"), CallbackData.of(EDIT, "a", id))),
                button(msg.t("meal.edit.type"), CallbackData.of(EDIT, "t", id))));
        rows.add(new InlineKeyboardRow(button(msg.t("meal.edit.back"), CallbackData.of(EDIT, "b", id))));
        return new RenderedCard(msg.t("meal.edit.title"), markup(rows));
    }

    public RenderedCard item(Meal meal, MealItem item) {
        long id = meal.getId();
        int pos = item.getPosition();
        List<InlineKeyboardRow> rows = List.of(
                new InlineKeyboardRow(
                        button(msg.t("meal.edit.grams"), itemData("g", id, pos)),
                        button(msg.t("meal.edit.name"), itemData("r", id, pos)),
                        ButtonStyle.danger(button(msg.t("meal.edit.delete"), itemData("d", id, pos)))),
                new InlineKeyboardRow(button(msg.t("meal.edit.back"), CallbackData.of(EDIT, "m", id))));
        return new RenderedCard(cardRenderer.itemLine(item), markup(rows));
    }

    public RenderedCard types(Meal meal) {
        long id = meal.getId();
        InlineKeyboardRow typeRow = new InlineKeyboardRow();
        for (MealType type : MealType.values()) {
            typeRow.add(button(msg.t("meal.type." + type.name()), CallbackData.of(
                    EDIT,
                    "s",
                    id,
                    type.name())));
        }
        List<InlineKeyboardRow> rows = List.of(
                typeRow,
                new InlineKeyboardRow(button(msg.t("meal.edit.back"), CallbackData.of(EDIT, "m", id))));
        return new RenderedCard(msg.t("meal.edit.type_title"), markup(rows));
    }

    private CallbackData itemData(String action, long id, int pos) {
        return CallbackData.of(
                EDIT,
                action,
                id,
                pos);
    }

    private InlineKeyboardMarkup markup(List<InlineKeyboardRow> rows) {
        return InlineKeyboardMarkup.builder()
                .keyboard(rows)
                .build();
    }

    private InlineKeyboardButton button(String label, CallbackData data) {
        return InlineKeyboardButton.builder()
                .text(label)
                .callbackData(data.encode())
                .build();
    }
}
