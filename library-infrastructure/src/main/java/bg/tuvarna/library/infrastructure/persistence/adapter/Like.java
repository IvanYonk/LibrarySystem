package bg.tuvarna.library.infrastructure.persistence.adapter;

import java.util.Locale;

/** Подготвя текст за търсене с LIKE: малки букви, %…%, екранирани специални символи. */
final class Like {

    private Like() {
    }

    static String pattern(String query) {
        if (query == null || query.isBlank()) {
            return null;
        }
        String escaped = query.trim().toLowerCase(Locale.ROOT)
            .replace("[", "[[]")
            .replace("%", "[%]")
            .replace("_", "[_]");
        return "%" + escaped + "%";
    }

    static String exact(String value) {
        return value == null || value.isBlank() ? null : value.trim().toLowerCase(Locale.ROOT);
    }
}
