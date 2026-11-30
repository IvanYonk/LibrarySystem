package bg.tuvarna.library.infrastructure.persistence.jpa;

import bg.tuvarna.library.domain.lending.LoanMode;
import bg.tuvarna.library.infrastructure.persistence.entity.LoanEntity;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LoanJpaRepository extends JpaRepository<LoanEntity, Long> {

    boolean existsByCopyIdAndReturnedAtIsNull(Long copyId);

    boolean existsByReaderIdAndReturnedAtIsNull(Long readerId);

    boolean existsByReaderIdAndReturnedAtIsNullAndDueDateBefore(Long readerId, LocalDate date);

    long countByReaderIdAndReturnedAtIsNullAndMode(Long readerId, LoanMode mode);

    List<LoanEntity> findByReaderIdOrderByBorrowedAtDescIdDesc(Long readerId);

    @Query("select l.copyId from LoanEntity l where l.returnedAt is null and l.copyId in :copyIds")
    List<Long> findActiveCopyIds(@Param("copyIds") Collection<Long> copyIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from LoanEntity l where l.id = :id")
    Optional<LoanEntity> lockById(@Param("id") Long id);

    @Query("""
        select l from LoanEntity l
        where (:readerId is null or l.readerId = :readerId)
          and (:activeOnly = false or l.returnedAt is null)
          and (:overdueOnly = false or (l.returnedAt is null and l.dueDate < :today))
        order by l.borrowedAt desc, l.id desc
        """)
    List<LoanEntity> search(@Param("readerId") Long readerId, @Param("activeOnly") boolean activeOnly,
                            @Param("overdueOnly") boolean overdueOnly, @Param("today") LocalDate today);
}
