package ru.practicum.manager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.practicum.exception.NotFoundException;
import ru.practicum.exception.TimeConflictException;
import ru.practicum.model.Epic;
import ru.practicum.model.Status;
import ru.practicum.model.Subtask;
import ru.practicum.model.Task;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

abstract class TaskManagerTest<T extends TaskManager> {

    protected static final LocalDateTime BASE_TIME = LocalDateTime.of(2025, 1, 1, 10, 0);

    protected T manager;

    protected abstract T createTaskManager();

    @BeforeEach
    void setUp() {
        manager = createTaskManager();
    }

    @Test
    void shouldCreateAndGetTask() {
        Task task = newTask("task1", 0);
        int id = manager.createTask(task);

        assertEquals(task, manager.getTask(id), "Созданная задача должна возвращаться менеджером");
    }

    @Test
    void shouldUpdateTaskFields() {
        Task task = newTask("task2", 0);
        int id = manager.createTask(task);

        task.setTitle("updated");
        task.setDescription("new description");
        task.setStatus(Status.DONE);
        manager.updateTask(task);

        Task updated = manager.getTask(id);
        assertEquals("updated", updated.getTitle());
        assertEquals("new description", updated.getDescription());
        assertEquals(Status.DONE, updated.getStatus());
    }

    @Test
    void shouldDeleteAllTasks() {
        manager.createTask(newTask("task3", 0));
        manager.createTask(newTask("task4", 60));

        manager.deleteAllTasks();

        assertTrue(manager.getAllTasks().isEmpty(), "После удаления задач список должен быть пуст");
    }

    @Test
    void shouldMaintainSubtaskEpicLink() {
        Epic epic = new Epic("epic", "desc");
        int epicId = manager.createEpic(epic);

        Subtask subtask = newSubtask(epicId, "sub1", 0);
        int subtaskId = manager.createSubtask(subtask);

        List<Subtask> subtasks = manager.getAllEpicSubtasks(epicId);
        assertEquals(1, subtasks.size(), "Эпик должен содержать одну подзадачу");
        assertEquals(epicId, subtasks.getFirst().getEpicId(), "У подзадачи должен быть корректный epicId");
        assertEquals(subtaskId, subtasks.getFirst().getId(), "ID подзадачи должен совпадать");
    }

    @Test
    void shouldRemoveSubtaskAndNotLeaveIdInEpic() {
        Epic epic = new Epic("epic title", "epic description");
        int epicId = manager.createEpic(epic);

        Subtask sub1 = newSubtask(epicId, "sub1", 0);
        Subtask sub2 = newSubtask(epicId, "sub2", 60);
        int subId1 = manager.createSubtask(sub1);
        int subId2 = manager.createSubtask(sub2);

        manager.deleteSubtask(subId1);

        List<Subtask> remaining = manager.getAllEpicSubtasks(epicId);
        assertEquals(1, remaining.size());
        assertEquals(subId2, remaining.getFirst().getId());
    }

    @Test
    void shouldClearEpicAfterDeletingAllSubtasks() {
        Epic epic = new Epic("epic title", "epic description");
        int epicId = manager.createEpic(epic);
        manager.createSubtask(newSubtask(epicId, "sub1", 0));
        manager.createSubtask(newSubtask(epicId, "sub2", 60));

        manager.deleteAllSubtasks();

        assertTrue(manager.getAllEpicSubtasks(epicId).isEmpty());
        assertEquals(Status.NEW, manager.getEpic(epicId).getStatus(), "Статус эпика должен стать NEW");
    }

    @Test
    void shouldNotKeepDeletedEpicInManager() {
        Epic epic = new Epic("epic title", "epic description");
        int epicId = manager.createEpic(epic);

        manager.deleteEpic(epicId);

        assertThrows(NotFoundException.class, () -> manager.getEpic(epicId),
                "Удалённый эпик не должен возвращаться");
    }

    @Test
    void shouldDeleteAllEpicsAndSubtasks() {
        manager.createEpic(new Epic("epic1", "desc1"));
        manager.createEpic(new Epic("epic2", "desc2"));
        manager.deleteAllEpics();

        assertTrue(manager.getAllEpics().isEmpty());
        assertTrue(manager.getAllSubtasks().isEmpty());
    }

    @Test
    void shouldRemoveSubtasksWhenDeletingEpic() {
        Epic epic = new Epic("epic", "desc");
        int epicId = manager.createEpic(epic);
        Subtask subtask = newSubtask(epicId, "sub", 0);
        int subId = manager.createSubtask(subtask);

        manager.deleteEpic(epicId);

        assertThrows(NotFoundException.class, () -> manager.getSubtask(subId),
                "Подзадачи удалённого эпика должны исчезнуть из менеджера");
    }

    @Test
    void epicStatusShouldBeNewWhenAllSubtasksNew() {
        Epic epic = new Epic("epic", "desc");
        int epicId = manager.createEpic(epic);
        manager.createSubtask(newSubtask(epicId, "sub1", 0));
        manager.createSubtask(newSubtask(epicId, "sub2", 60));

        assertEquals(Status.NEW, manager.getEpic(epicId).getStatus());
    }

    @Test
    void epicStatusShouldBeDoneWhenAllSubtasksDone() {
        Epic epic = new Epic("epic", "desc");
        int epicId = manager.createEpic(epic);
        Subtask sub1 = newSubtask(epicId, "sub1", 0);
        Subtask sub2 = newSubtask(epicId, "sub2", 60);
        manager.createSubtask(sub1);
        manager.createSubtask(sub2);

        sub1.setStatus(Status.DONE);
        sub2.setStatus(Status.DONE);
        manager.updateSubtask(sub1);
        manager.updateSubtask(sub2);

        assertEquals(Status.DONE, manager.getEpic(epicId).getStatus());
    }

    @Test
    void epicStatusShouldBeInProgressWhenNewAndDone() {
        Epic epic = new Epic("epic", "desc");
        int epicId = manager.createEpic(epic);
        Subtask sub1 = newSubtask(epicId, "sub1", 0);
        Subtask sub2 = newSubtask(epicId, "sub2", 60);
        manager.createSubtask(sub1);
        manager.createSubtask(sub2);

        sub1.setStatus(Status.DONE);
        manager.updateSubtask(sub1);

        assertEquals(Status.IN_PROGRESS, manager.getEpic(epicId).getStatus());
    }

    @Test
    void epicStatusShouldBeInProgressWhenAllInProgress() {
        Epic epic = new Epic("epic", "desc");
        int epicId = manager.createEpic(epic);
        Subtask sub1 = newSubtask(epicId, "sub1", 0);
        Subtask sub2 = newSubtask(epicId, "sub2", 60);
        manager.createSubtask(sub1);
        manager.createSubtask(sub2);

        sub1.setStatus(Status.IN_PROGRESS);
        sub2.setStatus(Status.IN_PROGRESS);
        manager.updateSubtask(sub1);
        manager.updateSubtask(sub2);

        assertEquals(Status.IN_PROGRESS, manager.getEpic(epicId).getStatus());
    }

    @Test
    void epicShouldAggregateTimeFromSubtasks() {
        Epic epic = new Epic("epic", "desc");
        int epicId = manager.createEpic(epic);
        Subtask first = newSubtask(epicId, "sub1", 0);
        Subtask second = newSubtask(epicId, "sub2", 120);
        second.setDuration(Duration.ofMinutes(45));
        second.setStartTime(BASE_TIME.plusMinutes(120));

        manager.createSubtask(first);
        manager.createSubtask(second);

        Epic storedEpic = manager.getEpic(epicId);
        assertEquals(Duration.ofMinutes(75), storedEpic.getDuration(),
                "Продолжительность эпика должна равняться сумме подзадач");
        assertEquals(first.getStartTime(), storedEpic.getStartTime(),
                "Старт эпика равен самому раннему старту подзадач");
        assertEquals(second.getEndTime(), storedEpic.getEndTime(),
                "Завершение эпика равно самому позднему окончанию подзадач");
    }

    @Test
    void shouldPreventOverlappingTasks() {
        Task first = newTask("early task", 0);
        Task overlapping = newTask("overlap", 10);

        manager.createTask(first);

        assertThrows(
                TimeConflictException.class,
                () -> manager.createTask(overlapping),
                "Менеджер должен бросать исключение при пересечении задач"
        );
    }

    @Test
    void shouldAllowNonOverlappingTasks() {
        Task first = new Task("first", "desc",
                Duration.ofMinutes(30), BASE_TIME);
        Task second = new Task("second", "desc",
                Duration.ofMinutes(30), BASE_TIME.plusMinutes(30));

        int firstId = manager.createTask(first);
        int secondId = manager.createTask(second);

        assertTrue(firstId > 0);
        assertTrue(secondId > 0);
        assertEquals(2, manager.getAllTasks().size());
    }

    @Test
    void shouldDetectOverlapWithIsTimeCross() {
        Task first = new Task("first", "desc",
                Duration.ofMinutes(30), BASE_TIME);
        Task second = new Task("second", "desc",
                Duration.ofMinutes(30), BASE_TIME.plusMinutes(15));

        assertTrue(manager.isTimeCross(first, second), "Пересекающиеся задачи должны обнаруживаться");
    }

    @Test
    void shouldTrackHistoryInOrder() {
        Task first = newTask("history1", 0);
        Task second = newTask("history2", 60);
        int firstId = manager.createTask(first);
        int secondId = manager.createTask(second);

        manager.getTask(firstId);
        manager.getTask(secondId);

        List<Task> history = manager.getHistory();
        assertEquals(2, history.size());
        assertEquals(firstId, history.getFirst().getId());
        assertEquals(secondId, history.get(1).getId());
    }

    private Task newTask(String title, long minutesShift) {
        return new Task(title, title + " description",
                Duration.ofMinutes(30), BASE_TIME.plusMinutes(minutesShift));
    }

    protected Subtask newSubtask(int epicId, String title, long minutesShift) {
        return new Subtask(title, title + " description", epicId,
                Duration.ofMinutes(30), BASE_TIME.plusMinutes(minutesShift));
    }
}

