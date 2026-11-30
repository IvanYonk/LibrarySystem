package bg.tuvarna.library.application.port;

/** Порт за хеширане на пароли (реализация с BCrypt в infrastructure). */
public interface PasswordHasher {

    String hash(String rawPassword);
}
