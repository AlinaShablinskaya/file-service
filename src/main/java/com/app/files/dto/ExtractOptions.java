package com.app.files.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ExtractOptions(String format, Boolean force, Boolean spellCheck,
                             String title, String author, String lang, String type,
                             String source, Integer year, List<String> fields) {

    public boolean forceOrDefault() {
        return Boolean.TRUE.equals(force);
    }

    public boolean spellCheckOrDefault() {
        return spellCheck == null || spellCheck;
    }
}
