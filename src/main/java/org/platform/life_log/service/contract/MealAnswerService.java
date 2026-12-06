package org.platform.life_log.service.contract;

import org.platform.life_log.entity.AppUser;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 14:30
 */
// Barcha metodlar foydalanuvchiga ko'rsatiladigan matnni (toast / xabar) yoki null qaytaradi
public interface MealAnswerService {

    String option(
            AppUser u,
            long chatId,
            long messageId,
            long mealId,
            int qIdx,
            int optIdx);

    String skip(
            AppUser u,
            long chatId,
            long messageId,
            long mealId,
            int qIdx);

    String prompt(
            AppUser u,
            long chatId,
            long mealId,
            int qIdx);

    String typed(
            AppUser u,
            long chatId,
            long mealId,
            int qIdx,
            String text);

    String confirm(
            AppUser u,
            long chatId,
            long messageId,
            long mealId);

    String cancel(
            AppUser u,
            long chatId,
            long messageId,
            long mealId);

    // Kechki xulosadagi tugma: asl karta saqlangan holatga o'tadi, xulosa xabari o'zgarmaydi
    String confirmFromSummary(
            AppUser u,
            long chatId,
            long mealId);
}
