package com.app.files.extract;

import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;

import java.util.Set;

final class HtmlTextWalker {

    private static final Set<String> BLOCK_TAGS = Set.of(
            "p", "div", "h1", "h2", "h3", "h4", "h5", "h6", "li", "blockquote", "section",
            "article", "tr", "table", "ul", "ol", "dd", "dt", "pre", "figure", "figcaption",
            "aside", "header", "footer", "title");

    private HtmlTextWalker() {
    }

    static String text(Element body) {
        StringBuilder out = new StringBuilder();
        appendNode(body, out);
        return out.toString();
    }

    private static void appendNode(Node node, StringBuilder out) {
        for (Node child : node.childNodes()) {
            if (child instanceof TextNode textNode) {
                out.append(textNode.text());
            } else if (child instanceof Element element) {
                String tag = element.tagName();
                if ("br".equals(tag)) {
                    out.append('\n');
                } else if (!"script".equals(tag) && !"style".equals(tag)) {
                    appendNode(element, out);
                    if (BLOCK_TAGS.contains(tag)) {
                        out.append("\n\n");
                    }
                }
            }
        }
    }
}
