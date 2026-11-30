package bg.tuvarna.library.domain.account;

/** Роли в системата. Администраторът има и всички права на оператор. */
public enum Role {
    ADMIN,
    OPERATOR,
    READER;

    /** Служител на библиотеката (администратор или оператор). */
    public boolean isStaff() {
        return this == ADMIN || this == OPERATOR;
    }
}
