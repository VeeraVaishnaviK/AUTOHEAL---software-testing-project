package com.autoheal.engine;

import com.autoheal.config.AutoHealProperties;
import com.autoheal.model.ElementProfile;
import com.autoheal.model.IntendedAction;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Builds and caches ElementProfile snapshots by logical element name.
 */
public class ElementProfiler {

    private static final Logger log = LoggerFactory.getLogger(ElementProfiler.class);
    private static final ObjectMapper MAPPER = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
    private static final Map<Path, Map<String, ElementProfile>> FILE_CACHES = new ConcurrentHashMap<>();

    private final Path cacheFile;
    private final Map<String, ElementProfile> profileCache;

    public ElementProfiler() {
        this(AutoHealProperties.resolveDirectory("", "data").resolve("dom-snapshots").resolve("element-profiles.json"));
    }

    public ElementProfiler(Path cacheFile) {
        this.cacheFile = cacheFile.toAbsolutePath().normalize();
        this.profileCache = FILE_CACHES.computeIfAbsent(this.cacheFile, this::loadCacheFromFile);
    }

    public ElementProfile captureAndCache(WebDriver driver, WebElement element, String logicalName, By locator, IntendedAction action) {
        String[] parsed = parseBy(locator);
        ElementProfile profile = extractFromWebElement(driver, element, logicalName, parsed[0], parsed[1], action);
        if (logicalName != null && !logicalName.isBlank()) {
            profileCache.put(logicalName, profile);
            persistCache();
        }
        return profile;
    }

    public ElementProfile getOrFallback(String logicalName, By locator, IntendedAction action) {
        if (logicalName != null && profileCache.containsKey(logicalName)) {
            return profileCache.get(logicalName).withIntendedAction(action);
        }
        return fromLocatorFallback(logicalName, locator, action);
    }

    public void cacheProfile(ElementProfile profile) {
        if (profile != null && profile.logicalName() != null) {
            profileCache.put(profile.logicalName(), profile);
            persistCache();
        }
    }

    @SuppressWarnings("unchecked")
    public ElementProfile extractFromWebElement(WebDriver driver, WebElement element, String logicalName,
                                                String strategy, String value, IntendedAction action) {
        String script = """
                const el = arguments[0];
                const id = el.id || '';
                let nearbyLabel = '';
                if (id) {
                    const lbl = document.querySelector('label[for="' + CSS.escape(id) + '"]');
                    if (lbl) nearbyLabel = (lbl.innerText || lbl.textContent || '').trim();
                }
                if (!nearbyLabel) {
                    const parentLabel = el.closest('label');
                    if (parentLabel) nearbyLabel = (parentLabel.innerText || parentLabel.textContent || '').trim();
                }
                if (!nearbyLabel && el.parentElement) {
                    const prev = el.previousElementSibling;
                    if (prev && prev.tagName.toLowerCase() === 'label') {
                        nearbyLabel = (prev.innerText || prev.textContent || '').trim();
                    }
                }
                const parent = el.parentElement;
                const parentContext = parent
                    ? parent.tagName.toLowerCase() + (parent.id ? '#' + parent.id : '') + (parent.className ? '.' + String(parent.className).trim().replace(/\\s+/g, '.') : '')
                    : '';
                return {
                    tag: el.tagName ? el.tagName.toLowerCase() : '',
                    inputType: el.getAttribute('type') || '',
                    id: id,
                    name: el.getAttribute('name') || '',
                    className: el.getAttribute('class') || '',
                    placeholder: el.getAttribute('placeholder') || '',
                    visibleText: (el.innerText || el.textContent || el.value || '').trim(),
                    ariaLabel: el.getAttribute('aria-label') || '',
                    nearbyLabel: nearbyLabel,
                    parentContext: parentContext
                };
                """;
        Map<String, Object> attrs = (Map<String, Object>) ((JavascriptExecutor) driver).executeScript(script, element);
        String classRaw = str(attrs.get("className"));
        List<String> classList = classRaw.isBlank() ? List.of() : Arrays.asList(classRaw.trim().split("\\s+"));
        return new ElementProfile(
                logicalName,
                strategy,
                value,
                str(attrs.get("tag")),
                str(attrs.get("inputType")),
                str(attrs.get("id")),
                str(attrs.get("name")),
                classList,
                str(attrs.get("placeholder")),
                str(attrs.get("visibleText")),
                str(attrs.get("ariaLabel")),
                str(attrs.get("nearbyLabel")),
                str(attrs.get("parentContext")),
                action
        );
    }

    public static ElementProfile fromJsoupElement(Element el, Document doc, String logicalName,
                                                  String strategy, String value, IntendedAction action) {
        String id = el.id();
        String nearbyLabel = "";
        if (!id.isBlank() && doc != null) {
            Element lbl = doc.selectFirst("label[for='" + id.replace("'", "\\'") + "']");
            if (lbl != null) {
                nearbyLabel = lbl.text().trim();
            }
        }
        if (nearbyLabel.isBlank()) {
            Element parentLabel = el.closest("label");
            if (parentLabel != null) {
                nearbyLabel = parentLabel.text().trim();
            }
        }
        if (nearbyLabel.isBlank()) {
            Element prev = el.previousElementSibling();
            if (prev != null && prev.tagName().equalsIgnoreCase("label")) {
                nearbyLabel = prev.text().trim();
            }
        }
        Element parent = el.parent();
        String parentContext = "";
        if (parent != null) {
            StringBuilder sb = new StringBuilder(parent.tagName().toLowerCase());
            if (!parent.id().isBlank()) sb.append("#").append(parent.id());
            String cls = parent.className().trim();
            if (!cls.isBlank()) sb.append(".").append(cls.replaceAll("\\s+", "."));
            parentContext = sb.toString();
        }
        String classRaw = el.className().trim();
        List<String> classList = classRaw.isBlank() ? List.of() : Arrays.asList(classRaw.split("\\s+"));
        String text = el.text().trim();
        if (text.isBlank() && el.hasAttr("value")) {
            text = el.attr("value").trim();
        }
        return new ElementProfile(
                logicalName,
                strategy,
                value,
                el.tagName().toLowerCase(),
                el.attr("type"),
                id,
                el.attr("name"),
                classList,
                el.attr("placeholder"),
                text,
                el.attr("aria-label"),
                nearbyLabel,
                parentContext,
                action
        );
    }

    public static ElementProfile fromLocatorFallback(String logicalName, By locator, IntendedAction action) {
        String[] parsed = parseBy(locator);
        String strategy = parsed[0];
        String value = parsed[1];
        String id = "id".equals(strategy) ? value : "";
        String name = "name".equals(strategy) ? value : "";
        List<String> classes = ("css".equals(strategy) && value.startsWith("."))
                ? List.of(value.substring(1).split("\\."))
                : List.of();
        String inferredTag = switch (action) {
            case TYPE -> "input";
            case SELECT -> "select";
            case CLICK -> "button";
            default -> "";
        };
        return new ElementProfile(
                logicalName,
                strategy,
                value,
                inferredTag,
                "",
                id,
                name,
                classes,
                "",
                "",
                "",
                "",
                "",
                action
        );
    }

    public static String[] parseBy(By locator) {
        String raw = locator.toString();
        if (raw.startsWith("By.id: ")) return new String[]{"id", raw.substring(7).trim()};
        if (raw.startsWith("By.name: ")) return new String[]{"name", raw.substring(9).trim()};
        if (raw.startsWith("By.cssSelector: ")) return new String[]{"css", raw.substring(16).trim()};
        if (raw.startsWith("By.xpath: ")) return new String[]{"xpath", raw.substring(10).trim()};
        if (raw.startsWith("By.className: ")) return new String[]{"className", raw.substring(14).trim()};
        if (raw.startsWith("By.tagName: ")) return new String[]{"tagName", raw.substring(12).trim()};
        if (raw.startsWith("By.linkText: ")) return new String[]{"linkText", raw.substring(13).trim()};
        return new String[]{"unknown", raw};
    }

    private Map<String, ElementProfile> loadCacheFromFile(Path file) {
        Map<String, ElementProfile> map = new ConcurrentHashMap<>();
        try {
            if (Files.exists(file)) {
                Map<String, ElementProfile> loaded = MAPPER.readValue(file.toFile(), new TypeReference<>() {});
                map.putAll(loaded);
            }
        } catch (Exception e) {
            log.warn("Could not load element profile cache from {}: {}", file, e.getMessage());
        }
        return map;
    }

    private synchronized void persistCache() {
        try {
            Files.createDirectories(cacheFile.getParent());
            Path temp = cacheFile.resolveSibling(cacheFile.getFileName() + ".tmp");
            MAPPER.writeValue(temp.toFile(), profileCache);
            try {
                Files.move(temp, cacheFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (Exception atomicEx) {
                Files.move(temp, cacheFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception e) {
            log.warn("Could not persist element profile cache: {}", e.getMessage());
        }
    }

    private static String str(Object obj) {
        return obj == null ? "" : String.valueOf(obj).trim();
    }
}
