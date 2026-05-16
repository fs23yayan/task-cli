package taskcli;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Task {

    public enum Status {
        TODO("todo"),
        IN_PROGRESS("in-progress"),
        DONE("done");

        private final String value;

        Status(String value) {
            this.value = value;
        }

        public String getValue() {
            return value;
        }

        public static Status fromString(String s) {
            for (Status st : values()) {
                if (st.value.equalsIgnoreCase(s)) return st;
            }
            throw new IllegalArgumentException("Unknown status: " + s);
        }
    }

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private int id;
    private String description;
    private Status status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Task() {}

    public Task(int id, String description) {
        this.id = id;
        this.description = description;
        this.status = Status.TODO;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    // Getters & Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public void touchUpdatedAt() {
        this.updatedAt = LocalDateTime.now();
    }

    /** Serialize to a JSON object string (no external libs). */
    public String toJson() {
        return String.format(
                "{\"id\":%d,\"description\":%s,\"status\":%s,\"createdAt\":%s,\"updatedAt\":%s}",
                id,
                jsonString(description),
                jsonString(status.getValue()),
                jsonString(createdAt.format(FORMATTER)),
                jsonString(updatedAt.format(FORMATTER))
        );
    }

    private static String jsonString(String s) {
        if (s == null) return "null";
        return "\"" + s.replace("\\", "\\\\")
                       .replace("\"", "\\\"")
                       .replace("\n", "\\n")
                       .replace("\r", "\\r")
                       .replace("\t", "\\t") + "\"";
    }

    /** Parse a single JSON object string back into a Task. */
    public static Task fromJson(String json) {
        Task task = new Task();
        task.id          = Integer.parseInt(extractString(json, "id"));
        task.description = extractString(json, "description");
        task.status      = Status.fromString(extractString(json, "status"));
        task.createdAt   = LocalDateTime.parse(extractString(json, "createdAt"), FORMATTER);
        task.updatedAt   = LocalDateTime.parse(extractString(json, "updatedAt"), FORMATTER);
        return task;
    }

    /**
     * Minimal JSON field extractor — handles both quoted strings and bare numbers.
     * No dependency on any JSON library.
     */
    private static String extractString(String json, String key) {
        String search = "\"" + key + "\"";
        int keyIdx = json.indexOf(search);
        if (keyIdx < 0) throw new IllegalArgumentException("Key not found: " + key);

        int colon = json.indexOf(':', keyIdx + search.length());
        if (colon < 0) throw new IllegalArgumentException("Colon not found after key: " + key);

        int valueStart = colon + 1;
        // Skip whitespace
        while (valueStart < json.length() && json.charAt(valueStart) == ' ') valueStart++;

        if (json.charAt(valueStart) == '"') {
            // Quoted string — scan for closing quote, respecting escape sequences
            StringBuilder sb = new StringBuilder();
            int i = valueStart + 1;
            while (i < json.length()) {
                char c = json.charAt(i);
                if (c == '\\') {
                    i++;
                    char esc = json.charAt(i);
                    switch (esc) {
                        case '"'  -> sb.append('"');
                        case '\\' -> sb.append('\\');
                        case 'n'  -> sb.append('\n');
                        case 'r'  -> sb.append('\r');
                        case 't'  -> sb.append('\t');
                        default   -> { sb.append('\\'); sb.append(esc); }
                    }
                } else if (c == '"') {
                    break;
                } else {
                    sb.append(c);
                }
                i++;
            }
            return sb.toString();
        } else {
            // Bare value (number, boolean, null) — read until delimiter
            int end = valueStart;
            while (end < json.length() && ",}]".indexOf(json.charAt(end)) < 0) end++;
            return json.substring(valueStart, end).trim();
        }
    }

    @Override
    public String toString() {
        return String.format("[%d] %-12s %s  (created: %s, updated: %s)",
                id,
                "[" + status.getValue() + "]",
                description,
                createdAt.format(FORMATTER),
                updatedAt.format(FORMATTER));
    }
}
