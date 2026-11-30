package bg.tuvarna.library.infrastructure.persistence.jpa;

import bg.tuvarna.library.domain.account.Role;
import bg.tuvarna.library.infrastructure.persistence.entity.AccountEntity;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data репозиторий (аналог на DbSet в EF Core) – заявките се генерират от имената на методите. */
public interface AccountJpaRepository extends JpaRepository<AccountEntity, Long> {

    Optional<AccountEntity> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<AccountEntity> findByRoleInAndActiveTrue(Collection<Role> roles);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from AccountEntity a where a.id = :id")
    Optional<AccountEntity> lockById(@Param("id") Long id);

    @Query("""
        select a from AccountEntity a
        where (:role is null or a.role = :role)
          and (:active is null or a.active = :active)
          and (:query is null or lower(a.fullName) like :query or lower(a.email) like :query)
        order by a.fullName
        """)
    List<AccountEntity> search(@Param("role") Role role, @Param("active") Boolean active,
                               @Param("query") String query);
}
