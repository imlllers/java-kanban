package ru.practicum.manager;

import ru.practicum.model.Epic;
import ru.practicum.model.Subtask;
import ru.practicum.model.Task;

import java.util.List;
import java.util.TreeSet;

public interface TaskManager {
    TreeSet<Task> getPrioritizedTasks();

    List<Task> getHistory();

    int createTask(Task task);

    void updateTask(Task task);

    Task getTask(int id);

    List<Task> getAllTasks();

    void deleteTask(int id);

    void deleteAllTasks();

    int createEpic(Epic epic);

    void updateEpic(Epic epic);

    Epic getEpic(int id);

    List<Epic> getAllEpics();

    List<Subtask> getAllEpicSubtasks(int epicId);

    void deleteEpic(int id);

    void deleteAllEpics();

    int createSubtask(Subtask subtask);

    void updateSubtask(Subtask subtask);

    Subtask getSubtask(int id);

    List<Subtask> getAllSubtasks();

    void deleteSubtask(int id);

    void deleteAllSubtasks();

    boolean isTimeCross(Task t1, Task t2);

    boolean isTaskTimeValid(Task newTask);
}
