package ru.practicum.manager;

import org.junit.jupiter.api.Test;
import ru.practicum.exception.ManagerLoadException;
import ru.practicum.exception.ManagerSaveException;
import ru.practicum.model.Epic;
import ru.practicum.model.Subtask;
import ru.practicum.model.Task;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class FileBackedTaskManagerTest extends TaskManagerTest<FileBackedTaskManager> {
    private File tempFile;

    @Override
    protected FileBackedTaskManager createTaskManager() {
        try {
            tempFile = File.createTempFile("tasks", ".csv");
            tempFile.deleteOnExit();
            return new FileBackedTaskManager(tempFile);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void shouldSaveAndLoadEmptyFile() {
        manager.save();

        FileBackedTaskManager loaded = FileBackedTaskManager.loadFromFile(tempFile);

        assertTrue(loaded.getAllTasks().isEmpty());
        assertTrue(loaded.getAllEpics().isEmpty());
        assertTrue(loaded.getAllSubtasks().isEmpty());
    }

    @Test
    void shouldSaveAndLoadMultipleTasks() {
        Task task1 = new Task("task title1", "task description1",
                Duration.ofMinutes(30), BASE_TIME);
        Task task2 = new Task("task title2", "task description2",
                Duration.ofMinutes(30), BASE_TIME.plusHours(1));
        manager.createTask(task1);
        manager.createTask(task2);

        Epic epic = new Epic("epic title1", "epic description1");
        manager.createEpic(epic);

        Subtask sub1 = newSubtask(epic.getId(), "sub title1", 120);
        Subtask sub2 = newSubtask(epic.getId(), "sub title2", 180);
        manager.createSubtask(sub1);
        manager.createSubtask(sub2);

        manager.save();

        FileBackedTaskManager loaded = FileBackedTaskManager.loadFromFile(tempFile);

        assertEquals(2, loaded.getAllTasks().size());
        assertEquals(1, loaded.getAllEpics().size());
        assertEquals(2, loaded.getAllSubtasks().size());

        Task loadedTask = loaded.getAllTasks().getFirst();
        assertEquals(task1.getId(), loadedTask.getId());
        assertEquals(task1.getTitle(), loadedTask.getTitle());
        assertEquals(task1.getDescription(), loadedTask.getDescription());
        assertEquals(task1.getStatus(), loadedTask.getStatus());
        assertEquals(task1.getStartTime(), loadedTask.getStartTime());
        assertEquals(task1.getDuration(), loadedTask.getDuration());
        assertEquals(task1.getEndTime(), loadedTask.getEndTime());

        Epic loadedEpic = loaded.getAllEpics().getFirst();
        assertEquals(epic.getId(), loadedEpic.getId());
        assertEquals(epic.getTitle(), loadedEpic.getTitle());
        assertEquals(epic.getDescription(), loadedEpic.getDescription());
        assertEquals(2, loadedEpic.getSubtaskIds().size());
        assertEquals(sub1.getStartTime(), loadedEpic.getStartTime());
        assertEquals(sub2.getEndTime(), loadedEpic.getEndTime());
        assertEquals(sub1.getDuration().plus(sub2.getDuration()), loadedEpic.getDuration());

        Subtask loadedSub = loaded.getAllSubtasks().getFirst();
        assertEquals(sub1.getId(), loadedSub.getId());
        assertEquals(sub1.getTitle(), loadedSub.getTitle());
        assertEquals(sub1.getDescription(), loadedSub.getDescription());
        assertEquals(sub1.getStatus(), loadedSub.getStatus());
        assertEquals(loadedEpic.getId(), loadedSub.getEpicId());
        assertEquals(sub1.getStartTime(), loadedSub.getStartTime());
        assertEquals(sub1.getDuration(), loadedSub.getDuration());
    }

    @Test
    void shouldRestoreCounterCorrectly() {
        Task task = new Task("task title", "task description",
                Duration.ofMinutes(30), BASE_TIME);
        manager.createTask(task);
        manager.save();

        FileBackedTaskManager loaded = FileBackedTaskManager.loadFromFile(tempFile);

        assertTrue(loaded.counter >= task.getId());
    }

    @Test
    void shouldThrowWhenLoadingMissingFile() {
        File missing = new File("missing-" + System.nanoTime() + ".csv");

        assertThrows(ManagerLoadException.class,
                () -> FileBackedTaskManager.loadFromFile(missing));
    }

    @Test
    void shouldThrowWhenSavingToDirectory() throws IOException {
        File directory = Files.createTempDirectory("tasks-dir").toFile();
        FileBackedTaskManager directoryManager = new FileBackedTaskManager(directory);
        Task task = new Task("task", "desc", Duration.ofMinutes(30), BASE_TIME);

        assertThrows(ManagerSaveException.class, () -> directoryManager.createTask(task));
    }

    @Test
    void shouldNotThrowWhenSavingValidFile() {
        Task task = new Task("task-ok", "desc", Duration.ofMinutes(30), BASE_TIME);

        assertDoesNotThrow(() -> manager.createTask(task));
    }
}
