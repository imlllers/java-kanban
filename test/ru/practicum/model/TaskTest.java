package ru.practicum.model;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TaskTest {
    @Test
    void tasksWithSameIdShouldBeEqual() {
        Task task1 = new Task("title1", "description1",
                Duration.ofMinutes(30), LocalDateTime.now());
        Task task2 = new Task("title2", "description2",
                Duration.ofMinutes(45), LocalDateTime.now().plusHours(1));
        task1.setId(1);
        task2.setId(1);
        assertEquals(task1, task2, "Задачи с одинаковыми Id должны быть равны");
    }

    @Test
    void shouldCalculateEndTimeFromStartAndDuration() {
        LocalDateTime start = LocalDateTime.of(2025, 1, 1, 10, 0);
        Task task = new Task("title", "description",
                Duration.ofMinutes(45), start);

        assertEquals(start.plusMinutes(45), task.getEndTime(),
                "Время окончания должно вычисляться по startTime и duration");
    }

    @Test
    void endTimeShouldBeNullIfStartOrDurationMissing() {
        Task task = new Task("title", "description",
                null, LocalDateTime.of(2025, 1, 1, 10, 0));

        assertNull(task.getEndTime(), "Отсутствие duration должно давать null в getEndTime");

        task.setDuration(Duration.ofMinutes(30));
        task.setStartTime(null);

        assertNull(task.getEndTime(), "Отсутствие startTime должно давать null в getEndTime");
    }
}
