package com.lawfirm.web;

import com.lawfirm.model.*;
import com.lawfirm.service.DashboardService.Summary;
import com.lawfirm.ui.AppContext;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Pure JDK JSON utility without external dependencies.
 * Handles parsing simple request bodies and serializing responses.
 */
public class JsonUtil {

    private static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter ISO_DATETIME = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    // ==========================================
    // Serializer
    // ==========================================

    @SuppressWarnings("unchecked")
    public static String stringify(Object obj) {
        if (obj == null) return "null";
        if (obj instanceof String) return quote((String) obj);
        if (obj instanceof Number || obj instanceof Boolean) return obj.toString();
        if (obj instanceof LocalDate) return quote(((LocalDate) obj).format(ISO_DATE));
        if (obj instanceof LocalDateTime) return quote(((LocalDateTime) obj).format(ISO_DATETIME));
        if (obj instanceof Enum<?>) return quote(((Enum<?>) obj).name());

        if (obj instanceof Map<?, ?>) {
            Map<?, ?> map = (Map<?, ?>) obj;
            StringBuilder sb = new StringBuilder("{");
            boolean first = true;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (!first) sb.append(",");
                first = false;
                sb.append(quote(String.valueOf(entry.getKey()))).append(":").append(stringify(entry.getValue()));
            }
            sb.append("}");
            return sb.toString();
        }

        if (obj instanceof Collection<?>) {
            Collection<?> col = (Collection<?>) obj;
            StringBuilder sb = new StringBuilder("[");
            boolean first = true;
            for (Object item : col) {
                if (!first) sb.append(",");
                first = false;
                sb.append(stringify(item));
            }
            sb.append("]");
            return sb.toString();
        }

        if (obj instanceof Object[]) {
            return stringify(Arrays.asList((Object[]) obj));
        }

        return quote(obj.toString());
    }

    private static String quote(String string) {
        if (string == null || string.isEmpty()) return "\"\"";
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < string.length(); i++) {
            char c = string.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < ' ') {
                        String t = "000" + Integer.toHexString(c);
                        sb.append("\\u").append(t.substring(t.length() - 4));
                    } else {
                        sb.append(c);
                    }
            }
        }
        sb.append("\"");
        return sb.toString();
    }

    // ==========================================
    // Parser
    // ==========================================

    public static Object parse(String json) {
        if (json == null) return null;
        json = json.trim();
        if (json.isEmpty()) return null;
        return new Parser(json).parseValue();
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> parseObject(String json) {
        Object val = parse(json);
        if (val instanceof Map<?, ?>) {
            return (Map<String, Object>) val;
        }
        return Collections.emptyMap();
    }

    private static class Parser {
        private final String src;
        private int idx = 0;

        Parser(String src) {
            if (src != null && src.startsWith("\uFEFF")) {
                src = src.substring(1);
            }
            this.src = src != null ? src.trim() : "";
        }

        private void skipWhitespace() {
            while (idx < src.length() && (Character.isWhitespace(src.charAt(idx)) || src.charAt(idx) == '\uFEFF')) idx++;
        }

        private char peek() {
            skipWhitespace();
            return idx < src.length() ? src.charAt(idx) : '\0';
        }

        private char next() {
            skipWhitespace();
            return idx < src.length() ? src.charAt(idx++) : '\0';
        }

        Object parseValue() {
            char c = peek();
            if (c == '{') return parseObject();
            if (c == '[') return parseArray();
            if (c == '"') return parseString();
            if (c == 't' || c == 'f') return parseBoolean();
            if (c == 'n') return parseNull();
            if (Character.isDigit(c) || c == '-') return parseNumber();
            throw new IllegalArgumentException("Unexpected character at " + idx + ": " + c);
        }

        Map<String, Object> parseObject() {
            Map<String, Object> map = new LinkedHashMap<>();
            next(); // '{'
            while (true) {
                skipWhitespace();
                if (peek() == '}') { next(); break; }
                String key = parseString();
                skipWhitespace();
                if (next() != ':') throw new IllegalArgumentException("Expected ':' after key at " + idx);
                Object val = parseValue();
                map.put(key, val);
                skipWhitespace();
                char c = peek();
                if (c == ',') { next(); }
                else if (c == '}') { next(); break; }
                else throw new IllegalArgumentException("Expected ',' or '}' at " + idx);
            }
            return map;
        }

        List<Object> parseArray() {
            List<Object> list = new ArrayList<>();
            next(); // '['
            while (true) {
                skipWhitespace();
                if (peek() == ']') { next(); break; }
                list.add(parseValue());
                skipWhitespace();
                char c = peek();
                if (c == ',') { next(); }
                else if (c == ']') { next(); break; }
                else throw new IllegalArgumentException("Expected ',' or ']' at " + idx);
            }
            return list;
        }

        String parseString() {
            next(); // opening '"'
            StringBuilder sb = new StringBuilder();
            while (idx < src.length()) {
                char c = src.charAt(idx++);
                if (c == '"') return sb.toString();
                if (c == '\\') {
                    if (idx >= src.length()) break;
                    char esc = src.charAt(idx++);
                    switch (esc) {
                        case '"': sb.append('"'); break;
                        case '\\': sb.append('\\'); break;
                        case '/': sb.append('/'); break;
                        case 'b': sb.append('\b'); break;
                        case 'f': sb.append('\f'); break;
                        case 'n': sb.append('\n'); break;
                        case 'r': sb.append('\r'); break;
                        case 't': sb.append('\t'); break;
                        case 'u':
                            if (idx + 4 <= src.length()) {
                                String hex = src.substring(idx, idx + 4);
                                idx += 4;
                                sb.append((char) Integer.parseInt(hex, 16));
                            }
                            break;
                        default: sb.append(esc);
                    }
                } else {
                    sb.append(c);
                }
            }
            return sb.toString();
        }

        Boolean parseBoolean() {
            if (src.startsWith("true", idx)) { idx += 4; return Boolean.TRUE; }
            if (src.startsWith("false", idx)) { idx += 5; return Boolean.FALSE; }
            throw new IllegalArgumentException("Invalid boolean at " + idx);
        }

        Object parseNull() {
            if (src.startsWith("null", idx)) { idx += 4; return null; }
            throw new IllegalArgumentException("Invalid null at " + idx);
        }

        Number parseNumber() {
            int start = idx;
            if (peek() == '-') idx++;
            while (idx < src.length() && (Character.isDigit(src.charAt(idx)) || src.charAt(idx) == '.' || src.charAt(idx) == 'e' || src.charAt(idx) == 'E' || src.charAt(idx) == '+')) {
                idx++;
            }
            String numStr = src.substring(start, idx);
            if (numStr.contains(".") || numStr.contains("e") || numStr.contains("E")) {
                return Double.parseDouble(numStr);
            }
            try {
                return Long.parseLong(numStr);
            } catch (NumberFormatException e) {
                return Double.parseDouble(numStr);
            }
        }
    }

    // ==========================================
    // Entity Model to Map Mappers
    // ==========================================

    public static Map<String, Object> toMap(User u) {
        if (u == null) return null;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("fullName", u.getFullName());
        m.put("email", u.getEmail());
        m.put("role", u.getRole().name());
        m.put("active", u.isActive());
        m.put("firmId", u.getFirmId());
        m.put("approved", u.isApproved());
        m.put("isAssignable", u.isAssignable());
        m.put("canArchive", u.canArchive());
        m.put("canDeleteRecords", u.canDeleteRecords());
        m.put("canManageUsers", u.canManageUsers());
        return m;
    }

    public static Map<String, Object> toMap(Client c) {
        if (c == null) return null;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("fullName", c.getFullName());
        m.put("type", c.getType().name());
        m.put("phone", c.getPhone());
        m.put("email", c.getEmail());
        m.put("address", c.getAddress());
        m.put("notes", c.getNotes());
        m.put("isArchived", c.isArchived());
        m.put("createdAt", c.getCreatedAt().format(ISO_DATETIME));
        m.put("updatedAt", c.getUpdatedAt().format(ISO_DATETIME));
        return m;
    }

    public static Map<String, Object> toMap(LegalCase k, AppContext ctx) {
        if (k == null) return null;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", k.getId());
        m.put("clientId", k.getClientId());
        m.put("clientName", ctx.clientName(k.getClientId()));
        m.put("title", k.getTitle());
        m.put("referenceNumber", k.getReferenceNumber());
        m.put("caseType", k.getCaseType());
        m.put("court", k.getCourt());
        m.put("description", k.getDescription());
        m.put("status", k.getStatus().name());
        m.put("assignedLawyerId", k.getAssignedLawyerId());
        m.put("assignedLawyerName", ctx.userName(k.getAssignedLawyerId()));
        m.put("filingDate", k.getFilingDate() != null ? k.getFilingDate().format(ISO_DATE) : null);
        m.put("nextHearingDate", k.getNextHearingDate() != null ? k.getNextHearingDate().format(ISO_DATE) : null);
        m.put("isArchived", k.isArchived());
        m.put("createdAt", k.getCreatedAt().format(ISO_DATETIME));
        m.put("updatedAt", k.getUpdatedAt().format(ISO_DATETIME));
        return m;
    }

    public static Map<String, Object> toMap(Appointment a, AppContext ctx) {
        if (a == null) return null;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("clientId", a.getClientId());
        m.put("clientName", ctx.clientName(a.getClientId()));
        m.put("caseId", a.getCaseId());
        m.put("caseTitle", ctx.caseTitle(a.getCaseId()));
        m.put("lawyerId", a.getLawyerId());
        m.put("lawyerName", ctx.userName(a.getLawyerId()));
        m.put("title", a.getTitle());
        m.put("type", a.getType().name());
        m.put("start", a.getStart().format(ISO_DATETIME));
        m.put("end", a.getEnd().format(ISO_DATETIME));
        m.put("location", a.getLocation());
        m.put("notes", a.getNotes());
        m.put("status", a.getStatus().name());
        m.put("isActive", a.isActive());
        return m;
    }

    public static Map<String, Object> toMap(LawFirm f, AppContext ctx) {
        if (f == null) return null;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", f.getId());
        m.put("name", f.getName());
        m.put("address", f.getAddress());
        m.put("phone", f.getPhone());
        m.put("email", f.getEmail());
        m.put("specialization", f.getSpecialization());
        m.put("adminUserId", f.getAdminUserId());
        m.put("adminName", ctx.userName(f.getAdminUserId()));
        m.put("active", f.isActive());
        m.put("pendingLawyerCount", f.getPendingLawyerIds().size());
        m.put("approvedLawyerCount", f.getApprovedLawyerIds().size());
        m.put("createdAt", f.getCreatedAt().format(ISO_DATETIME));
        return m;
    }

    public static Map<String, Object> toMap(Notification n) {
        if (n == null) return null;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", n.getId());
        m.put("targetUserId", n.getTargetUserId());
        m.put("fromUserId", n.getFromUserId());
        m.put("type", n.getType().name());
        m.put("message", n.getMessage());
        m.put("referenceId", n.getReferenceId());
        m.put("read", n.isRead());
        m.put("createdAt", n.getCreatedAt().format(ISO_DATETIME));
        return m;
    }

    public static Map<String, Object> toMap(Summary s, AppContext ctx) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("activeClients", s.activeClients);
        Map<String, Long> statusMap = new LinkedHashMap<>();
        for (CaseStatus st : CaseStatus.values()) {
            statusMap.put(st.name(), s.casesByStatus.getOrDefault(st, 0L));
        }
        m.put("casesByStatus", statusMap);

        List<Map<String, Object>> up = new ArrayList<>();
        if (s.upcoming != null) {
            for (Appointment a : s.upcoming) up.add(toMap(a, ctx));
        }
        m.put("upcoming", up);

        List<Map<String, Object>> rc = new ArrayList<>();
        if (s.recentClients != null) {
            for (Client c : s.recentClients) rc.add(toMap(c));
        }
        m.put("recentClients", rc);

        List<Map<String, Object>> rk = new ArrayList<>();
        if (s.recentCases != null) {
            for (LegalCase k : s.recentCases) rk.add(toMap(k, ctx));
        }
        m.put("recentCases", rk);

        // Firm-specific stats
        m.put("totalFirms", s.totalFirms);
        m.put("totalLawyers", s.totalLawyers);
        m.put("pendingApprovals", s.pendingApprovals);
        m.put("totalUsers", s.totalUsers);
        m.put("casesPerAdmin", s.casesPerAdmin);
        m.put("lawyersPerFirm", s.lawyersPerFirm);
        m.put("newLawyerRegistrations", s.newLawyerRegistrations);
        m.put("casesPerLawyer", s.casesPerLawyer);
        return m;
    }
}
