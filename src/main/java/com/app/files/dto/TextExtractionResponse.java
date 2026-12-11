package com.app.files.dto;

import com.app.files.extract.ExtractionWarning;

import java.util.List;

public record TextExtractionResponse(
        Origin origin,
        Artifact result,
        Metrics metrics,
        String textPreview) {

    public record Origin(String name, String mimeType, long size, String sha256) {
    }

    public record Artifact(String id, String path, String name, long size, String sha256) {
    }

    public record Metrics(long chars, SpellMetric spell, List<ExtractionWarning> warnings) {
    }

    public record SpellMetric(double rate, long words, long unknown, long unknownUnique,
                              List<WordCount> sample, List<String> dictionaries, String checkedAt) {
    }

    public record WordCount(String word, long count) {
    }
}
