package bg.tuvarna.library.infrastructure.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Общи технически bean-ове: часовник (часова зона) и BCrypt енкодер. */
@Configuration
public class InfrastructureConfig {

    @Bean
    public Clock clock(@Value("${library.time-zone:Europe/Sofia}") String zone) {
        return Clock.system(ZoneId.of(zone));
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
