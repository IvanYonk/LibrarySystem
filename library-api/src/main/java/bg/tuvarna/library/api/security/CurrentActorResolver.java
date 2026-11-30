package bg.tuvarna.library.api.security;

import bg.tuvarna.library.application.common.Actor;
import bg.tuvarna.library.application.common.ForbiddenException;
import bg.tuvarna.library.application.port.AccountRepository;
import bg.tuvarna.library.domain.account.Account;
import org.springframework.core.MethodParameter;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * Позволява контролерите да приемат параметър {@code Actor actor}: попълва се от сесията.
 * Профилът се проверява наново при всяка заявка – отписан потребител губи достъп веднага.
 */
@Component
public class CurrentActorResolver implements HandlerMethodArgumentResolver {

    private final AccountRepository accounts;

    public CurrentActorResolver(AccountRepository accounts) {
        this.accounts = accounts;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return Actor.class.equals(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof LibraryUser user)) {
            return Actor.PUBLIC;
        }
        Account account = accounts.findById(user.id())
            .filter(Account::isActive)
            .orElseThrow(() -> new ForbiddenException("Профилът е неактивен."));
        return new Actor(account.getId(), account.getEmail(), account.getRole());
    }
}
