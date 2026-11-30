package bg.tuvarna.library.api.config;

import bg.tuvarna.library.application.common.Actor;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Swagger / OpenAPI документация на REST API-то: /swagger-ui.html */
@Configuration
public class OpenApiConfig {

    static {
        // Actor се попълва от сесията, не се подава от клиента.
        SpringDocUtils.getConfig().addRequestWrapperToIgnore(Actor.class);
    }

    @Bean
    public OpenAPI libraryOpenApi() {
        return new OpenAPI().info(new Info()
            .title("Библиотека – REST API")
            .version("1.0")
            .description("""
                API на информационната система „Библиотека“.

                Вход: POST /api/auth/login (form: email, password) – създава сесия.
                За заявки, които променят данни, е нужен CSRF хедър X-XSRF-TOKEN
                със стойността на бисквитката XSRF-TOKEN. Най-лесно: влезте през
                интерфейса на http://localhost:8080 и после отворете Swagger в същия браузър.
                """));
    }
}
