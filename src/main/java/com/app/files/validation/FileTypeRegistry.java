package com.app.files.validation;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class FileTypeRegistry {

    private static final String MIME_TYPES_RESOURCE = "mime-types.json";

    private static final Map<String, List<Signature>> SIGNATURES_BY_MIME = new HashMap<>();

    private static final Map<String, String> MIME_BY_EXTENSION = new HashMap<>();

    private static final Map<String, String> MIME_ALIASES = Map.of(
            "application/fb2+xml", "application/fictionbook+xml",
            "application/x-fictionbook+xml", "application/fictionbook+xml",
            "text/rtf", "application/rtf");

    static {
        loadMimeTypes();
    }

    public String mimeByExtension(String extension) {
        return MIME_BY_EXTENSION.get(extension);
    }

    public String normalize(String mimeType) {
        if (mimeType == null) {
            return null;
        }
        return MIME_ALIASES.getOrDefault(mimeType, mimeType);
    }

    public boolean matchesSignature(String mimeType, byte[] head) {
        if (mimeType == null || head == null || head.length < 12) {
            return true;
        }
        List<Signature> signatures = SIGNATURES_BY_MIME.get(mimeType);
        if (signatures == null) {
            return true;
        }
        for (Signature signature : signatures) {
            if (signature.matches(head)) {
                return true;
            }
        }
        return false;
    }

    private static void loadMimeTypes() {
        ObjectMapper mapper = new ObjectMapper();
        try (InputStream in = new ClassPathResource(MIME_TYPES_RESOURCE).getInputStream()) {
            for (JsonNode entry : mapper.readTree(in)) {
                String mime = entry.get("mimeType").asText();
                for (JsonNode extension : entry.get("extensions")) {
                    MIME_BY_EXTENSION.putIfAbsent(extension.asText(), mime);
                }
                if (entry.has("signatures")) {
                    List<Signature> signatures = new ArrayList<>();
                    for (JsonNode signature : entry.get("signatures")) {
                        signatures.add(Signature.of(
                                signature.get("offset").asInt(),
                                signature.get("bytes").asText()));
                    }
                    SIGNATURES_BY_MIME.put(mime, List.copyOf(signatures));
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load " + MIME_TYPES_RESOURCE, e);
        }
    }

    private record Signature(int offset, byte[] bytes, boolean[] wildcards) {

        static Signature of(int offset, String hex) {
            int length = hex.length() / 2;
            byte[] bytes = new byte[length];
            boolean[] wildcards = new boolean[length];
            for (int i = 0; i < length; i++) {
                String pair = hex.substring(i * 2, i * 2 + 2);
                if (pair.equals("??")) {
                    wildcards[i] = true;
                } else {
                    bytes[i] = (byte) Integer.parseInt(pair, 16);
                }
            }
            return new Signature(offset, bytes, wildcards);
        }

        boolean matches(byte[] head) {
            if (head.length < offset + bytes.length) {
                return false;
            }
            for (int i = 0; i < bytes.length; i++) {
                if (!wildcards[i] && head[offset + i] != bytes[i]) {
                    return false;
                }
            }
            return true;
        }
    }
}
