package bg.tuvarna.library.application.dto.ai;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Информация за обучения модел и оценката му върху отделен тестов дял.
 *
 * @param accuracy дял на верните прогнози в тестовия дял
 * @param macroF1  средно F1 по жанрове
 */
public record ModelInfoDto(
    String algorithm,
    LocalDateTime trainedAt,
    int trainingExamples,
    int testExamples,
    int vocabularySize,
    List<String> genres,
    double accuracy,
    double macroF1
) {
}
