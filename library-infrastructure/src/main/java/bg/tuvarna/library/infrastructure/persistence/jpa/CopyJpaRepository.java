package bg.tuvarna.library.infrastructure.persistence.jpa;

import bg.tuvarna.library.infrastructure.persistence.entity.CopyEntity;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CopyJpaRepository extends JpaRepository<CopyEntity, Long> {

    boolean existsByInventoryNumberIgnoreCase(String inventoryNumber);

    List<CopyEntity> findByBookIdIn(Collection<Long> bookIds);

    /** PESSIMISTIC_WRITE → в SQL Server: SELECT ... WITH (UPDLOCK, HOLDLOCK, ROWLOCK). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CopyEntity c where c.id = :id")
    Optional<CopyEntity> lockById(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CopyEntity c where c.inventoryNumber = :number")
    Optional<CopyEntity> lockByInventoryNumber(@Param("number") String inventoryNumber);
}
