package bg.tuvarna.library.application.dto.lending;

/** Филтър за справката за заемания. */
public record LoanFilter(Long readerId, boolean activeOnly, boolean overdueOnly) {

    public static LoanFilter all() {
        return new LoanFilter(null, false, false);
    }

    public LoanFilter forReader(Long id) {
        return new LoanFilter(id, activeOnly, overdueOnly);
    }
}
