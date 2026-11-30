package bg.tuvarna.library.api.security;

import bg.tuvarna.library.application.port.AccountRepository;
import bg.tuvarna.library.domain.account.Account;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/** Зарежда потребителя при вход (по имейл) през порта AccountRepository. */
@Service
public class LibraryUserDetailsService implements UserDetailsService {

    private final AccountRepository accounts;

    public LibraryUserDetailsService(AccountRepository accounts) {
        this.accounts = accounts;
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        Account account = accounts.findByEmail(email == null ? "" : email)
            .orElseThrow(() -> new UsernameNotFoundException("Невалиден имейл или парола."));
        return new LibraryUser(account.getId(), account.getEmail(), account.getPasswordHash(), account.getRole(),
            account.isActive());
    }
}
