package com.autoheal.engine;

import org.jsoup.nodes.Attribute;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.openqa.selenium.By;

/**
 * Generates the most stable replacement locator (id -> name -> data-attr/aria -> CSS -> relative XPath)
 * and verifies that it resolves uniquely to the chosen element in the DOM.
 */
public class LocatorGenerator {

    public record GeneratedLocator(String strategy, String value, By seleniumBy) {
    }

    public GeneratedLocator generate(Element target, Document doc) {
        String tag = target.tagName().toLowerCase();

        // 1. Prefer unique ID
        String id = target.id();
        if (!id.isBlank() && isUniqueCss("#" + escapeCss(id), target, doc)) {
            return new GeneratedLocator("id", id, By.id(id));
        }

        // 2. Prefer unique name
        String name = target.attr("name");
        if (!name.isBlank() && isUniqueCss(tag + "[name='" + escapeAttr(name) + "']", target, doc)) {
            return new GeneratedLocator("name", name, By.name(name));
        }

        // 3. Prefer data-* attributes or aria-label
        for (Attribute attr : target.attributes()) {
            if (attr.getKey().startsWith("data-") && !attr.getValue().isBlank()) {
                String css = tag + "[" + attr.getKey() + "='" + escapeAttr(attr.getValue()) + "']";
                if (isUniqueCss(css, target, doc)) {
                    return new GeneratedLocator("css", css, By.cssSelector(css));
                }
            }
        }
        String aria = target.attr("aria-label");
        if (!aria.isBlank()) {
            String css = tag + "[aria-label='" + escapeAttr(aria) + "']";
            if (isUniqueCss(css, target, doc)) {
                return new GeneratedLocator("css", css, By.cssSelector(css));
            }
        }

        // 4. CSS with placeholder / type / class
        String placeholder = target.attr("placeholder");
        if (!placeholder.isBlank()) {
            String css = tag + "[placeholder='" + escapeAttr(placeholder) + "']";
            if (isUniqueCss(css, target, doc)) {
                return new GeneratedLocator("css", css, By.cssSelector(css));
            }
        }
        String cls = target.className().trim();
        if (!cls.isBlank()) {
            String css = tag + "." + String.join(".", cls.split("\\s+"));
            if (isUniqueCss(css, target, doc)) {
                return new GeneratedLocator("css", css, By.cssSelector(css));
            }
        }

        // 5. Last resort: relative XPath (text or indexed path)
        String text = target.ownText().trim();
        if (!text.isBlank()) {
            String xpath = "//" + tag + "[normalize-space(.)='" + text.replace("'", "\\'") + "']";
            return new GeneratedLocator("xpath", xpath, By.xpath(xpath));
        }

        String indexedXpath = buildRelativeXpath(target);
        return new GeneratedLocator("xpath", indexedXpath, By.xpath(indexedXpath));
    }

    private boolean isUniqueCss(String css, Element target, Document doc) {
        if (doc == null) return true;
        try {
            Elements found = doc.select(css);
            return found.size() == 1 && found.first() == target;
        } catch (Exception e) {
            return false;
        }
    }

    private String buildRelativeXpath(Element el) {
        Element parent = el.parent();
        if (parent != null && !parent.id().isBlank()) {
            int idx = indexAmongSameTagSiblings(el);
            return "//" + parent.tagName().toLowerCase() + "[@id='" + escapeAttr(parent.id()) + "']/"
                    + el.tagName().toLowerCase() + "[" + idx + "]";
        }
        return "//" + el.tagName().toLowerCase() + "[" + indexAmongSameTagSiblings(el) + "]";
    }

    private int indexAmongSameTagSiblings(Element el) {
        Element parent = el.parent();
        if (parent == null) return 1;
        int index = 0;
        for (Element child : parent.children()) {
            if (child.tagName().equalsIgnoreCase(el.tagName())) {
                index++;
                if (child == el) return index;
            }
        }
        return 1;
    }

    private String escapeCss(String id) {
        return id.replaceAll("([^a-zA-Z0-9_-])", "\\\\$1");
    }

    private String escapeAttr(String val) {
        return val.replace("'", "\\'");
    }
}
