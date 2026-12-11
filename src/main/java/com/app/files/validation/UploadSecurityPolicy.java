package com.app.files.validation;

import com.app.platform.core.validation.ValidationException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
public class UploadSecurityPolicy {

    private static final Set<String> FORBIDDEN_EXTENSIONS = Set.of(
            "exe", "bat", "cmd", "com", "msi", "sh", "jar", "scr", "dll", "hta", "vbs", "ps1",
            "docm", "xlsm", "pptm");

    private static final int MAX_NAME_LENGTH = 255;

    private final FileTypeRegistry fileTypeRegistry;

    public UploadSecurityPolicy(FileTypeRegistry fileTypeRegistry) {
        this.fileTypeRegistry = fileTypeRegistry;
    }

    public void check(String originalName, String mimeType, byte[] head) {
        String canonical = fileTypeRegistry.normalize(mimeType);
        String extension = extensionOf(originalName);
        checkSuspiciousName(originalName);
        checkForbiddenExtension(extension);
        checkExtensionMimeMismatch(extension, canonical);
        if (!fileTypeRegistry.matchesSignature(canonical, head)) {
            throw validation("File content does not match declared mime type");
        }
    }

    private void checkSuspiciousName(String originalName) {
        if (originalName == null || originalName.isBlank()) {
            throw validation("File name is required");
        }
        if (originalName.length() > MAX_NAME_LENGTH) {
            throw validation("File name is too long");
        }
        if (originalName.contains("..") || originalName.contains("/") || originalName.contains("\\")) {
            throw validation("File name contains path elements");
        }
        if (originalName.chars().anyMatch(c -> c < 32)) {
            throw validation("File name contains control characters");
        }
    }

    private void checkForbiddenExtension(String extension) {
        if (FORBIDDEN_EXTENSIONS.contains(extension)) {
            throw validation("File type is not allowed");
        }
    }

    private void checkExtensionMimeMismatch(String extension, String mimeType) {
        if (extension.isEmpty() || mimeType == null) {
            return;
        }
        String expected = fileTypeRegistry.mimeByExtension(extension);
        if (expected == null || mimeType.equalsIgnoreCase(expected)) {
            return;
        }
        throw validation("File extension does not match declared mime type");
    }

    private static String extensionOf(String originalName) {
        int dot = originalName.lastIndexOf('.');
        if (dot < 0 || dot == originalName.length() - 1) {
            return "";
        }
        return originalName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static ValidationException validation(String message) {
        return new ValidationException(Map.of("file", List.of(message)));
    }
}
