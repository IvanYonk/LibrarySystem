package bg.tuvarna.library.infrastructure.persistence.adapter;

import bg.tuvarna.library.application.dto.lending.LoanFilter;
import bg.tuvarna.library.application.port.LoanRepository;
import bg.tuvarna.library.domain.lending.Loan;
import bg.tuvarna.library.domain.lending.LoanMode;
import bg.tuvarna.library.infrastructure.persistence.entity.LoanEntity;
import bg.tuvarna.library.infrastructure.persistence.jpa.LoanJpaRepository;
import bg.tuvarna.library.infrastructure.persistence.mapper.EntityMapper;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Repository;

/** Адаптер: реализира порта LoanRepository с JPA. */
@Repository
public class JpaLoanRepository implements LoanRepository {

    private final LoanJpaRepository jpa;

    public JpaLoanRepository(LoanJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Loan save(Loan loan) {
        LoanEntity entity = loan.getId() == null
            ? new LoanEntity()
            : jpa.findById(loan.getId()).orElseGet(LoanEntity::new);
        // saveAndFlush: филтрираният уникален индекс (един активен заем на екземпляр)
        // се проверява веднага, а не чак при commit.
        LoanEntity saved = jpa.saveAndFlush(EntityMapper.copyInto(loan, entity));
        loan.assignId(saved.getId());
        return loan;
    }

    @Override
    public Optional<Loan> findById(Long id) {
        return jpa.findById(id).map(EntityMapper::toDomain);
    }

    @Override
    public Optional<Loan> findByIdForUpdate(Long id) {
        return jpa.lockById(id).map(EntityMapper::toDomain);
    }

    @Override
    public boolean existsActiveForCopy(Long copyId) {
        return jpa.existsByCopyIdAndReturnedAtIsNull(copyId);
    }

    @Override
    public Set<Long> findActiveCopyIds(Collection<Long> copyIds) {
        return copyIds.isEmpty() ? Set.of() : new HashSet<>(jpa.findActiveCopyIds(copyIds));
    }

    @Override
    public boolean hasActiveLoans(Long readerId) {
        return jpa.existsByReaderIdAndReturnedAtIsNull(readerId);
    }

    @Override
    public boolean hasOverdueLoans(Long readerId, LocalDate today) {
        return jpa.existsByReaderIdAndReturnedAtIsNullAndDueDateBefore(readerId, today);
    }

    @Override
    public long countActiveHomeLoans(Long readerId) {
        return jpa.countByReaderIdAndReturnedAtIsNullAndMode(readerId, LoanMode.HOME);
    }

    @Override
    public List<Loan> search(LoanFilter filter, LocalDate today) {
        return jpa.search(filter.readerId(), filter.activeOnly(), filter.overdueOnly(), today).stream()
            .map(EntityMapper::toDomain)
            .toList();
    }

    @Override
    public List<Loan> findByReader(Long readerId) {
        return jpa.findByReaderIdOrderByBorrowedAtDescIdDesc(readerId).stream().map(EntityMapper::toDomain).toList();
    }
}
