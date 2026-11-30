package bg.tuvarna.library.application.port;

import bg.tuvarna.library.application.dto.lending.LoanFilter;
import bg.tuvarna.library.domain.lending.Loan;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Порт за съхранение на заеманията. */
public interface LoanRepository {

    Loan save(Loan loan);

    Optional<Loan> findById(Long id);

    Optional<Loan> findByIdForUpdate(Long id);

    boolean existsActiveForCopy(Long copyId);

    /** Кои от подадените екземпляри са заети в момента. */
    Set<Long> findActiveCopyIds(Collection<Long> copyIds);

    boolean hasActiveLoans(Long readerId);

    boolean hasOverdueLoans(Long readerId, LocalDate today);

    long countActiveHomeLoans(Long readerId);

    List<Loan> search(LoanFilter filter, LocalDate today);

    List<Loan> findByReader(Long readerId);
}
