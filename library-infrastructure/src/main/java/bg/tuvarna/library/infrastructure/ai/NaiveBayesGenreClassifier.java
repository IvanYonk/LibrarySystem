package bg.tuvarna.library.infrastructure.ai;

import bg.tuvarna.library.application.dto.ai.GenrePrediction;
import bg.tuvarna.library.application.dto.ai.ModelInfoDto;
import bg.tuvarna.library.application.dto.ai.TrainingExample;
import bg.tuvarna.library.application.port.GenreClassifier;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Component;

/**
 * AI модел: Multinomial Naive Bayes класификатор на жанрове, обучаван в самото приложение.
 *
 * <p><b>Данни:</b> базов набор {@code ai/training.csv} (кратки описания с етикет – жанр)
 * плюс заглавията и описанията на книгите от каталога.</p>
 *
 * <p><b>Обучение:</b> за всеки жанр се броят думите-основи. Вероятността
 * P(жанр | текст) ∝ P(жанр) · ∏ P(дума | жанр), с изглаждане на Лаплас (α = 1),
 * изчислена в логаритми, за да няма препълване.</p>
 *
 * <p><b>Оценка:</b> преди окончателното обучение 20% от примерите на всеки жанр се отделят
 * за тест (фиксиран seed 42 – резултатът е възпроизводим); отчитат се accuracy и macro F1.
 * След това моделът се обучава върху всички примери.</p>
 */
@Component
public class NaiveBayesGenreClassifier implements GenreClassifier {

    private static final Logger LOG = LogManager.getLogger(NaiveBayesGenreClassifier.class);
    static final String TRAINING_RESOURCE = "/ai/training.csv";
    private static final double ALPHA = 1.0;
    private static final double TEST_SHARE = 0.2;
    private static final long SEED = 42L;

    private final Clock clock;
    private final List<TrainingExample> baseExamples;
    private final AtomicReference<State> state = new AtomicReference<>();

    public NaiveBayesGenreClassifier(Clock clock) {
        this.clock = clock;
        this.baseExamples = loadBaseExamples();
    }

    private record State(Model model, ModelInfoDto info) {
    }

    /** Обучен модел – неизменяем, затова е безопасен при едновременни заявки. */
    record Model(List<String> genres, Map<String, Double> logPrior, Map<String, Map<String, Double>> logLikelihood,
                 Map<String, Double> logUnseen, Set<String> vocabulary) {
    }

    @Override
    public ModelInfoDto train(List<TrainingExample> additionalExamples) {
        List<TrainingExample> all = merge(baseExamples, additionalExamples);
        Split split = stratifiedSplit(all);
        Model evaluationModel = fit(split.train());
        Metrics metrics = evaluate(evaluationModel, split.test());

        Model finalModel = fit(all);
        ModelInfoDto info = new ModelInfoDto(
            "Multinomial Naive Bayes (Laplace α=1)",
            LocalDateTime.now(clock),
            split.train().size(),
            split.test().size(),
            finalModel.vocabulary().size(),
            finalModel.genres(),
            metrics.accuracy(),
            metrics.macroF1()
        );
        state.set(new State(finalModel, info));
        LOG.info("Genre model trained: {} examples, {} genres, vocabulary {}, test accuracy {}, macro F1 {}",
            all.size(), finalModel.genres().size(), finalModel.vocabulary().size(), metrics.accuracy(),
            metrics.macroF1());
        return info;
    }

    @Override
    public GenrePrediction predict(String text) {
        Model model = current().model();
        List<TextTokenizer.Token> tokens = TextTokenizer.tokenize(text).stream()
            .filter(t -> model.vocabulary().contains(t.stem()))
            .toList();
        if (tokens.isEmpty()) {
            return new GenrePrediction(null, 0, List.of(), Map.of());
        }
        Map<String, Double> probabilities = posterior(model, tokens.stream().map(TextTokenizer.Token::stem).toList());
        Map.Entry<String, Double> best = probabilities.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .orElseThrow();
        List<String> recognized = tokens.stream().map(TextTokenizer.Token::word)
            .collect(Collectors.toCollection(LinkedHashSet::new)).stream().toList();
        return new GenrePrediction(best.getKey(), best.getValue(), recognized, probabilities);
    }

    @Override
    public ModelInfoDto info() {
        return current().info();
    }

    private State current() {
        State current = state.get();
        if (current == null) {
            train(List.of());
            current = state.get();
        }
        return current;
    }

    // ------------------------------------------------------------------ обучение

    static Model fit(List<TrainingExample> examples) {
        Map<String, Integer> docsPerGenre = new TreeMap<>();
        Map<String, Map<String, Integer>> wordCounts = new HashMap<>();
        Map<String, Integer> totalWords = new HashMap<>();
        Set<String> vocabulary = new HashSet<>();

        for (TrainingExample example : examples) {
            String genre = example.genre();
            docsPerGenre.merge(genre, 1, Integer::sum);
            for (String stem : TextTokenizer.stems(example.text())) {
                vocabulary.add(stem);
                wordCounts.computeIfAbsent(genre, g -> new HashMap<>()).merge(stem, 1, Integer::sum);
                totalWords.merge(genre, 1, Integer::sum);
            }
        }

        int documents = examples.size();
        int vocabularySize = Math.max(1, vocabulary.size());
        Map<String, Double> logPrior = new LinkedHashMap<>();
        Map<String, Map<String, Double>> logLikelihood = new HashMap<>();
        Map<String, Double> logUnseen = new HashMap<>();
        for (Map.Entry<String, Integer> entry : docsPerGenre.entrySet()) {
            String genre = entry.getKey();
            logPrior.put(genre, Math.log((double) entry.getValue() / documents));
            double denominator = totalWords.getOrDefault(genre, 0) + ALPHA * vocabularySize;
            Map<String, Double> likelihood = new HashMap<>();
            wordCounts.getOrDefault(genre, Map.of())
                .forEach((stem, count) -> likelihood.put(stem, Math.log((count + ALPHA) / denominator)));
            logLikelihood.put(genre, likelihood);
            logUnseen.put(genre, Math.log(ALPHA / denominator));
        }
        return new Model(List.copyOf(docsPerGenre.keySet()), logPrior, logLikelihood, logUnseen,
            Collections.unmodifiableSet(vocabulary));
    }

    /** P(жанр | думи) за всеки жанр (softmax върху логаритмичните оценки). */
    static Map<String, Double> posterior(Model model, List<String> stems) {
        Map<String, Double> scores = new LinkedHashMap<>();
        for (String genre : model.genres()) {
            double score = model.logPrior().get(genre);
            Map<String, Double> likelihood = model.logLikelihood().get(genre);
            double unseen = model.logUnseen().get(genre);
            for (String stem : stems) {
                score += likelihood.getOrDefault(stem, unseen);
            }
            scores.put(genre, score);
        }
        double max = scores.values().stream().mapToDouble(Double::doubleValue).max().orElse(0);
        double sum = scores.values().stream().mapToDouble(s -> Math.exp(s - max)).sum();
        Map<String, Double> probabilities = new LinkedHashMap<>();
        scores.forEach((genre, score) -> probabilities.put(genre, Math.exp(score - max) / sum));
        return probabilities;
    }

    // ------------------------------------------------------------------ оценка

    record Split(List<TrainingExample> train, List<TrainingExample> test) {
    }

    record Metrics(double accuracy, double macroF1) {
    }

    static Split stratifiedSplit(List<TrainingExample> examples) {
        Map<String, List<TrainingExample>> byGenre = examples.stream()
            .collect(Collectors.groupingBy(TrainingExample::genre, TreeMap::new, Collectors.toList()));
        Random random = new Random(SEED);
        List<TrainingExample> train = new ArrayList<>();
        List<TrainingExample> test = new ArrayList<>();
        for (List<TrainingExample> group : byGenre.values()) {
            List<TrainingExample> shuffled = new ArrayList<>(group);
            shuffled.sort(Comparator.comparing(TrainingExample::text));
            Collections.shuffle(shuffled, random);
            int testCount = group.size() >= 3 ? Math.max(1, (int) Math.round(group.size() * TEST_SHARE)) : 0;
            test.addAll(shuffled.subList(0, testCount));
            train.addAll(shuffled.subList(testCount, shuffled.size()));
        }
        return new Split(train, test);
    }

    static Metrics evaluate(Model model, List<TrainingExample> test) {
        if (test.isEmpty()) {
            return new Metrics(0, 0);
        }
        Map<String, Integer> truePositive = new HashMap<>();
        Map<String, Integer> falsePositive = new HashMap<>();
        Map<String, Integer> falseNegative = new HashMap<>();
        int correct = 0;
        for (TrainingExample example : test) {
            Map<String, Double> p = posterior(model, TextTokenizer.stems(example.text()));
            String predicted = p.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey)
                .orElse(null);
            if (example.genre().equals(predicted)) {
                correct++;
                truePositive.merge(example.genre(), 1, Integer::sum);
            } else {
                falseNegative.merge(example.genre(), 1, Integer::sum);
                if (predicted != null) {
                    falsePositive.merge(predicted, 1, Integer::sum);
                }
            }
        }
        Set<String> genres = test.stream().map(TrainingExample::genre).collect(Collectors.toSet());
        double f1Sum = 0;
        for (String genre : genres) {
            double tp = truePositive.getOrDefault(genre, 0);
            double precisionDenominator = tp + falsePositive.getOrDefault(genre, 0);
            double recallDenominator = tp + falseNegative.getOrDefault(genre, 0);
            double precision = precisionDenominator == 0 ? 0 : tp / precisionDenominator;
            double recall = recallDenominator == 0 ? 0 : tp / recallDenominator;
            f1Sum += precision + recall == 0 ? 0 : 2 * precision * recall / (precision + recall);
        }
        return new Metrics(round((double) correct / test.size()), round(f1Sum / genres.size()));
    }

    // ------------------------------------------------------------------ данни

    private static List<TrainingExample> merge(List<TrainingExample> base, List<TrainingExample> extra) {
        Map<String, TrainingExample> unique = new LinkedHashMap<>();
        for (TrainingExample e : base) {
            unique.putIfAbsent(e.text().strip().toLowerCase(), e);
        }
        for (TrainingExample e : extra == null ? List.<TrainingExample>of() : extra) {
            if (e.text() != null && !e.text().isBlank() && e.genre() != null && !e.genre().isBlank()) {
                unique.putIfAbsent(e.text().strip().toLowerCase(), new TrainingExample(e.text().strip(), e.genre().strip()));
            }
        }
        return List.copyOf(unique.values());
    }

    static List<TrainingExample> loadBaseExamples() {
        try (InputStream in = NaiveBayesGenreClassifier.class.getResourceAsStream(TRAINING_RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Missing training data " + TRAINING_RESOURCE);
            }
            List<TrainingExample> examples = new ArrayList<>();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String line;
                boolean header = true;
                while ((line = reader.readLine()) != null) {
                    if (header) {
                        header = false;
                        continue;
                    }
                    int comma = line.lastIndexOf(',');
                    if (line.isBlank() || comma <= 0) {
                        continue;
                    }
                    examples.add(new TrainingExample(line.substring(0, comma).strip(), line.substring(comma + 1).strip()));
                }
            }
            return List.copyOf(examples);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static double round(double value) {
        return Math.round(value * 1000) / 1000.0;
    }
}
