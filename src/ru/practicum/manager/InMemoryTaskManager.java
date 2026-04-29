package ru.practicum.manager;

import ru.practicum.exception.NotFoundException;
import ru.practicum.exception.TimeConflictException;
import ru.practicum.model.Epic;
import ru.practicum.model.Status;
import ru.practicum.model.Subtask;
import ru.practicum.model.Task;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.TreeSet;

public class InMemoryTaskManager implements TaskManager {
    protected final HashMap<Integer, Task> tasks = new HashMap<>();
    protected final HashMap<Integer, Epic> epics = new HashMap<>();
    protected final HashMap<Integer, Subtask> subtasks = new HashMap<>();
    private final HistoryManager historyManager = Managers.getDefaultHistory();

    protected final TreeSet<Task> prioritizedTasks =
            new TreeSet<>((t1, t2) -> {
                if (t1.getStartTime() == null) return 1;
                if (t2.getStartTime() == null) return -1;

                int cmp = t1.getStartTime().compareTo(t2.getStartTime());
                return cmp != 0 ? cmp : Integer.compare(t1.getId(), t2.getId());
            });

    protected int counter;

    private int createId() {
        return ++counter;
    }

    @Override
    public TreeSet<Task> getPrioritizedTasks() {
        return prioritizedTasks;
    }

    @Override
    public List<Task> getHistory() {
        return historyManager.getHistory();
    }

    @Override
    public int createTask(Task task) {
        if (!isTaskTimeValid(task)) {
            throw new TimeConflictException("Время задачи пересекается с существующей");
        }
        int id = createId();
        task.setId(id);
        tasks.put(id, task);
        if (task.getStartTime() != null) {
            prioritizedTasks.add(task);
        }
        return id;
    }

    @Override
    public void updateTask(Task task) {
        if (!tasks.containsKey(task.getId()))
            throw new NotFoundException("Задача " + task.getId() + " не найдена");
        if (!isTaskTimeValid(task))
            throw new TimeConflictException("Время задачи пересекается с существующей");
        Task old = tasks.get(task.getId());
        prioritizedTasks.remove(old);
        tasks.put(task.getId(), task);
        if (task.getStartTime() != null) prioritizedTasks.add(task);
    }

    @Override
    public Task getTask(int id) {
        Task task = tasks.get(id);
        if (task == null) throw new NotFoundException("Задача " + id + " не найдена");
        historyManager.add(task);
        return task;
    }

    @Override
    public List<Task> getAllTasks() {
        return tasks.values().stream().toList();
    }

    @Override
    public void deleteTask(int id) {
        Task task = tasks.remove(id);
        if (task == null) throw new NotFoundException("Задача " + id + " не найдена");
        prioritizedTasks.remove(task);
        historyManager.remove(id);
    }

    @Override
    public void deleteAllTasks() {
        tasks.values().stream()
                .peek(prioritizedTasks::remove)
                .map(Task::getId)
                .forEach(historyManager::remove);
        tasks.clear();
    }

    @Override
    public int createEpic(Epic epic) {
        int id = createId();
        epic.setId(id);
        epics.put(id, epic);
        return id;
    }

    @Override
    public void updateEpic(Epic epic) {
        if (!epics.containsKey(epic.getId()))
            throw new NotFoundException("Эпик " + epic.getId() + " не найден");
        Epic storedEpic = epics.get(epic.getId());
        storedEpic.setTitle(epic.getTitle());
        storedEpic.setDescription(epic.getDescription());
        updateEpicState(storedEpic);
    }

    protected void updateEpicState(Epic epic) {
        List<Subtask> epicSubtasks = epic.getSubtaskIds().stream()
                .map(subtasks::get)
                .filter(Objects::nonNull)
                .toList();

        if (epicSubtasks.isEmpty()) {
            epic.setStatus(Status.NEW);
            epic.calculateTime(List.of());
            return;
        }

        boolean allNew = epicSubtasks.stream()
                .allMatch(sub -> sub.getStatus() == Status.NEW);

        boolean allDone = epicSubtasks.stream()
                .allMatch(sub -> sub.getStatus() == Status.DONE);

        if (allDone) epic.setStatus(Status.DONE);
        else if (allNew) epic.setStatus(Status.NEW);
        else epic.setStatus(Status.IN_PROGRESS);

        epic.calculateTime(epicSubtasks);
    }

    @Override
    public Epic getEpic(int id) {
        Epic epic = epics.get(id);
        if (epic == null) throw new NotFoundException("Эпик " + id + " не найден");
        historyManager.add(epic);
        return epic;
    }

    @Override
    public List<Epic> getAllEpics() {
        return epics.values().stream().toList();
    }

    @Override
    public List<Subtask> getAllEpicSubtasks(int epicId) {
        return epics.containsKey(epicId)
                ? epics.get(epicId).getSubtaskIds().stream()
                .map(subtasks::get)
                .filter(Objects::nonNull)
                .toList()
                : List.of();
    }

    @Override
    public void deleteEpic(int id) {
        Epic epic = epics.remove(id);
        if (epic == null) throw new NotFoundException("Эпик " + id + " не найден");

        historyManager.remove(id);
        epic.getSubtaskIds().stream()
                .map(subtasks::remove)
                .filter(Objects::nonNull)
                .forEach(subtask -> {
                    prioritizedTasks.remove(subtask);
                    historyManager.remove(subtask.getId());
                });
        epic.getSubtaskIds().clear();
    }

    @Override
    public void deleteAllEpics() {
        epics.values().stream()
                .peek(epic -> historyManager.remove(epic.getId()))
                .forEach(epic -> epic.getSubtaskIds().stream()
                        .map(subtasks::remove)
                        .filter(Objects::nonNull)
                        .forEach(subtask -> {
                            prioritizedTasks.remove(subtask);
                            historyManager.remove(subtask.getId());
                        }));
        epics.clear();
    }

    @Override
    public int createSubtask(Subtask subtask) {
        if (!epics.containsKey(subtask.getEpicId())) {
            throw new NotFoundException("Эпик " + subtask.getEpicId() + " не найден");
        }
        if (!isTaskTimeValid(subtask)) {
            throw new TimeConflictException("Время подзадачи пересекается с существующей");
        }
        int id = createId();
        subtask.setId(id);
        subtasks.put(id, subtask);
        if (subtask.getStartTime() != null) {
            prioritizedTasks.add(subtask);
        }
        Epic epic = epics.get(subtask.getEpicId());
        epic.addSubtask(id);
        updateEpicState(epic);

        return id;
    }

    @Override
    public void updateSubtask(Subtask subtask) {
        if (!subtasks.containsKey(subtask.getId()))
            throw new NotFoundException("Подзадача " + subtask.getId() + " не найдена");
        if (!isTaskTimeValid(subtask))
            throw new TimeConflictException("Время подзадачи пересекается с существующей");

        Subtask old = subtasks.get(subtask.getId());
        prioritizedTasks.remove(old);

        subtasks.put(subtask.getId(), subtask);
        if (subtask.getStartTime() != null) prioritizedTasks.add(subtask);

        Epic epic = epics.get(subtask.getEpicId());
        if (epic != null) updateEpicState(epic);
    }

    @Override
    public Subtask getSubtask(int id) {
        Subtask subtask = subtasks.get(id);
        if (subtask == null) throw new NotFoundException("Подзадача " + id + " не найдена");
        historyManager.add(subtask);
        return subtask;
    }

    @Override
    public List<Subtask> getAllSubtasks() {
        return subtasks.values().stream().toList();
    }

    @Override
    public void deleteSubtask(int id) {
        Subtask subtask = subtasks.remove(id);
        if (subtask == null) throw new NotFoundException("Подзадача " + id + " не найдена");

        prioritizedTasks.remove(subtask);
        historyManager.remove(id);

        Epic epic = epics.get(subtask.getEpicId());
        if (epic != null) {
            epic.removeSubtask(id);
            updateEpicState(epic);
        }
    }

    @Override
    public void deleteAllSubtasks() {
        subtasks.values().stream()
                .peek(prioritizedTasks::remove)
                .map(Subtask::getId)
                .forEach(historyManager::remove);
        subtasks.clear();

        epics.values().stream()
                .forEach(epic -> {
                    epic.clearSubtasks();
                    updateEpicState(epic);
                });
    }

    @Override
    public boolean isTimeCross(Task t1, Task t2) {
        if (t1.getStartTime() == null || t2.getStartTime() == null) return false;

        LocalDateTime start1 = t1.getStartTime();
        LocalDateTime end1 = t1.getEndTime();
        LocalDateTime start2 = t2.getStartTime();
        LocalDateTime end2 = t2.getEndTime();

        return start1.isBefore(end2) && start2.isBefore(end1);
    }

    @Override
    public boolean isTaskTimeValid(Task newTask) {
        return prioritizedTasks.stream()
                .filter(existing -> existing.getId() != newTask.getId())
                .noneMatch(existing -> isTimeCross(newTask, existing));
    }
}
