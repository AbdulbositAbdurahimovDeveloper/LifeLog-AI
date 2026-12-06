package org.platform.life_log.service.contract;

import org.platform.life_log.entity.AppUser;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 16:10
 */
// Barcha metodlar foydalanuvchiga ko'rsatiladigan matnni (toast / xabar) yoki null qaytaradi
public interface MealEditService {

    String menu(
            AppUser u,
            long chatId,
            long messageId,
            long mealId);

    String card(
            AppUser u,
            long chatId,
            long messageId,
            long mealId);

    String item(
            AppUser u,
            long chatId,
            long messageId,
            long mealId,
            int pos);

    String gramsPrompt(
            AppUser u,
            long chatId,
            long messageId,
            long mealId,
            int pos);

    String namePrompt(
            AppUser u,
            long chatId,
            long messageId,
            long mealId,
            int pos);

    String remove(
            AppUser u,
            long chatId,
            long messageId,
            long mealId,
            int pos);

    String addPrompt(
            AppUser u,
            long chatId,
            long messageId,
            long mealId);

    String types(
            AppUser u,
            long chatId,
            long messageId,
            long mealId);

    String setType(
            AppUser u,
            long chatId,
            long messageId,
            long mealId,
            String type);

    /** Foydalanuvchining joriy holatiga (MEAL_EDIT_GRAMS / MEAL_EDIT_NAME / MEAL_ADD_ITEM) yozgan matni. */
    String typed(AppUser u, long chatId, String text);
}
