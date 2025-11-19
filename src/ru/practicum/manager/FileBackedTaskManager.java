package ru.practicum.manager;

import ru.practicum.exception.ManagerLoadException;
import ru.practicum.exception.ManagerSaveException;
import ru.practicum.model.*;

import java.io.*;
import java.nio.file.Files;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class FileBackedTaskManager extends InMemoryTaskManager {
    private static final String CSV_HEADER = "id,type,name,status,description,startTime,duration,endTime,epic\n";
    private final File file;
    static DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("HH:mm dd.MM.yyyy");

    public FileBackedTaskManager(File file) {
        this.file = file;
    }

    protected void save() {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write(CSV_HEADER);

            for (Task task : getAllTasks()) {
                writer.write(toString(task) + "\n");
            }
            for (Epic epic : getAllEpics()) {
                writer.write(toString(epic) + "\n");
            }
            for (Subtask subtask : getAllSubtasks()) {
                writer.write(toString(subtask) + "\n");
            }

        } catch (IOException e) {
            throw new ManagerSaveException("Ошибка при сохранении: " + file.getName(), e);
        }
    }

    private String toString(Task task) {
        String start = formatTime(task.getStartTime());
        String end = formatTime(task.getEndTime());
        String duration = task.getDuration() != null ? String.valueOf(task.getDuration().toMinutes()) : "";

        StringBuilder sb = new StringBuilder();
        sb.append(task.getId()).append(",");

        sb.append(task.getType());
        sb.append(",").append(task.getTitle());
        sb.append(",").append(task.getStatus());
        sb.append(",").append(task.getDescription());
        sb.append(",").append(start);
        sb.append(",").append(duration);
        sb.append(",").append(end).append(",");

        if (task.getType() == TaskType.SUBTASK) {
            sb.append(((Subtask) task).getEpicId());
        }

        return sb.toString();
    }

    private String formatTime(LocalDateTime time) {
        return time == null ? "" : time.format(dateFormatter);
    }

    private static LocalDateTime parseTime(String value) {
        return value == null || value.isBlank() ? null : LocalDateTime.parse(value, dateFormatter);
    }

    private static Duration parseDuration(String value) {
        return value == null || value.isBlank() ? null : Duration.ofMinutes(Long.parseLong(value));
    }

    private static Task fromString(String value) {
        String[] fields = value.split(",", -1);

        int id = Integer.parseInt(fields[0]);
        TaskType type = TaskType.valueOf(fields[1]);
        String title = fields[2];
        Status status = Status.valueOf(fields[3]);
        String description = fields[4];
        LocalDateTime start = parseTime(fields[5]);
        Duration duration = parseDuration(fields[6]);

        switch (type) {
            case TASK:
                Task task = new Task(title, description, duration, start);
                task.setId(id);
                task.setStatus(status);
                return task;
            case EPIC:
                Epic epic = new Epic(title, description);
                epic.setId(id);
                epic.setStatus(status);
                return epic;
            case SUBTASK:
                int epicId = Integer.parseInt(fields[8]);

                Subtask sub = new Subtask(title, description, epicId, duration, start);
                sub.setId(id);
                sub.setStatus(status);
                return sub;
            default:
                throw new IllegalArgumentException("Несуществующий тип задачи: " + type);
        }
    }

    public static FileBackedTaskManager loadFromFile(File file) {
        FileBackedTaskManager manager = new FileBackedTaskManager(file);

        try {
            String content = Files.readString(file.toPath());
            String[] lines = content.split("\n");

            for (int i = 1; i < lines.length; i++) {
                String line = lines[i].trim();
                if (line.isEmpty()) continue;
                Task task = fromString(line);

                if (task instanceof Epic) {
                    manager.epics.put(task.getId(), (Epic) task);
                } else if (task instanceof Subtask) {
                    manager.subtasks.put(task.getId(), (Subtask) task);
                    int epicId = ((Subtask) task).getEpicId();
                    Epic epic = manager.epics.get(epicId);
                    if (epic != null) {
                        epic.addSubtask(task.getId());
                    }
                } else {
                    manager.tasks.put(task.getId(), task);
                }

                if (task.getId() > manager.counter) {
                    manager.counter = task.getId();
                }
            }
        } catch (IOException e) {
            throw new ManagerLoadException("Ошибка при загрузке файла: " + file.getName(), e);
        }
        manager.epics.values().forEach(manager::updateEpicState);
        return manager;
    }

    @Override
    public int createTask(Task task) {
        int id = super.createTask(task);
        save();
        return id;
    }

    @Override
    public void updateTask(Task task) {
        super.updateTask(task);
        save();
    }

    @Override
    public void deleteTask(int id) {
        super.deleteTask(id);
        save();
    }

    @Override
    public void deleteAllTasks() {
        super.deleteAllTasks();
        save();
    }

    @Override
    public int createEpic(Epic epic) {
        int id = super.createEpic(epic);
        save();
        return id;
    }

    @Override
    public void updateEpic(Epic epic) {
        super.updateEpic(epic);
        save();
    }

    @Override
    public void deleteEpic(int id) {
        super.deleteEpic(id);
        save();
    }

    @Override
    public void deleteAllEpics() {
        super.deleteAllEpics();
        save();
    }

    @Override
    public int createSubtask(Subtask subtask) {
        int id = super.createSubtask(subtask);
        save();
        return id;
    }

    @Override
    public void updateSubtask(Subtask subtask) {
        super.updateSubtask(subtask);
        save();
    }

    @Override
    public void deleteSubtask(int id) {
        super.deleteSubtask(id);
        save();
    }

    @Override
    public void deleteAllSubtasks() {
        super.deleteAllSubtasks();
        save();
    }
}
