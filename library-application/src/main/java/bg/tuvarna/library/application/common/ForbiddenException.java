package bg.tuvarna.library.application.common;

/** Потребителят няма право да извърши операцията (HTTP 403). */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
