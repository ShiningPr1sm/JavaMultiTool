package util;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MarkdownUtil {
    private static final Pattern HEADER = Pattern.compile("^(#{1,6})\\s+(.*)$");
    private static final Pattern UNORDERED = Pattern.compile("^[-*]\\s+(.*)$");
    private static final Pattern ORDERED = Pattern.compile("^\\d+\\.\\s+(.*)$");
    private static final Pattern QUOTE = Pattern.compile("^&gt;\\s?(.*)$");
    private static final Pattern LINK = Pattern.compile("\\[([^\\]]+)\\]\\(([^)\\s]+)\\)");
    private static final Pattern CODE = Pattern.compile("`([^`]+)`");

    public static String toPlainText(String markdown) {
        if (markdown == null) return I18n.t("update.noNotes");
        String result = markdown
                .replaceAll("(?m)^#{1,6}\\s*", "")
                .replaceAll("\\*\\*(.*?)\\*\\*", "$1")
                .replaceAll("\\*(.*?)\\*", "$1")
                .replaceAll("`([^`]*)`", "$1")
                .replaceAll("(?m)^[-*]\\s+", "• ")
                .trim();
        return result.isEmpty() ? I18n.t("update.noNotes") : result;
    }

    public static String toHtml(String markdown) {
        if (markdown == null || markdown.isBlank()) return "<p>" + I18n.t("update.noNotes") + "</p>";
        String escaped = escapeHtml(markdown);
        StringBuilder html = new StringBuilder();
        boolean inList = false;
        String listTag = "";
        boolean inCodeBlock = false;

        for (String rawLine : escaped.split("\\R", -1)) {
            String line = rawLine.stripTrailing();
            if (line.startsWith("```")) {
                if (inList) {
                    html.append("</").append(listTag).append('>');
                    inList = false;
                }
                if (inCodeBlock) {
                    html.append("</code></pre>");
                    inCodeBlock = false;
                } else {
                    html.append("<pre><code>");
                    inCodeBlock = true;
                }
                continue;
            }
            if (inCodeBlock) {
                html.append(line).append('\n');
                continue;
            }

            Matcher header = HEADER.matcher(line);
            if (header.matches()) {
                if (inList) {
                    html.append("</").append(listTag).append('>');
                    inList = false;
                }
                int level = header.group(1).length();
                html.append("<h").append(level).append('>').append(inline(header.group(2)))
                        .append("</h").append(level).append('>');
                continue;
            }

            Matcher unordered = UNORDERED.matcher(line);
            if (unordered.matches()) {
                if (!inList || !"ul".equals(listTag)) {
                    if (inList) html.append("</").append(listTag).append('>');
                    html.append("<ul>");
                    inList = true;
                    listTag = "ul";
                }
                html.append("<li>").append(inline(unordered.group(1))).append("</li>");
                continue;
            }

            Matcher ordered = ORDERED.matcher(line);
            if (ordered.matches()) {
                if (!inList || !"ol".equals(listTag)) {
                    if (inList) html.append("</").append(listTag).append('>');
                    html.append("<ol>");
                    inList = true;
                    listTag = "ol";
                }
                html.append("<li>").append(inline(ordered.group(1))).append("</li>");
                continue;
            }

            Matcher quote = QUOTE.matcher(line);
            if (quote.matches()) {
                if (inList) {
                    html.append("</").append(listTag).append('>');
                    inList = false;
                }
                html.append("<blockquote>").append(inline(quote.group(1))).append("</blockquote>");
                continue;
            }

            if (line.isBlank()) {
                if (inList) {
                    html.append("</").append(listTag).append('>');
                    inList = false;
                }
                continue;
            }

            if (inList) {
                html.append("</").append(listTag).append('>');
                inList = false;
            }
            html.append("<p>").append(inline(line)).append("</p>");
        }

        if (inList) html.append("</").append(listTag).append('>');
        if (inCodeBlock) html.append("</code></pre>");
        return html.toString();
    }

    private static String inline(String text) {
        List<String> codes = new ArrayList<>();
        Matcher matcher = CODE.matcher(text);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            int index = codes.size();
            codes.add("<code>" + matcher.group(1) + "</code>");
            matcher.appendReplacement(sb, Matcher.quoteReplacement("\u0000" + index + "\u0000"));
        }
        matcher.appendTail(sb);

        String result = LINK.matcher(sb.toString()).replaceAll("<a href=\"$2\">$1</a>");
        result = result.replaceAll("\\*\\*(.+?)\\*\\*", "<strong>$1</strong>");
        result = result.replaceAll("(?<![*])[*](?![*])(.+?)(?<![*])[*](?![*])", "<em>$1</em>");
        result = result.replaceAll("(?<![_])_(?![_])(.+?)(?<![_])_(?![_])", "<em>$1</em>");
        for (int i = 0; i < codes.size(); i++) {
            result = result.replace("\u0000" + i + "\u0000", codes.get(i));
        }
        return result;
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
