package bg.tuvarna.library;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Входна точка на приложението (аналог на Program.cs).
 *
 * <p>Класът е в корена {@code bg.tuvarna.library}, за да може Spring да открие компонентите
 * от всички модули: api (контролери), infrastructure (JPA адаптери, entity класове).
 * Use case услугите от application слоя не съдържат Spring анотации – те се регистрират
 * изрично в {@link bg.tuvarna.library.api.config.ApplicationConfig}.</p>
 */
@SpringBootApplication
@EnableScheduling
public class LibraryApplication {

    public static void main(String[] args) {
        SpringApplication.run(LibraryApplication.class, args);
    }
}
