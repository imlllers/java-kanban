package ru.practicum.manager;

import org.junit.jupiter.api.Test;
import ru.practicum.model.Task;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InMemoryTaskManagerTest extends TaskManagerTest<InMemoryTaskManager> {

    @Override
    protected InMemoryTaskManager createTaskManager() {
        return new InMemoryTaskManager();
    }

    @Test
    void shouldReturnPrioritizedTasksSortedByStartTime() {
        Task later = new Task("later", "desc", Duration.ofMinutes(30), BASE_TIME.plusHours(1));
        Task earlier = new Task("earlier", "desc", Duration.ofMinutes(30), BASE_TIME);

        manager.createTask(later);
        manager.createTask(earlier);

        List<Task> prioritized = new ArrayList<>(manager.getPrioritizedTasks());
        assertEquals(List.of(earlier, later), prioritized, "Задачи должны сортироваться по времени начала");
    }
}
