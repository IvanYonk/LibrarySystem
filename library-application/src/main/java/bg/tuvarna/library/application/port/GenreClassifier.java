package bg.tuvarna.library.application.port;

import bg.tuvarna.library.application.dto.ai.GenrePrediction;
import bg.tuvarna.library.application.dto.ai.ModelInfoDto;
import bg.tuvarna.library.application.dto.ai.TrainingExample;
import java.util.List;

/**
 * AI порт: класификатор, който по текст (интереси на читателя или описание на книга)
 * предсказва жанр. Реализацията (Multinomial Naive Bayes) е в infrastructure.
 */
public interface GenreClassifier {

    /** Обучава модела наново: базовият обучаващ набор + подадените примери. */
    ModelInfoDto train(List<TrainingExample> additionalExamples);

    GenrePrediction predict(String text);

    ModelInfoDto info();
}
