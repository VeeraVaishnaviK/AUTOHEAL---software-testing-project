package com.autoheal.engine;

import com.autoheal.model.ElementProfile;
import com.autoheal.model.IntendedAction;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Enumerates candidate elements from the current DOM matching compatible tag/role families.
 */
public class DOMAnalyzer {

    private static final Set<String> INTERACTIVE_TAGS = Set.of(
            "input", "textarea", "select", "button", "a", "label", "div", "span", "p", "h1", "h2", "h3", "h4"
    );

    public record DomCandidate(Element jsoupElement, ElementProfile profile) {
    }

    public List<DomCandidate> extractCandidates(String html, ElementProfile failedProfile) {
        Document doc = Jsoup.parse(html == null ? "" : html);
        IntendedAction action = failedProfile.intendedAction() == null
                ? IntendedAction.CLICK
                : failedProfile.intendedAction();

        String selector = switch (action) {
            case TYPE -> "input, textarea, [contenteditable='true'], [role='textbox']";
            case SELECT -> "select, [role='listbox'], [role='combobox']";
            case CLICK -> "button, a, input[type='submit'], input[type='button'], input[type='reset'], [role='button'], [role='link']";
            case GET_TEXT, IS_DISPLAYED -> "h1, h2, h3, h4, p, span, div, label, a, button, [role='alert'], [role='status']";
        };

        Elements elements = doc.select(selector);
        List<DomCandidate> candidates = new ArrayList<>();
        for (Element el : elements) {
            String tag = el.tagName().toLowerCase();
            if (!INTERACTIVE_TAGS.contains(tag) && !el.hasAttr("role")) {
                continue;
            }
            if (action == IntendedAction.TYPE && "input".equals(tag)) {
                String type = el.attr("type").toLowerCase();
                if (Set.of("hidden", "submit", "button", "reset", "checkbox", "radio", "file", "image").contains(type)) {
                    continue;
                }
            }
            // Skip container divs/spans with no text/id/class when looking for text
            if ((action == IntendedAction.GET_TEXT || action == IntendedAction.IS_DISPLAYED)
                    && ("div".equals(tag) || "span".equals(tag))
                    && el.id().isBlank() && el.ownText().isBlank() && el.attr("role").isBlank()) {
                continue;
            }
            ElementProfile profile = ElementProfiler.fromJsoupElement(
                    el, doc, failedProfile.logicalName(), "", "", action
            );
            candidates.add(new DomCandidate(el, profile));
        }
        return candidates;
    }
}
