package ru.practicum.model;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EpicTest {
    @Test
    void shouldNotAllowAddingEpicAsSubtaskToItself() {
        Epic epic = new Epic("epic", "description");
        epic.setId(1);
        epic.addSubtask(epic.getId());

        assertFalse(epic.getSubtaskIds().contains(epic.getId()),
                "Эпик нельзя добавить в виде подзадачи");
        assertEquals(0, epic.getSubtaskIds().size(),
                "Список подзадач эпика должен остаться пустым после попытки добавить самого себя");
    }

    @Test
    void epicsWithSameIdShouldBeEqual() {
        Epic epic1 = new Epic("title1", "description1");
        Epic epic2 = new Epic("title2", "description2");
        epic1.setId(1);
        epic2.setId(1);
        assertEquals(epic1, epic2, "Эпики с одинаковыми Id должны быть равны");
    }

    @Test
    void shouldCalculateTimeFromSubtasks() {
        Epic epic = new Epic("epic", "description");
        LocalDateTime start = LocalDateTime.of(2025, 1, 1, 9, 0);
        Subtask sub1 = new Subtask("sub1", "desc1", 1,
                Duration.ofMinutes(30), start);
        Subtask sub2 = new Subtask("sub2", "desc2", 1,
                Duration.ofMinutes(45), start.plusHours(1));

        epic.calculateTime(List.of(sub1, sub2));

        assertEquals(Duration.ofMinutes(75), epic.getDuration(),
                "Продолжительность эпика должна быть суммой длительностей подзадач");
        assertEquals(start, epic.getStartTime(),
                "Время начала эпика должно совпадать с самым ранним стартом подзадач");
        assertEquals(sub2.getEndTime(), epic.getEndTime(),
                "Время окончания эпика должно совпадать с самым поздним окончанием подзадач");
    }
}