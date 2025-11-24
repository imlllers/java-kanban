package ru.practicum.manager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.practicum.model.Task;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryHistoryManagerTest {
    private static final LocalDateTime BASE_TIME = LocalDateTime.of(2025, 1, 1, 10, 0);

    private InMemoryTaskManager taskManager;
    private HistoryManager historyManager;

    @BeforeEach
    void setUp() {
        taskManager = new InMemoryTaskManager();
        historyManager = new InMemoryHistoryManager();
    }

    @Test
    void historyShouldBeEmptyWhenNoTasksViewed() {
        assertTrue(historyManager.getHistory().isEmpty(),
                "Пустая история должна возвращать пустой список");
    }

    @Test
    void shouldNotDuplicateTasksInHistory() {
        Task task = createTask("task");
        taskManager.createTask(task);

        historyManager.add(task);
        historyManager.add(task);

        List<Task> history = historyManager.getHistory();
        assertEquals(1, history.size());
        assertEquals(task.getId(), history.getFirst().getId());
    }

    @Test
    void shouldRemoveTaskFromBeginning() {
        Task first = storeTask("first", 0);
        Task second = storeTask("second", 60);
        Task third = storeTask("third", 120);

        historyManager.add(first);
        historyManager.add(second);
        historyManager.add(third);

        historyManager.remove(first.getId());

        List<Task> history = historyManager.getHistory();
        assertEquals(List.of(second, third), history);
    }

    @Test
    void shouldRemoveTaskFromMiddle() {
        Task first = storeTask("first", 0);
        Task second = storeTask("second", 60);
        Task third = storeTask("third", 120);

        historyManager.add(first);
        historyManager.add(second);
        historyManager.add(third);

        historyManager.remove(second.getId());

        List<Task> history = historyManager.getHistory();
        assertEquals(List.of(first, third), history);
    }

    @Test
    void shouldRemoveTaskFromEnd() {
        Task first = storeTask("first", 0);
        Task second = storeTask("second", 60);
        Task third = storeTask("third", 120);

        historyManager.add(first);
        historyManager.add(second);
        historyManager.add(third);

        historyManager.remove(third.getId());

        List<Task> history = historyManager.getHistory();
        assertEquals(List.of(first, second), history);
    }

    @Test
    void shouldKeepOrderWhenAddingDistinctTasks() {
        Task first = storeTask("first", 0);
        Task second = storeTask("second", 60);

        historyManager.add(first);
        historyManager.add(second);

        List<Task> history = historyManager.getHistory();
        assertEquals(List.of(first, second), history);
    }

    private Task storeTask(String title, long minutesShift) {
        Task task = createTask(title);
        task.setStartTime(BASE_TIME.plusMinutes(minutesShift));
        taskManager.createTask(task);
        return task;
    }

    private Task createTask(String title) {
        return new Task(title, title + " description",
                Duration.ofMinutes(30), BASE_TIME);
    }
}
