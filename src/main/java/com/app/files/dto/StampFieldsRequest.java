package com.app.files.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record StampFieldsRequest(String path, String title, String author, String lang,
                                 String type, String source, Integer year) {
}
