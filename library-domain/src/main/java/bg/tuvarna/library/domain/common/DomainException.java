package bg.tuvarna.library.domain.common;

/**
 * Нарушено бизнес правило. Съобщението е на български и се показва на потребителя.
 */
public class DomainException extends RuntimeException {

    public DomainException(String message) {
        super(message);
    }
}
