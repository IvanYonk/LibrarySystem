package bg.tuvarna.library.application.common;

import java.util.function.Supplier;

/** Търсеният запис не съществува (HTTP 404). */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }

    public static Supplier<NotFoundException> of(String what) {
        return () -> new NotFoundException(what + " не е намерен(а).");
    }
}
