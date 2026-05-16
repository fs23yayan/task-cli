package taskcli;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Persists tasks to a JSON file in the current working directory.
 * Uses only the Java 17 standard library — no external dependencies.
 */
public class TaskStore {

    private static final Path FILE_PATH = Paths.get("tasks.json");

    // ---------------------------------------------------------------- public API

    public List<Task> loadAll() {
        ensureFileExists();
        String content = readFile();
        return parseJsonArray(content.trim());
    }

    public void saveAll(List<Task> tasks) {
        StringBuilder sb = new StringBuilder("[\n");
        for (int i = 0; i < tasks.size(); i++) {
            sb.append("  ").append(tasks.get(i).toJson());
            if (i < tasks.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("]");
        writeFile(sb.toString());
    }

    public Task add(String description) {
        List<Task> tasks = loadAll();
        int newId = tasks.stream().mapToInt(Task::getId).max().orElse(0) + 1;
        Task task = new Task(newId, description);
        tasks.add(task);
        saveAll(tasks);
        return task;
    }

    public Task update(int id, String description) {
        List<Task> tasks = loadAll();
        Task task = findOrThrow(tasks, id);
        task.setDescription(description);
        task.touchUpdatedAt();
        saveAll(tasks);
        return task;
    }

    public void delete(int id) {
        List<Task> tasks = loadAll();
        boolean removed = tasks.removeIf(t -> t.getId() == id);
        if (!removed) throw new IllegalArgumentException("Task not found: " + id);
        saveAll(tasks);
    }

    public Task setStatus(int id, Task.Status status) {
        List<Task> tasks = loadAll();
        Task task = findOrThrow(tasks, id);
        task.setStatus(status);
        task.touchUpdatedAt();
        saveAll(tasks);
        return task;
    }

    public List<Task> listAll() {
        return loadAll();
    }

    public List<Task> listByStatus(Task.Status status) {
        return loadAll().stream()
                .filter(t -> t.getStatus() == status)
                .toList();
    }

    // ---------------------------------------------------------------- internals

    private void ensureFileExists() {
        if (!Files.exists(FILE_PATH)) {
            writeFile("[]");
        }
    }

    private String readFile() {
        try {
            byte[] bytes = Files.readAllBytes(FILE_PATH);
            return new String(bytes, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read " + FILE_PATH + ": " + e.getMessage(), e);
        }
    }

    private void writeFile(String content) {
        try {
            Files.writeString(FILE_PATH, content,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE);
        } catch (IOException e) {
            throw new RuntimeException("Failed to write " + FILE_PATH + ": " + e.getMessage(), e);
        }
    }

    /**
     * Minimal JSON array parser — splits on top-level object boundaries.
     * Works for the flat array-of-objects structure we write ourselves.
     */
    private List<Task> parseJsonArray(String json) {
        List<Task> result = new ArrayList<>();
        if (json.isEmpty() || json.equals("[]")) return result;

        // Strip outer [ ]
        if (json.startsWith("[")) json = json.substring(1);
        if (json.endsWith("]")) json = json.substring(0, json.length() - 1);

        // Split into individual object strings by tracking brace depth
        List<String> objects = splitObjects(json);
        for (String obj : objects) {
            String trimmed = obj.trim();
            if (!trimmed.isEmpty()) {
                result.add(Task.fromJson(trimmed));
            }
        }
        return result;
    }

    private List<String> splitObjects(String json) {
        List<String> objects = new ArrayList<>();
        int depth = 0;
        int start = -1;
        boolean inString = false;

        for (int i = 0; i < json.length(); i++) {
            char c = json.charAt(i);

            if (c == '\\' && inString) {
                i++; // skip escaped char
                continue;
            }
            if (c == '"') {
                inString = !inString;
                continue;
            }
            if (inString) continue;

            if (c == '{') {
                if (depth == 0) start = i;
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0 && start >= 0) {
                    objects.add(json.substring(start, i + 1));
                    start = -1;
                }
            }
        }
        return objects;
    }

    private Task findOrThrow(List<Task> tasks, int id) {
        return tasks.stream()
                .filter(t -> t.getId() == id)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Task not found: " + id));
    }
}
