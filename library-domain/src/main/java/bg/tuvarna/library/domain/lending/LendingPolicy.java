package bg.tuvarna.library.domain.lending;

import bg.tuvarna.library.domain.common.DomainException;

/**
 * Настройки на правилата за заемане.
 *
 * @param homeLoanDays       срок за връщане при изнасяне (дни)
 * @param maxActiveHomeLoans максимален брой книги, изнесени едновременно
 * @param archiveAfterYears  след колко години от издаването книгата е кандидат за архив
 */
public record LendingPolicy(int homeLoanDays, int maxActiveHomeLoans, int archiveAfterYears) {

    public LendingPolicy {
        if (homeLoanDays < 1 || maxActiveHomeLoans < 1 || archiveAfterYears < 1) {
            throw new DomainException("Невалидни настройки на правилата за заемане.");
        }
    }

    public static LendingPolicy defaults() {
        return new LendingPolicy(14, 5, 20);
    }
}
