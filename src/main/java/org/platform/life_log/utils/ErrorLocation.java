package org.platform.life_log.utils;

/**
 * Created by: Abdulbosit
 * DateTime: 12/10/26 12:00
 *
 * Xato qayerda bo'lganini ko'rsatadi: asl sabab klassi va loyihadagi birinchi stek qatori.
 * Xabar matni qasddan olinmaydi: unda foydalanuvchi ma'lumoti yoki kalit bo'lishi mumkin.
 */
public final class ErrorLocation {

    private static final String PROJECT_PACKAGE = "org.platform.life_log";

    private ErrorLocation() {
    }

    public static String of(Throwable e) {
        Throwable root = e;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        StringBuilder sb = new StringBuilder(e.getClass().getSimpleName());
        if (root != e) {
            sb.append(" <- ").append(root.getClass().getName());
        }
        return sb.append(" at ").append(firstProjectFrame(e, root)).toString();
    }

    private static String firstProjectFrame(Throwable top, Throwable root) {
        for (Throwable t : new Throwable[] {top, root}) {
            for (StackTraceElement frame : t.getStackTrace()) {
                if (frame.getClassName().startsWith(PROJECT_PACKAGE)) {
                    return frame.getClassName().substring(PROJECT_PACKAGE.length() + 1)
                            + "." + frame.getMethodName() + ":" + frame.getLineNumber();
                }
            }
        }
        return "unknown";
    }
}
