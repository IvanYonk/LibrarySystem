package bg.tuvarna.library.infrastructure.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Превръща текст в списък от „думи-основи“ (токени) за класификатора.
 * <ol>
 *     <li>малки букви;</li>
 *     <li>разделяне по всичко, което не е буква;</li>
 *     <li>премахване на къси и служебни думи („и“, „на“, „за“…);</li>
 *     <li>опростено стемиране – думата се съкращава до първите 6 букви, за да
 *         „история“, „истории“ и „исторически“ дадат една и съща основа.</li>
 * </ol>
 */
final class TextTokenizer {

    static final int STEM_LENGTH = 6;
    private static final Locale BG = Locale.forLanguageTag("bg");

    private static final Set<String> STOP_WORDS = Set.of(
        "и", "в", "във", "на", "за", "от", "с", "със", "по", "при", "към", "до", "да", "се", "не", "че",
        "как", "какво", "това", "този", "тази", "тези", "един", "една", "едно", "или", "но", "а", "ще",
        "има", "са", "е", "съм", "сме", "сте", "бил", "била", "било", "му", "ми", "ти", "си", "ни", "ви",
        "им", "го", "я", "ги", "тя", "той", "те", "ние", "вие", "аз", "след", "преди", "между", "срещу",
        "без", "под", "над", "из", "през", "около", "много", "още", "вече", "само", "така", "където",
        "когато", "който", "която", "което", "които", "чрез", "обичам", "харесвам", "искам", "книга",
        "книги", "книгата", "четене", "чета", "нещо", "бих", "искал", "искала", "интересува", "интересуват"
    );

    private TextTokenizer() {
    }

    /** Двойка: оригиналната дума и нейната основа. */
    record Token(String word, String stem) {
    }

    static List<Token> tokenize(String text) {
        List<Token> tokens = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return tokens;
        }
        for (String raw : text.toLowerCase(BG).split("[^\\p{L}]+")) {
            if (raw.length() < 3 || STOP_WORDS.contains(raw)) {
                continue;
            }
            String stem = raw.length() > STEM_LENGTH ? raw.substring(0, STEM_LENGTH) : raw;
            tokens.add(new Token(raw, stem));
        }
        return tokens;
    }

    static List<String> stems(String text) {
        return tokenize(text).stream().map(Token::stem).toList();
    }
}
