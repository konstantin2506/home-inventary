package ru.homeinventory.search;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Разобранный поисковый запрос. Совпадение — либо вся фраза целиком, либо все слова по отдельности
 * (порядок и соседство слов не важны). Регистр и лишние пробелы игнорируются.
 *
 * @param phrase LIKE-шаблон для всей фразы, например {@code %35 мм%}
 * @param tokens LIKE-шаблоны отдельных слов, например {@code [%35%, %мм%]}
 */
public record SearchQuery(String phrase, List<String> tokens) {

    static final int MAX_TOKENS = 8;
    static final int MAX_LENGTH = 200;

    public static SearchQuery parse(String raw) {
        if (raw == null) {
            return new SearchQuery("", List.of());
        }
        String normalized = raw.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
        if (normalized.length() > MAX_LENGTH) {
            normalized = normalized.substring(0, MAX_LENGTH);
        }
        if (normalized.isEmpty()) {
            return new SearchQuery("", List.of());
        }
        List<String> tokens = Arrays.stream(normalized.split(" "))
                .filter(t -> !t.isEmpty())
                .limit(MAX_TOKENS)
                .map(SearchQuery::like)
                .toList();
        return new SearchQuery(like(normalized), tokens);
    }

    public boolean isEmpty() {
        return phrase.isEmpty();
    }

    private static String like(String s) {
        return "%" + s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }
}
