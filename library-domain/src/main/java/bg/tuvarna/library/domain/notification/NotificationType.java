package bg.tuvarna.library.domain.notification;

/** Видове известия за събития в системата. */
public enum NotificationType {
    /** Подадено е заявление за читателски профил. */
    NEW_REGISTRATION,
    /** Изтекъл е срокът за връщане на книга. */
    OVERDUE_LOAN,
    /** Книгата е старо издание и трябва да се архивира. */
    ARCHIVE_RECOMMENDED
}
