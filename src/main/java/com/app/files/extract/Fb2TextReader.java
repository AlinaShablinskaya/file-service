package com.app.files.extract;

import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@Component
public class Fb2TextReader implements DocumentTextReader {

    private static final String FEATURE_EXTERNAL_GENERAL = "http://xml.org/sax/features/external-general-entities";
    private static final String FEATURE_EXTERNAL_PARAMETER = "http://xml.org/sax/features/external-parameter-entities";

    @Override
    public boolean supports(String mimeType, String extension) {
        return "application/fictionbook+xml".equals(mimeType)
                || "application/x-fictionbook+xml".equals(mimeType)
                || "application/fb2+xml".equals(mimeType)
                || "fb2".equals(extension);
    }

    @Override
    public TextContent read(InputStream input) throws IOException {
        Document document;
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(FEATURE_EXTERNAL_GENERAL, false);
            factory.setFeature(FEATURE_EXTERNAL_PARAMETER, false);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            document = factory.newDocumentBuilder().parse(input);
        } catch (Exception e) {
            throw new IOException("Failed to parse FB2 xml: " + e.getMessage(), e);
        }

        StringBuilder text = new StringBuilder();
        List<ExtractionWarning> warnings = new ArrayList<>();
        int skippedParagraphs = 0;
        for (Element body : childrenNamed(document.getDocumentElement(), "body")) {
            String name = body.getAttribute("name");
            if (name == null || name.isBlank()) {
                appendChildren(body, text);
            } else {
                skippedParagraphs += countParagraphs(body);
            }
        }
        if (skippedParagraphs > 0) {
            warnings.add(new ExtractionWarning("FB2_NOTES_SKIPPED",
                    "Skipped paragraphs in auxiliary bodies (notes): " + skippedParagraphs));
        }
        return new TextContent(text.toString(), warnings);
    }

    private static void appendChildren(Element element, StringBuilder out) {
        for (Element child : children(element)) {
            String name = localName(child);
            switch (name) {
                case "p", "v", "subtitle", "text-author" -> out.append(collectText(child)).append("\n\n");
                case "empty-line" -> out.append("\n\n");
                case "image", "binary" -> { }
                default -> appendChildren(child, out);
            }
        }
    }

    private static String collectText(Element element) {
        StringBuilder buffer = new StringBuilder();
        collectTextInto(element, buffer);
        return buffer.toString().replaceAll("\\s+", " ").strip();
    }

    private static void collectTextInto(Node node, StringBuilder buffer) {
        if (node.getNodeType() == Node.TEXT_NODE && node.getNodeValue() != null) {
            buffer.append(node.getNodeValue());
        }
        for (Node child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
            collectTextInto(child, buffer);
        }
    }

    private static int countParagraphs(Element element) {
        int count = "p".equals(localName(element)) ? 1 : 0;
        for (Element child : children(element)) {
            count += countParagraphs(child);
        }
        return count;
    }

    private static String localName(Element element) {
        return element.getLocalName() != null ? element.getLocalName() : element.getNodeName();
    }

    private static List<Element> children(Element element) {
        List<Element> out = new ArrayList<>();
        for (Node child = element.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child.getNodeType() == Node.ELEMENT_NODE) {
                out.add((Element) child);
            }
        }
        return out;
    }

    private static List<Element> childrenNamed(Element element, String name) {
        List<Element> out = new ArrayList<>();
        for (Element child : children(element)) {
            if (localName(child).equals(name)) {
                out.add(child);
            }
        }
        return out;
    }
}
