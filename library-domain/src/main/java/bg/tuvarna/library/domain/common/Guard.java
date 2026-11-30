package bg.tuvarna.library.domain.common;

import java.util.Locale;
import java.util.regex.Pattern;

/** Помощни проверки за входните данни на domain обектите. */
public final class Guard {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private Guard() {
    }

    public static String requireText(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new DomainException("Полето „" + fieldName + "“ е задължително.");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new DomainException("Полето „" + fieldName + "“ е до " + maxLength + " символа.");
        }
        return trimmed;
    }

    public static String optionalText(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return requireText(value, fieldName, maxLength);
    }

    public static String requireEmail(String value) {
        String email = requireText(value, "Имейл", 120).toLowerCase(Locale.ROOT);
        if (!EMAIL.matcher(email).matches()) {
            throw new DomainException("Невалиден имейл адрес.");
        }
        return email;
    }

    public static <T> T requireNotNull(T value, String fieldName) {
        if (value == null) {
            throw new DomainException("Полето „" + fieldName + "“ е задължително.");
        }
        return value;
    }
}
