package bg.tuvarna.library.api.config;

import bg.tuvarna.library.api.security.CurrentActorResolver;
import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Регистрира попълването на параметъра Actor в контролерите. */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final CurrentActorResolver actorResolver;

    public WebConfig(CurrentActorResolver actorResolver) {
        this.actorResolver = actorResolver;
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(actorResolver);
    }
}
