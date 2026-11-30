package bg.tuvarna.library.api.startup;

import bg.tuvarna.library.application.dto.ai.ModelInfoDto;
import bg.tuvarna.library.application.service.AccountService;
import bg.tuvarna.library.application.service.RecommendationService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * При стартиране:
 * <ol>
 *     <li>създава първия администратор, ако базата е празна;</li>
 *     <li>зарежда демонстрационни данни, ако е включено (library.demo-data.enabled);</li>
 *     <li>обучава AI модела с базовия набор и описанията от каталога.</li>
 * </ol>
 */
@Component
public class StartupRunner implements ApplicationRunner {

    private static final Logger LOG = LogManager.getLogger(StartupRunner.class);

    private final AccountService accounts;
    private final RecommendationService recommendations;
    private final DemoDataSeeder demoData;
    private final String adminEmail;
    private final String adminName;
    private final String adminPassword;
    private final boolean demoEnabled;

    public StartupRunner(AccountService accounts, RecommendationService recommendations, DemoDataSeeder demoData,
                         @Value("${library.bootstrap.admin-email}") String adminEmail,
                         @Value("${library.bootstrap.admin-name}") String adminName,
                         @Value("${library.bootstrap.admin-password}") String adminPassword,
                         @Value("${library.demo-data.enabled:false}") boolean demoEnabled) {
        this.accounts = accounts;
        this.recommendations = recommendations;
        this.demoData = demoData;
        this.adminEmail = adminEmail;
        this.adminName = adminName;
        this.adminPassword = adminPassword;
        this.demoEnabled = demoEnabled;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (accounts.ensureInitialAdmin(adminEmail, adminName, adminPassword)) {
            LOG.info("Initial administrator created: {}", adminEmail);
        }
        if (demoEnabled) {
            demoData.seedIfEmpty();
        }
        ModelInfoDto model = recommendations.retrainFromCatalog();
        LOG.info("AI model ready: {} genres, test accuracy {}", model.genres().size(), model.accuracy());
    }
}
