package bg.tuvarna.library.infrastructure.ai;

import static org.assertj.core.api.Assertions.assertThat;

import bg.tuvarna.library.application.dto.ai.GenrePrediction;
import bg.tuvarna.library.application.dto.ai.ModelInfoDto;
import bg.tuvarna.library.application.dto.ai.TrainingExample;
import java.time.Clock;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Тестове на AI модела: обучение, прогнози, оценка и възпроизводимост. */
class NaiveBayesGenreClassifierTest {

    private NaiveBayesGenreClassifier classifier;

    @BeforeEach
    void setUp() {
        classifier = new NaiveBayesGenreClassifier(Clock.systemUTC());
    }

    @Test
    void trainsOnBaseDataAndReportsTestMetrics() {
        ModelInfoDto info = classifier.train(List.of());

        assertThat(info.genres()).hasSize(10).contains("Фентъзи", "Научна фантастика", "Криминален роман");
        assertThat(info.trainingExamples() + info.testExamples()).isEqualTo(106);
        assertThat(info.testExamples()).isGreaterThanOrEqualTo(20);
        assertThat(info.accuracy()).isGreaterThanOrEqualTo(0.6);
        assertThat(info.macroF1()).isGreaterThan(0.5);
        assertThat(info.vocabularySize()).isGreaterThan(200);
    }

    @Test
    void predictsGenreFromInterests() {
        classifier.train(List.of());

        assertThat(classifier.predict("Харесвам дракони, магьосници и вълшебни кралства").genre()).isEqualTo("Фентъзи");
        assertThat(classifier.predict("космически кораб и роботи в бъдещето").genre()).isEqualTo("Научна фантастика");
        assertThat(classifier.predict("детектив разследва убийство").genre()).isEqualTo("Криминален роман");
        assertThat(classifier.predict("алгоритми, програмиране и машинно обучение").genre()).isEqualTo("Технологии");
    }

    @Test
    void probabilitiesSumToOneAndRecognizedWordsAreReported() {
        classifier.train(List.of());

        GenrePrediction prediction = classifier.predict("Магия и дракони");

        double sum = prediction.probabilities().values().stream().mapToDouble(Double::doubleValue).sum();
        assertThat(sum).isCloseTo(1.0, org.assertj.core.data.Offset.offset(1e-9));
        assertThat(prediction.confidence()).isEqualTo(prediction.probabilities().get(prediction.genre()));
        assertThat(prediction.recognizedWords()).contains("магия", "дракони");
    }

    @Test
    void unknownTextGivesNoPrediction() {
        classifier.train(List.of());

        GenrePrediction prediction = classifier.predict("qwerty asdf 123");

        assertThat(prediction.hasPrediction()).isFalse();
        assertThat(prediction.recognizedWords()).isEmpty();
    }

    @Test
    void additionalExamplesExtendTheModel() {
        classifier.train(List.of());
        assertThat(classifier.predict("кулинария рецепти готвене").hasPrediction()).isFalse();

        classifier.train(List.of(
            new TrainingExample("Рецепти за готвене и кулинария у дома", "Кулинария"),
            new TrainingExample("Кулинария сладкиши и тестени рецепти", "Кулинария"),
            new TrainingExample("Готвене на вкусни ястия по рецепти", "Кулинария")
        ));

        assertThat(classifier.info().genres()).contains("Кулинария");
        assertThat(classifier.predict("кулинария рецепти готвене").genre()).isEqualTo("Кулинария");
    }

    @Test
    void trainingIsReproducible() {
        ModelInfoDto first = classifier.train(List.of());
        ModelInfoDto second = new NaiveBayesGenreClassifier(Clock.systemUTC()).train(List.of());

        assertThat(second.accuracy()).isEqualTo(first.accuracy());
        assertThat(second.macroF1()).isEqualTo(first.macroF1());
    }

    @Test
    void tokenizerStemsAndDropsStopWords() {
        List<String> stems = TextTokenizer.stems("Историята и историите на България");

        assertThat(stems).containsExactly("истори", "истори", "българ");
        assertThat(NaiveBayesGenreClassifier.posterior(
            NaiveBayesGenreClassifier.fit(List.of(
                new TrainingExample("магия дракон", "A"),
                new TrainingExample("космос робот", "B"))),
            List.of("магия"))).containsOnlyKeys("A", "B").satisfies(p -> assertThat(p.get("A")).isGreaterThan(p.get("B")));
    }
}
