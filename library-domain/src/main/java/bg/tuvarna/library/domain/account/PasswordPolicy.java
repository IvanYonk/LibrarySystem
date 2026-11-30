package bg.tuvarna.library.domain.account;

import bg.tuvarna.library.domain.common.DomainException;
import java.nio.charset.StandardCharsets;

/** Изисквания към паролите (BCrypt обработва най-много 72 байта). */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 10;
    public static final int MAX_BYTES = 72;

    private PasswordPolicy() {
    }

    public static void validate(String rawPassword) {
        if (rawPassword == null || rawPassword.length() < MIN_LENGTH) {
            throw new DomainException("Паролата трябва да е поне " + MIN_LENGTH + " символа.");
        }
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            throw new DomainException("Паролата е твърде дълга.");
        }
        boolean hasLetter = rawPassword.chars().anyMatch(Character::isLetter);
        boolean hasDigit = rawPassword.chars().anyMatch(Character::isDigit);
        if (!hasLetter || !hasDigit) {
            throw new DomainException("Паролата трябва да съдържа поне една буква и една цифра.");
        }
    }
}
