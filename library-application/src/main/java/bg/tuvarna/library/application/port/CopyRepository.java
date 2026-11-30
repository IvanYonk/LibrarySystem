package bg.tuvarna.library.application.port;

import bg.tuvarna.library.domain.catalog.Copy;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Порт за съхранение на екземпляри. */
public interface CopyRepository {

    Copy save(Copy copy);

    Optional<Copy> findById(Long id);

    /** Зарежда екземпляра със заключване на реда (защита при едновременно заемане). */
    Optional<Copy> findByIdForUpdate(Long id);

    Optional<Copy> findByInventoryNumberForUpdate(String inventoryNumber);

    boolean existsByInventoryNumber(String inventoryNumber);

    List<Copy> findByBookIds(Collection<Long> bookIds);

    List<Copy> findAllById(Collection<Long> ids);
}
