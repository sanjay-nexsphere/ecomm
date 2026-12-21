package com.smashpoint.notification.service.impl;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Renders {@code {{variable}}} placeholders in notification templates. HTML bodies are
 * escaped to prevent markup injection from order, review or complaint content; subjects
 * collapse line breaks to keep mail headers safe.
 */
@Component
public class TemplateRenderer {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{\\s*([A-Za-z0-9_.-]+)\\s*}}");
    private static final Pattern NEWLINES = Pattern.compile("\\r\\n|\\r|\\n");

    public RenderResult render(String template, Map<String, ?> variables, boolean html, boolean keepMissing) {
        Set<String> missing = new LinkedHashSet<>();
        if (template == null || template.isEmpty()) {
            return new RenderResult("", missing);
        }
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String name = matcher.group(1);
            boolean present = variables != null && variables.containsKey(name);
            if (!present) {
                missing.add(name);
                if (keepMissing) {
                    matcher.appendReplacement(out, Matcher.quoteReplacement(matcher.group(0)));
                    continue;
                }
            }
            Object raw = present ? variables.get(name) : null;
            String value = raw == null ? "" : String.valueOf(raw);
            String replacement;
            if (html) {
                replacement = NEWLINES.matcher(escapeHtml(value)).replaceAll("<br>");
            } else {
                replacement = NEWLINES.matcher(value).replaceAll(" ").trim();
            }
            matcher.appendReplacement(out, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(out);
        return new RenderResult(out.toString(), missing);
    }

    public Set<String> placeholders(String template) {
        Set<String> names = new LinkedHashSet<>();
        if (template == null) {
            return names;
        }
        Matcher matcher = PLACEHOLDER.matcher(template);
        while (matcher.find()) {
            names.add(matcher.group(1));
        }
        return names;
    }

    public static String escapeHtml(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        StringBuilder escaped = new StringBuilder(value.length() + 16);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '&' -> escaped.append("&amp;");
                case '<' -> escaped.append("&lt;");
                case '>' -> escaped.append("&gt;");
                case '"' -> escaped.append("&quot;");
                case '\'' -> escaped.append("&#39;");
                default -> escaped.append(c);
            }
        }
        return escaped.toString();
    }

    public record RenderResult(String text, Set<String> missingVariables) {
    }
}
