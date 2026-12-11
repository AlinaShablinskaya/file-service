package com.app.files.extract;

import org.jsoup.Jsoup;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Component
public class EpubTextReader implements DocumentTextReader {

    private static final String FEATURE_EXTERNAL_GENERAL = "http://xml.org/sax/features/external-general-entities";
    private static final String FEATURE_EXTERNAL_PARAMETER = "http://xml.org/sax/features/external-parameter-entities";

    private static final Set<String> TEXT_ENTRY_EXTENSIONS = Set.of("xhtml", "html", "htm", "opf", "xml");

    @Override
    public boolean supports(String mimeType, String extension) {
        return "application/epub+zip".equals(mimeType) || "epub".equals(extension);
    }

    @Override
    public TextContent read(InputStream input) throws IOException {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        try (ZipInputStream zip = new ZipInputStream(input)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    continue;
                }
                String extension = extensionOf(entry.getName());
                if (TEXT_ENTRY_EXTENSIONS.contains(extension)) {
                    entries.put(entry.getName(), zip.readAllBytes());
                }
            }
        }

        List<ExtractionWarning> warnings = new ArrayList<>();
        List<String> order = spineOrder(entries, warnings);

        StringBuilder text = new StringBuilder();
        int missing = 0;
        for (String path : order) {
            byte[] bytes = entries.get(path);
            if (bytes == null) {
                missing++;
                continue;
            }
            String chunk = HtmlTextWalker.text(Jsoup.parse(new String(bytes, StandardCharsets.UTF_8)).body());
            if (!chunk.isBlank()) {
                text.append(chunk).append("\n\n");
            }
        }
        if (missing > 0) {
            warnings.add(new ExtractionWarning("EPUB_MISSING_DOCUMENTS",
                    "Spine documents missing in archive: " + missing));
        }

        int outOfSpine = 0;
        for (String name : entries.keySet()) {
            String extension = extensionOf(name);
            if (("xhtml".equals(extension) || "html".equals(extension) || "htm".equals(extension))
                    && !order.contains(name)) {
                outOfSpine++;
            }
        }
        if (outOfSpine > 0) {
            warnings.add(new ExtractionWarning("EPUB_OUT_OF_SPINE",
                    "HTML documents outside spine skipped: " + outOfSpine));
        }
        return new TextContent(text.toString(), warnings);
    }

    private static List<String> spineOrder(Map<String, byte[]> entries, List<ExtractionWarning> warnings)
            throws IOException {
        String opfPath = opfPath(entries.get("META-INF/container.xml"));
        if (opfPath != null && entries.containsKey(opfPath)) {
            List<String> order = parseSpine(entries.get(opfPath), opfPath);
            if (!order.isEmpty()) {
                return order;
            }
        }
        warnings.add(new ExtractionWarning("EPUB_NO_SPINE",
                "No OPF spine found, documents ordered by name"));
        return entries.keySet().stream()
                .filter(name -> {
                    String extension = extensionOf(name);
                    return "xhtml".equals(extension) || "html".equals(extension) || "htm".equals(extension);
                })
                .sorted()
                .toList();
    }

    private static String opfPath(byte[] containerXml) {
        if (containerXml == null) {
            return null;
        }
        try {
            return attributeOf(parseXml(containerXml), "rootfile", "full-path");
        } catch (Exception e) {
            return null;
        }
    }

    private static List<String> parseSpine(byte[] opfBytes, String opfPath) throws IOException {
        try {
            Document document = parseXml(opfBytes);
            String opfDir = directoryOf(opfPath);
            Map<String, String> manifest = new HashMap<>();
            for (org.w3c.dom.Element item : elementsNamed(document, "item")) {
                String id = item.getAttribute("id");
                String href = item.getAttribute("href");
                if (!id.isEmpty() && !href.isEmpty()) {
                    manifest.put(id, resolve(opfDir, href));
                }
            }
            List<String> order = new ArrayList<>();
            for (org.w3c.dom.Element itemRef : elementsNamed(document, "itemref")) {
                String path = manifest.get(itemRef.getAttribute("idref"));
                if (path != null) {
                    order.add(path);
                }
            }
            return order;
        } catch (Exception e) {
            throw new IOException("Failed to parse EPUB OPF: " + e.getMessage(), e);
        }
    }

    private static Document parseXml(byte[] bytes) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature(FEATURE_EXTERNAL_GENERAL, false);
        factory.setFeature(FEATURE_EXTERNAL_PARAMETER, false);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        return factory.newDocumentBuilder().parse(new ByteArrayInputStream(bytes));
    }

    private static String attributeOf(Document document, String tagName, String attribute) {
        for (org.w3c.dom.Element element : elementsNamed(document, tagName)) {
            String value = element.getAttribute(attribute);
            if (!value.isEmpty()) {
                return value;
            }
        }
        return null;
    }

    private static List<org.w3c.dom.Element> elementsNamed(Document document, String localName) {
        List<org.w3c.dom.Element> out = new ArrayList<>();
        NodeList nodes = document.getElementsByTagNameNS("*", localName);
        for (int i = 0; i < nodes.getLength(); i++) {
            out.add((org.w3c.dom.Element) nodes.item(i));
        }
        return out;
    }

    private static String resolve(String directory, String href) {
        String clean = href;
        int query = clean.indexOf('?');
        if (query >= 0) {
            clean = clean.substring(0, query);
        }
        if (clean.startsWith("/")) {
            return clean.substring(1);
        }
        return directory.isEmpty() ? clean : directory + "/" + clean;
    }

    private static String directoryOf(String path) {
        int slash = path.lastIndexOf('/');
        return slash < 0 ? "" : path.substring(0, slash);
    }

    private static String extensionOf(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
