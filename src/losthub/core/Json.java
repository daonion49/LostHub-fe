package losthub.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 외부 라이브러리 없이 쓰는 최소 JSON 파서/작성기.
 *
 * <p>파싱 결과 타입: {@code Map<String,Object>}, {@code List<Object>}, {@code String},
 * {@code Double}, {@code Boolean}, {@code null}.
 */
public final class Json {

    private Json() {
    }

    // ------------------------------------------------------------------
    // 파싱
    // ------------------------------------------------------------------

    public static Object parse(String text) {
        if (text == null) {
            return null;
        }
        Parser p = new Parser(text);
        p.skipWs();
        Object v = p.readValue();
        p.skipWs();
        return v;
    }

    private static final class Parser {
        private final String s;
        private int i;

        Parser(String s) {
            this.s = s;
        }

        void skipWs() {
            while (i < s.length() && Character.isWhitespace(s.charAt(i))) {
                i++;
            }
        }

        Object readValue() {
            skipWs();
            if (i >= s.length()) {
                throw err("값이 끝났습니다");
            }
            char c = s.charAt(i);
            switch (c) {
                case '{':
                    return readObject();
                case '[':
                    return readArray();
                case '"':
                    return readString();
                case 't':
                    expect("true");
                    return Boolean.TRUE;
                case 'f':
                    expect("false");
                    return Boolean.FALSE;
                case 'n':
                    expect("null");
                    return null;
                default:
                    return readNumber();
            }
        }

        Map<String, Object> readObject() {
            Map<String, Object> m = new LinkedHashMap<>();
            i++; // '{'
            skipWs();
            if (i < s.length() && s.charAt(i) == '}') {
                i++;
                return m;
            }
            while (true) {
                skipWs();
                String key = readString();
                skipWs();
                if (i >= s.length() || s.charAt(i) != ':') {
                    throw err("':' 가 없습니다");
                }
                i++;
                m.put(key, readValue());
                skipWs();
                if (i >= s.length()) {
                    throw err("객체가 닫히지 않았습니다");
                }
                char c = s.charAt(i++);
                if (c == '}') {
                    return m;
                }
                if (c != ',') {
                    throw err("',' 또는 '}' 가 필요합니다");
                }
            }
        }

        List<Object> readArray() {
            List<Object> list = new ArrayList<>();
            i++; // '['
            skipWs();
            if (i < s.length() && s.charAt(i) == ']') {
                i++;
                return list;
            }
            while (true) {
                list.add(readValue());
                skipWs();
                if (i >= s.length()) {
                    throw err("배열이 닫히지 않았습니다");
                }
                char c = s.charAt(i++);
                if (c == ']') {
                    return list;
                }
                if (c != ',') {
                    throw err("',' 또는 ']' 가 필요합니다");
                }
            }
        }

        String readString() {
            if (i >= s.length() || s.charAt(i) != '"') {
                throw err("문자열이 아닙니다");
            }
            i++;
            StringBuilder sb = new StringBuilder();
            while (i < s.length()) {
                char c = s.charAt(i++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c != '\\') {
                    sb.append(c);
                    continue;
                }
                if (i >= s.length()) {
                    throw err("이스케이프가 끝났습니다");
                }
                char e = s.charAt(i++);
                switch (e) {
                    case '"':
                        sb.append('"');
                        break;
                    case '\\':
                        sb.append('\\');
                        break;
                    case '/':
                        sb.append('/');
                        break;
                    case 'b':
                        sb.append('\b');
                        break;
                    case 'f':
                        sb.append('\f');
                        break;
                    case 'n':
                        sb.append('\n');
                        break;
                    case 'r':
                        sb.append('\r');
                        break;
                    case 't':
                        sb.append('\t');
                        break;
                    case 'u':
                        if (i + 4 > s.length()) {
                            throw err("\\u 뒤가 짧습니다");
                        }
                        sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                        i += 4;
                        break;
                    default:
                        throw err("알 수 없는 이스케이프: \\" + e);
                }
            }
            throw err("문자열이 닫히지 않았습니다");
        }

        Object readNumber() {
            int start = i;
            if (i < s.length() && (s.charAt(i) == '-' || s.charAt(i) == '+')) {
                i++;
            }
            while (i < s.length()) {
                char c = s.charAt(i);
                if ((c >= '0' && c <= '9') || c == '.' || c == 'e' || c == 'E' || c == '-' || c == '+') {
                    i++;
                } else {
                    break;
                }
            }
            if (start == i) {
                throw err("숫자가 아닙니다: " + s.charAt(i));
            }
            return Double.valueOf(s.substring(start, i));
        }

        void expect(String word) {
            if (!s.startsWith(word, i)) {
                throw err("'" + word + "' 가 필요합니다");
            }
            i += word.length();
        }

        IllegalArgumentException err(String msg) {
            return new IllegalArgumentException("JSON 오류(" + i + "): " + msg);
        }
    }

    // ------------------------------------------------------------------
    // 작성
    // ------------------------------------------------------------------

    public static String write(Object value) {
        StringBuilder sb = new StringBuilder();
        writeTo(sb, value);
        return sb.toString();
    }

    private static void writeTo(StringBuilder sb, Object v) {
        if (v == null) {
            sb.append("null");
        } else if (v instanceof String) {
            writeString(sb, (String) v);
        } else if (v instanceof Number || v instanceof Boolean) {
            sb.append(v);
        } else if (v instanceof Map<?, ?>) {
            sb.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> e : ((Map<?, ?>) v).entrySet()) {
                if (!first) {
                    sb.append(',');
                }
                first = false;
                writeString(sb, String.valueOf(e.getKey()));
                sb.append(':');
                writeTo(sb, e.getValue());
            }
            sb.append('}');
        } else if (v instanceof Iterable<?>) {
            sb.append('[');
            boolean first = true;
            for (Object o : (Iterable<?>) v) {
                if (!first) {
                    sb.append(',');
                }
                first = false;
                writeTo(sb, o);
            }
            sb.append(']');
        } else {
            writeString(sb, String.valueOf(v));
        }
    }

    private static void writeString(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                case '\b':
                    sb.append("\\b");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        sb.append('"');
    }

    // ------------------------------------------------------------------
    // 읽기 도우미 (값이 없거나 타입이 달라도 예외를 던지지 않는다)
    // ------------------------------------------------------------------

    @SuppressWarnings("unchecked")
    public static Map<String, Object> asObject(Object o) {
        return o instanceof Map ? (Map<String, Object>) o : new LinkedHashMap<>();
    }

    @SuppressWarnings("unchecked")
    public static List<Object> asArray(Object o) {
        return o instanceof List ? (List<Object>) o : new ArrayList<>();
    }

    /** 문자열 값. 없으면 null. */
    public static String str(Map<String, Object> m, String key) {
        Object v = m.get(key);
        if (v == null) {
            return null;
        }
        if (v instanceof String) {
            String s = ((String) v).trim();
            return s.isEmpty() ? null : s;
        }
        if (v instanceof Double) {
            double d = (Double) v;
            return d == Math.floor(d) ? String.valueOf((long) d) : String.valueOf(d);
        }
        return String.valueOf(v);
    }

    public static long num(Map<String, Object> m, String key, long fallback) {
        Object v = m.get(key);
        if (v instanceof Number) {
            return ((Number) v).longValue();
        }
        if (v instanceof String) {
            try {
                return Long.parseLong(((String) v).trim());
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    public static boolean bool(Map<String, Object> m, String key, boolean fallback) {
        Object v = m.get(key);
        if (v instanceof Boolean) {
            return (Boolean) v;
        }
        if (v instanceof String) {
            return Boolean.parseBoolean((String) v);
        }
        return fallback;
    }

    /** 날짜 값(yyyy-MM-dd). 없거나 형식이 다르면 null. */
    public static java.time.LocalDate date(Map<String, Object> m, String key) {
        String raw = str(m, key);
        if (raw == null) {
            return null;
        }
        try {
            return java.time.LocalDate.parse(raw.length() > 10 ? raw.substring(0, 10) : raw);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** 날짜·시각 값. 날짜만 와도 받아 준다. 없거나 형식이 다르면 null. */
    public static java.time.LocalDateTime dateTime(Map<String, Object> m, String key) {
        String raw = str(m, key);
        if (raw == null) {
            return null;
        }
        try {
            if (raw.endsWith("Z") || raw.matches(".*[+-][0-9]{2}:[0-9]{2}$")) {
                // 서버가 UTC(예: 2026-11-30T10:00:00Z)로 주면 내 컴퓨터 시각으로 바꿔 보여 준다.
                return java.time.OffsetDateTime.parse(raw).atZoneSameInstant(java.time.ZoneId.systemDefault()).toLocalDateTime();
            }
            return java.time.LocalDateTime.parse(
                    raw.replace(' ', 'T').substring(0, Math.min(19, raw.length())));
        } catch (RuntimeException e) {
            java.time.LocalDate d = date(m, key);
            return d == null ? null : d.atStartOfDay();
        }
    }

    /** 문자열 배열. 없으면 빈 리스트. */
    public static List<String> strings(Map<String, Object> m, String key) {
        List<String> out = new ArrayList<>();
        for (Object o : asArray(m.get(key))) {
            if (o != null) {
                out.add(String.valueOf(o));
            }
        }
        return out;
    }
}
