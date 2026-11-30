package bg.tuvarna.library.api.web;

/** Изрази за {@code @PreAuthorize}. */
final class Roles {

    static final String STAFF = "hasAnyRole('ADMIN','OPERATOR')";
    static final String ADMIN = "hasRole('ADMIN')";

    private Roles() {
    }
}
