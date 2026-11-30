package bg.tuvarna.library.application.dto.ai;

import java.util.List;
import java.util.Map;

/**
 * Резултат от класификатора.
 *
 * @param genre            най-вероятният жанр или {@code null}, ако няма разпознати думи
 * @param confidence       вероятност на избрания жанр (0–1)
 * @param recognizedWords  думи от текста, които моделът познава
 * @param probabilities    вероятност за всеки жанр
 */
public record GenrePrediction(String genre, double confidence, List<String> recognizedWords,
                              Map<String, Double> probabilities) {

    public boolean hasPrediction() {
        return genre != null;
    }
}
