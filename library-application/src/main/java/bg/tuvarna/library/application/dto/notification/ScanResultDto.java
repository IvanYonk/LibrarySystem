package bg.tuvarna.library.application.dto.notification;

/** Резултат от проверката за събития: колко нови известия са създадени. */
public record ScanResultDto(int overdueNotifications, int archiveNotifications) {
}
