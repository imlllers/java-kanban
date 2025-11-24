package ru.practicum.model;

import org.junit.jupiter.api.Test;
import ru.practicum.manager.InMemoryTaskManager;
import ru.practicum.manager.TaskManager;

import java.time.Duration;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class SubtaskTest {
    @Test
    void managerShouldAssignNewIdEvenIfSubtaskHadEpicId() {
        TaskManager taskManager = new InMemoryTaskManager();
        Epic epic = new Epic("epic title", "epic description");
        int epicId = taskManager.createEpic(epic);

        Subtask subtask = new Subtask("subtask title", "subtask description", epicId,
                Duration.ofMinutes(30), LocalDateTime.now());
        subtask.setId(epicId);

        int assignedId = taskManager.createSubtask(subtask);

        assertNotEquals(epicId, assignedId, "Менеджер должен назначать уникальный id подзадачи");
        assertEquals(epicId, taskManager.getSubtask(assignedId).getEpicId(),
                "Подзадача должна ссылаться на исходный эпик");
    }

    @Test
    void subtasksWithSameIdShouldBeEqual() {
        Subtask subtask1 = new Subtask("title1", "description1", 1,
                Duration.ofMinutes(30), LocalDateTime.now());
        Subtask subtask2 = new Subtask("title2", "description2", 1,
                Duration.ofMinutes(30), LocalDateTime.now().plusHours(1));
        subtask1.setId(10);
        subtask2.setId(10);
        assertEquals(subtask1, subtask2, "Подзадачи с одинаковыми Id должны быть равны");
    }
}
