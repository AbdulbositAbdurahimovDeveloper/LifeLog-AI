package org.platform.life_log.utils;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 01:40
 *
 * Tashqi matn (ism, username, model nomi) Telegram HTML izohiga qo'yilishidan oldin.
 */
public final class HtmlText {

    private HtmlText() {
    }

    public static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
