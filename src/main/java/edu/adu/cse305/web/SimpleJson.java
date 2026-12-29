package edu.adu.cse305.web;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Lightweight JSON serializer and flat-object parser with zero external runtime dependencies.
 */
public final class SimpleJson {
    private SimpleJson() {
    }

    public static String escape(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    public static String quote(String s) {
        return "\"" + escape(s) + "\"";
    }

    /**
     * Parses a flat JSON object {"k":"v", "n":123} into a String->String map.
     */
    public static Map<String, String> parseObject(String json) {
        Map<String, String> map = new LinkedHashMap<>();
        if (json == null) return map;
        String trimmed = json.trim();
        if (trimmed.startsWith("{")) trimmed = trimmed.substring(1);
        if (trimmed.endsWith("}")) trimmed = trimmed.substring(0, trimmed.length() - 1);

        int i = 0;
        int n = trimmed.length();
        while (i < n) {
            while (i < n && (Character.isWhitespace(trimmed.charAt(i)) || trimmed.charAt(i) == ',')) i++;
            if (i >= n) break;
            if (trimmed.charAt(i) != '"') break;
            int[] next = new int[1];
            String key = readString(trimmed, i, next);
            i = next[0];
            while (i < n && Character.isWhitespace(trimmed.charAt(i))) i++;
            if (i >= n || trimmed.charAt(i) != ':') break;
            i++;
            while (i < n && Character.isWhitespace(trimmed.charAt(i))) i++;
            if (i >= n) break;

            String val;
            char ch = trimmed.charAt(i);
            if (ch == '"') {
                val = readString(trimmed, i, next);
                i = next[0];
            } else {
                int start = i;
                while (i < n && trimmed.charAt(i) != ',' && trimmed.charAt(i) != '}') i++;
                val = trimmed.substring(start, i).trim();
                if ("null".equals(val)) val = null;
            }
            map.put(key, val);
        }
        return map;
    }

    private static String readString(String s, int startQuote, int[] nextPos) {
        StringBuilder sb = new StringBuilder();
        int i = startQuote + 1;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char esc = s.charAt(i + 1);
                switch (esc) {
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    default -> sb.append(esc);
                }
                i += 2;
            } else if (c == '"') {
                nextPos[0] = i + 1;
                return sb.toString();
            } else {
                sb.append(c);
                i++;
            }
        }
        nextPos[0] = s.length();
        return sb.toString();
    }
}
