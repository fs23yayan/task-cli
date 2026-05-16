package taskcli;

import java.util.List;

/**
 * Task Tracker CLI — Java 17, no external dependencies.
 *
 * Usage:
 *   task-cli add "description"
 *   task-cli update <id> "new description"
 *   task-cli delete <id>
 *   task-cli mark-in-progress <id>
 *   task-cli mark-done <id>
 *   task-cli list [done|todo|in-progress]
 */
public class Main {

    private static final TaskStore store = new TaskStore();

    public static void main(String[] args) {
        if (args.length == 0) {
            printUsage();
            System.exit(1);
        }

        String command = args[0].toLowerCase();

        try {
            switch (command) {
                case "add"              -> cmdAdd(args);
                case "update"           -> cmdUpdate(args);
                case "delete"           -> cmdDelete(args);
                case "mark-in-progress" -> cmdMarkStatus(args, Task.Status.IN_PROGRESS);
                case "mark-done"        -> cmdMarkStatus(args, Task.Status.DONE);
                case "list"             -> cmdList(args);
                default -> {
                    System.err.println("Unknown command: " + command);
                    printUsage();
                    System.exit(1);
                }
            }
        } catch (IllegalArgumentException e) {
            System.err.println("Error: " + e.getMessage());
            System.exit(1);
        } catch (Exception e) {
            System.err.println("Unexpected error: " + e.getMessage());
            System.exit(1);
        }
    }

    // ---------------------------------------------------------------- commands

    private static void cmdAdd(String[] args) {
        requireArgs(args, 2, "add \"<description>\"");
        String description = args[1].trim();
        if (description.isEmpty()) throw new IllegalArgumentException("Description cannot be empty.");
        Task task = store.add(description);
        System.out.println("Task added successfully (ID: " + task.getId() + ")");
    }

    private static void cmdUpdate(String[] args) {
        requireArgs(args, 3, "update <id> \"<new description>\"");
        int id = parseId(args[1]);
        String description = args[2].trim();
        if (description.isEmpty()) throw new IllegalArgumentException("Description cannot be empty.");
        Task task = store.update(id, description);
        System.out.println("Task updated successfully (ID: " + task.getId() + ")");
    }

    private static void cmdDelete(String[] args) {
        requireArgs(args, 2, "delete <id>");
        int id = parseId(args[1]);
        store.delete(id);
        System.out.println("Task deleted successfully (ID: " + id + ")");
    }

    private static void cmdMarkStatus(String[] args, Task.Status status) {
        String usage = (status == Task.Status.IN_PROGRESS ? "mark-in-progress" : "mark-done") + " <id>";
        requireArgs(args, 2, usage);
        int id = parseId(args[1]);
        Task task = store.setStatus(id, status);
        System.out.println("Task " + id + " marked as [" + task.getStatus().getValue() + "]");
    }

    private static void cmdList(String[] args) {
        List<Task> tasks;

        if (args.length == 1) {
            tasks = store.listAll();
        } else {
            String filter = args[1].toLowerCase();
            tasks = switch (filter) {
                case "done"        -> store.listByStatus(Task.Status.DONE);
                case "todo"        -> store.listByStatus(Task.Status.TODO);
                case "in-progress" -> store.listByStatus(Task.Status.IN_PROGRESS);
                default -> throw new IllegalArgumentException(
                        "Unknown filter: \"" + args[1] + "\". Use: done | todo | in-progress");
            };
        }

        if (tasks.isEmpty()) {
            System.out.println("No tasks found.");
        } else {
            tasks.forEach(t -> System.out.println(t));
        }
    }

    // ---------------------------------------------------------------- helpers

    private static int parseId(String s) {
        try {
            int id = Integer.parseInt(s.trim());
            if (id < 1) throw new IllegalArgumentException("ID must be a positive integer.");
            return id;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid ID: \"" + s + "\". Must be a positive integer.");
        }
    }

    private static void requireArgs(String[] args, int min, String usage) {
        if (args.length < min) {
            throw new IllegalArgumentException("Usage: task-cli " + usage);
        }
    }

    private static void printUsage() {
        System.out.println("""
                Task Tracker CLI — Usage:
                  task-cli add "<description>"
                  task-cli update <id> "<new description>"
                  task-cli delete <id>
                  task-cli mark-in-progress <id>
                  task-cli mark-done <id>
                  task-cli list
                  task-cli list done
                  task-cli list todo
                  task-cli list in-progress
                """);
    }
}
