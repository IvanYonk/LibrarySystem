package bg.tuvarna.library.application.common;

import bg.tuvarna.library.domain.account.Role;

/**
 * Потребителят, който извършва операцията. Подава се от API слоя
 * (взима се от сесията) във всяка услуга, за да се проверят правата.
 */
public record Actor(Long id, String email, Role role) {

    public static final Actor PUBLIC = new Actor(null, "public", null);
    public static final Actor SYSTEM = new Actor(null, "system", null);

    public boolean isStaff() {
        return role != null && role.isStaff();
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public void requireStaff() {
        if (!isStaff()) {
            throw new ForbiddenException("Операцията е достъпна само за служители на библиотеката.");
        }
    }

    public void requireAdmin() {
        if (!isAdmin()) {
            throw new ForbiddenException("Операцията е достъпна само за администратор.");
        }
    }
}
