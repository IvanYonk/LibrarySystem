package bg.tuvarna.library.application.port;

import bg.tuvarna.library.application.dto.account.AccountFilter;
import bg.tuvarna.library.domain.account.Account;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Порт за съхранение на профили. Реализира се в infrastructure (JPA). */
public interface AccountRepository {

    Account save(Account account);

    Optional<Account> findById(Long id);

    /** Зарежда профила със заключване на реда до края на транзакцията. */
    Optional<Account> findByIdForUpdate(Long id);

    Optional<Account> findByEmail(String email);

    boolean existsByEmail(String email);

    List<Account> search(AccountFilter filter);

    List<Account> findAllById(Collection<Long> ids);

    /** Активни администратори и оператори – получатели на служебни известия. */
    List<Account> findActiveStaff();

    long count();
}
