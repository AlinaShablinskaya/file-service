package com.app.files.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.io.InputStream;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record FileContent(String mimeType, long size, InputStream data, String base64,
                          Integer width, Integer height) {

    public static FileContent ofStream(String mimeType, long size, InputStream data) {
        return new FileContent(mimeType, size, data, null, null, null);
    }

    public static FileContent ofBase64(String mimeType, long size, String base64,
                                       Integer width, Integer height) {
        return new FileContent(mimeType, size, null, base64, width, height);
    }
}
