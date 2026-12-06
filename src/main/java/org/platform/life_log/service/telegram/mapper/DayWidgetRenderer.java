package org.platform.life_log.service.telegram.mapper;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.zip.Deflater;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.enums.Goal;
import org.platform.life_log.payload.records.DaySummary;
import org.platform.life_log.payload.records.MealRow;
import org.platform.life_log.payload.records.MealTotals;
import org.platform.life_log.utils.Msg;
import org.platform.life_log.utils.Numbers;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/10/26 14:00
 *
 * Kunlik hisobotni Telegram HTML Widget (Bot API 10.4) ko'rinishida chizadi.
 * Widget QuickJS ichida ishlaydi: tarmoq yo'q, faqat inline CSS/SVG; HTML 32768 bayt va siqilgan 4096 baytdan
 * oshmasligi kerak (limitdan oshsa ovqatlar ro'yxati qisqartiriladi).
 */
@Component
@RequiredArgsConstructor
public class DayWidgetRenderer {

    private static final int MAX_HTML_BYTES = 32_768;
    private static final int MAX_COMPRESSED_BYTES = 4_096;
    private static final int MAX_TITLE_CHARS = 26;
    private static final double RING_LENGTH = 2 * Math.PI * 42;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final String GREEN = "#34c759";
    private static final String ORANGE = "#ff9500";
    private static final String RED = "#ff3b30";
    private static final String BLUE = "#0a84ff";
    private static final String PURPLE = "#bf5af2";

    private final Msg msg;

    /** Widget HTML'i; limitga sig'maguncha ovqatlar qatori kamaytiriladi. */
    public String render(DaySummary s, boolean today) {
        for (int shown = Math.min(s.meals().size(), 8); shown >= 0; shown--) {
            String html = build(s, today, shown);
            if (fits(html)) {
                return html;
            }
        }
        throw new IllegalStateException("Widget does not fit the size limit");
    }

    private boolean fits(String html) {
        byte[] raw = html.getBytes(StandardCharsets.UTF_8);
        if (raw.length > MAX_HTML_BYTES) {
            return false;
        }
        Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION);
        deflater.setInput(raw);
        deflater.finish();
        byte[] buffer = new byte[MAX_HTML_BYTES * 2];
        int size = deflater.deflate(buffer);
        deflater.end();
        return size <= MAX_COMPRESSED_BYTES;
    }

    private String build(DaySummary s, boolean today, int shownMeals) {
        MealTotals t = s.totals();
        String title = today ? msg.t("report.today_title") : msg.t("report.day_title", s.date().format(DATE));
        StringBuilder sb = new StringBuilder(4096);
        sb.append("<style>")
                .append("body{margin:0;padding:14px;font:14px sans-serif}")
                .append(".h{font-size:16px;font-weight:700;margin-bottom:10px}")
                .append(".top{display:flex;align-items:center}")
                .append(".ring{position:relative;width:96px;height:96px;margin-right:14px}")
                .append(".mid{position:absolute;left:0;top:0;width:96px;height:96px;display:flex;")
                .append("flex-direction:column;align-items:center;justify-content:center}")
                .append(".big{font-size:20px;font-weight:700}")
                .append(".sub{font-size:11px;opacity:.65}")
                .append(".st{flex:1;font-size:13px}")
                .append(".bar{height:8px;border-radius:4px;background:rgba(128,128,128,.25);margin:3px 0 8px}")
                .append(".fill{height:8px;border-radius:4px}")
                .append(".row{display:flex;justify-content:space-between;margin-bottom:2px}")
                .append(".meal{display:flex;justify-content:space-between;padding:5px 0;")
                .append("border-top:1px solid rgba(128,128,128,.25)}")
                .append("</style>");
        sb.append("<body><div class=\"h\">").append(esc(title)).append("</div>");
        sb.append("<div class=\"top\">").append(ring(s)).append("<div class=\"st\">")
                .append(status(s)).append("</div></div>");
        sb.append("<div style=\"margin-top:12px\">").append(macros(t)).append("</div>");
        if (shownMeals > 0) {
            sb.append("<div style=\"margin-top:6px\">");
            s.meals().stream().limit(shownMeals).forEach(m -> sb.append(mealRow(m)));
            if (s.meals().size() > shownMeals) {
                sb.append("<div class=\"sub\">")
                        .append(esc(msg.t("widget.more", String.valueOf(s.meals().size() - shownMeals))))
                        .append("</div>");
            }
            sb.append("</div>");
        }
        sb.append("<script>try{var p=TelegramWidget.themeParams;")
                .append("if(p&&p.text_color){document.body.style.color=p.text_color}}catch(e){}</script>");
        return sb.append("</body>").toString();
    }

    private String ring(DaySummary s) {
        double ratio = s.target().isEmpty() ? 0 : (double) s.totals().kcal() / s.target().getAsInt();
        double filled = Math.min(1.0, ratio) * RING_LENGTH;
        String label = s.target().isEmpty()
                ? msg.t("widget.eaten")
                : msg.t("widget.of_target", Numbers.group(s.target().getAsInt()));
        return "<div class=\"ring\"><svg width=\"96\" height=\"96\" viewBox=\"0 0 96 96\">"
                + "<circle cx=\"48\" cy=\"48\" r=\"42\" fill=\"none\" stroke=\"rgba(128,128,128,.25)\" "
                + "stroke-width=\"9\"/>"
                + "<circle cx=\"48\" cy=\"48\" r=\"42\" fill=\"none\" stroke=\"" + color(s) + "\" "
                + "stroke-width=\"9\" stroke-linecap=\"round\" transform=\"rotate(-90 48 48)\" "
                + "stroke-dasharray=\"" + Math.round(filled) + " " + Math.round(RING_LENGTH) + "\"/></svg>"
                + "<div class=\"mid\"><div class=\"big\">" + Numbers.group(s.totals().kcal()) + "</div>"
                + "<div class=\"sub\">" + esc(label) + "</div></div></div>";
    }

    // Yetishmaslik/oshib ketish rangi maqsadga bog'liq: ozish uchun oshish xavfli, ortish uchun esa yetishmaslik
    private String color(DaySummary s) {
        if (s.target().isEmpty()) {
            return BLUE;
        }
        int diff = s.totals().kcal() - s.target().getAsInt();
        Goal goal = s.goal() == null ? Goal.MAINTAIN : s.goal();
        if (goal == Goal.GAIN) {
            return diff >= 0 ? GREEN : ORANGE;
        }
        if (diff <= 0) {
            return GREEN;
        }
        return diff > s.target().getAsInt() * 0.1 ? RED : ORANGE;
    }

    private String status(DaySummary s) {
        if (s.target().isEmpty()) {
            return esc(msg.t("report.total", Numbers.group(s.totals().kcal())));
        }
        int diff = s.totals().kcal() - s.target().getAsInt();
        Goal goal = s.goal() == null ? Goal.MAINTAIN : s.goal();
        String amount = Numbers.group(Math.abs(diff));
        String key = goal == Goal.GAIN
                ? (diff < 0 ? "report.missing" : "report.reached")
                : (diff <= 0 ? "report.remaining" : "report.over");
        return "<b style=\"color:" + color(s) + "\">" + esc(msg.t(key, amount)) + "</b><br>"
                + "<span class=\"sub\">" + esc(msg.t("profile.goal." + goal.name())) + "</span>";
    }

    private String macros(MealTotals t) {
        double kcalSum = Math.max(1, t.protein() * 4.0 + t.carbs() * 4.0 + t.fat() * 9.0);
        return macro(msg.t("widget.protein"), t.protein(), t.protein() * 4.0 / kcalSum, BLUE)
                + macro(msg.t("widget.fat"), t.fat(), t.fat() * 9.0 / kcalSum, ORANGE)
                + macro(msg.t("widget.carbs"), t.carbs(), t.carbs() * 4.0 / kcalSum, PURPLE);
    }

    private String macro(String name, int grams, double share, String color) {
        return "<div class=\"row\"><span>" + esc(name) + "</span><span>"
                + esc(msg.t("widget.grams", String.valueOf(grams))) + "</span></div>"
                + "<div class=\"bar\"><div class=\"fill\" style=\"width:" + Math.round(share * 100)
                + "%;background:" + color + "\"></div></div>";
    }

    private String mealRow(MealRow m) {
        String title = m.title().length() > MAX_TITLE_CHARS
                ? m.title().substring(0, MAX_TITLE_CHARS) + "…"
                : m.title();
        return "<div class=\"meal\"><span>" + esc(msg.t("meal.type." + m.type().name())) + " · "
                + esc(title) + "</span><b>" + Numbers.group(m.kcal()) + "</b></div>";
    }

    private static String esc(String raw) {
        return raw.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
