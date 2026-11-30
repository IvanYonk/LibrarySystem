package bg.tuvarna.library.infrastructure.persistence.adapter;

import bg.tuvarna.library.application.dto.account.AccountFilter;
import bg.tuvarna.library.application.port.AccountRepository;
import bg.tuvarna.library.domain.account.Account;
import bg.tuvarna.library.domain.account.Role;
import bg.tuvarna.library.infrastructure.persistence.entity.AccountEntity;
import bg.tuvarna.library.infrastructure.persistence.jpa.AccountJpaRepository;
import bg.tuvarna.library.infrastructure.persistence.mapper.EntityMapper;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Repository;

/** Адаптер: реализира порта AccountRepository с JPA. */
@Repository
public class JpaAccountRepository implements AccountRepository {

    private final AccountJpaRepository jpa;

    public JpaAccountRepository(AccountJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Account save(Account account) {
        AccountEntity entity = account.getId() == null
            ? new AccountEntity()
            : jpa.findById(account.getId()).orElseGet(AccountEntity::new);
        AccountEntity saved = jpa.save(EntityMapper.copyInto(account, entity));
        account.assignId(saved.getId());
        return account;
    }

    @Override
    public Optional<Account> findById(Long id) {
        return jpa.findById(id).map(EntityMapper::toDomain);
    }

    @Override
    public Optional<Account> findByIdForUpdate(Long id) {
        return jpa.lockById(id).map(EntityMapper::toDomain);
    }

    @Override
    public Optional<Account> findByEmail(String email) {
        return jpa.findByEmailIgnoreCase(email.trim()).map(EntityMapper::toDomain);
    }

    @Override
    public boolean existsByEmail(String email) {
        return jpa.existsByEmailIgnoreCase(email.trim());
    }

    @Override
    public List<Account> search(AccountFilter filter) {
        return jpa.search(filter.role(), filter.active(), Like.pattern(filter.query())).stream()
            .map(EntityMapper::toDomain)
            .toList();
    }

    @Override
    public List<Account> findAllById(Collection<Long> ids) {
        return ids.isEmpty() ? List.of() : jpa.findAllById(ids).stream().map(EntityMapper::toDomain).toList();
    }

    @Override
    public List<Account> findActiveStaff() {
        return jpa.findByRoleInAndActiveTrue(Set.of(Role.ADMIN, Role.OPERATOR)).stream()
            .map(EntityMapper::toDomain)
            .toList();
    }

    @Override
    public long count() {
        return jpa.count();
    }
}
