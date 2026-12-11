package com.app.files.extract;

import com.app.platform.core.validation.ValidationException;
import org.apache.lucene.analysis.hunspell.Dictionary;
import org.apache.lucene.analysis.hunspell.Hunspell;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.text.ParseException;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class SpellCheckerService {

    private static final String DICT_VERSION = "4f1df64";

    private static final Pattern WORD = Pattern.compile("\\p{L}+(?:['’\\-]\\p{L}+)*");

    private static final double UNSUPPORTED_SHARE = 0.5;
    private static final int SAMPLE_SIZE = 20;

    private record LoadedDictionary(String code, String version,
                                    Character.UnicodeScript script, Hunspell hunspell) {

        String id() {
            return code + "@" + version;
        }
    }

    private static final List<LoadedDictionary> DICTIONARIES = List.of(
            new LoadedDictionary("ru_RU", DICT_VERSION, Character.UnicodeScript.CYRILLIC, load("ru_RU")),
            new LoadedDictionary("en_US", DICT_VERSION, Character.UnicodeScript.LATIN, load("en_US")));

    public record WordFrequency(String word, long count) {
    }

    public record SpellResult(long words, long unknown, long unknownUnique, double rate,
                              List<WordFrequency> sample, List<String> dictionaries,
                              LocalDateTime checkedAt) {
    }

    public SpellResult check(String text) {
        Map<String, Long> unknownCounts = new LinkedHashMap<>();
        long words = 0;
        long unknown = 0;
        long unsupportedWords = 0;
        Matcher matcher = WORD.matcher(text);
        while (matcher.find()) {
            words++;
            String word = matcher.group();
            Hunspell dictionary = dictionaryFor(word);
            if (dictionary == null) {
                unsupportedWords++;
                continue;
            }
            String lower = word.toLowerCase(Locale.ROOT);
            if (!dictionary.spell(word) && !dictionary.spell(lower)) {
                unknown++;
                unknownCounts.merge(lower, 1L, Long::sum);
            }
        }
        if (words > 0 && unsupportedWords > words * UNSUPPORTED_SHARE) {
            throw new ValidationException(Map.of("file", List.of(
                    "Spell check is not supported for this language: dictionaries cover Russian and English only")));
        }

        double rate = words == 0 ? 0.0 : (double) unknown / words;
        List<String> ids = DICTIONARIES.stream().map(LoadedDictionary::id).toList();
        return new SpellResult(words, unknown, unknownCounts.size(), rate, top(unknownCounts),
                ids, LocalDateTime.now());
    }

    private static Hunspell dictionaryFor(String word) {
        Character.UnicodeScript script = Character.UnicodeScript.of(word.charAt(0));
        for (LoadedDictionary dictionary : DICTIONARIES) {
            if (dictionary.script() == script) {
                return dictionary.hunspell();
            }
        }
        return null;
    }

    private static List<WordFrequency> top(Map<String, Long> counts) {
        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(SAMPLE_SIZE)
                .map(entry -> new WordFrequency(entry.getKey(), entry.getValue()))
                .toList();
    }

    private static Hunspell load(String code) {
        try (InputStream aff = new ClassPathResource("dict/" + code + ".aff").getInputStream();
             InputStream dic = new ClassPathResource("dict/" + code + ".dic").getInputStream()) {
            return new Hunspell(new Dictionary(new ByteBuffersDirectory(), code, aff, dic));
        } catch (IOException | ParseException e) {
            throw new IllegalStateException("Failed to load hunspell dictionary " + code, e);
        }
    }
}
