package com.app.files.extract;

import org.mozilla.universalchardet.UniversalDetector;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Component
public class PlainTextReader implements DocumentTextReader {

    private static final Charset DEFAULT_FALLBACK = Charset.forName("windows-1251");

    @Override
    public boolean supports(String mimeType, String extension) {
        return "text/plain".equals(mimeType)
                || "text/markdown".equals(mimeType)
                || "txt".equals(extension)
                || "md".equals(extension);
    }

    @Override
    public TextContent read(InputStream input) throws IOException {
        byte[] raw = input.readAllBytes();

        if (startsWith(raw, 0xEF, 0xBB, 0xBF)) {
            return DocumentTextReader.TextContent.of(
                    new String(raw, 3, raw.length - 3, StandardCharsets.UTF_8));
        }
        if (startsWith(raw, 0xFF, 0xFE)) {
            return decoded(new String(raw, 2, raw.length - 2, StandardCharsets.UTF_16LE),
                    "CHARSET_UTF16", "Decoded from UTF-16LE (BOM detected)");
        }
        if (startsWith(raw, 0xFE, 0xFF)) {
            return decoded(new String(raw, 2, raw.length - 2, StandardCharsets.UTF_16BE),
                    "CHARSET_UTF16", "Decoded from UTF-16BE (BOM detected)");
        }
        if (isUtf8(raw)) {
            return DocumentTextReader.TextContent.of(new String(raw, StandardCharsets.UTF_8));
        }

        String detected = detectCharset(raw);
        if (detected != null) {
            try {
                Charset charset = Charset.forName(detected);
                return decoded(new String(raw, charset),
                        "CHARSET_FALLBACK", "Decoded as " + charset.name() + " (detected, not UTF-8)");
            } catch (Exception ignored) {
                // unsupported charset name: fall through to the default below
            }
        }
        return decoded(new String(raw, DEFAULT_FALLBACK),
                "CHARSET_UNKNOWN", "Charset detection failed, assumed windows-1251");
    }

    private static DocumentTextReader.TextContent decoded(String text, String code, String message) {
        return new DocumentTextReader.TextContent(text, List.of(new ExtractionWarning(code, message)));
    }

    private static String detectCharset(byte[] bytes) {
        UniversalDetector detector = new UniversalDetector(null);
        detector.handleData(bytes);
        detector.dataEnd();
        return detector.getDetectedCharset();
    }

    private static boolean startsWith(byte[] data, int... pattern) {
        if (data.length < pattern.length) {
            return false;
        }
        for (int i = 0; i < pattern.length; i++) {
            if ((data[i] & 0xFF) != pattern[i]) {
                return false;
            }
        }
        return true;
    }

    private static boolean isUtf8(byte[] bytes) {
        try {
            CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT);
            decoder.decode(ByteBuffer.wrap(bytes));
            return true;
        } catch (CharacterCodingException e) {
            return false;
        }
    }
}
