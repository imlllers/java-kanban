package ru.practicum.handler;

import com.google.gson.GsonBuilder;
import com.sun.net.httpserver.HttpExchange;
import ru.practicum.adapter.DurationAdapter;
import ru.practicum.adapter.LocalDateTimeAdapter;
import ru.practicum.exception.NotFoundException;
import ru.practicum.manager.InMemoryTaskManager;
import ru.practicum.manager.TaskManager;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;
import ru.practicum.model.Task;

public class PrioritizedHandler extends BaseHttpHandler {
    private final TaskManager taskManager;
    private final Gson gson = new GsonBuilder()
            .setPrettyPrinting()
            .registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter())
            .registerTypeAdapter(Duration.class, new DurationAdapter())
            .create();

    public PrioritizedHandler(TaskManager taskManager) {
        this.taskManager = taskManager;
    }

    @Override
    public void handle(HttpExchange httpExchange) throws IOException {
        try {
            String method = httpExchange.getRequestMethod();
            String path = httpExchange.getRequestURI().getPath();
            if ("GET".equals(method) && "/prioritized".equals(path)) {
                handleGetPrioritized(httpExchange);
            } else {
                sendNotFound(httpExchange, "Такого эндпоинта не существует");
            }
        } catch (NotFoundException e) {
            sendNotFound(httpExchange, e.getMessage());
        } catch (IllegalArgumentException e) {
            sendText(httpExchange, e.getMessage());
        } catch (Exception e) {
            sendText(httpExchange, "Внутренняя ошибка сервера: " + e.getMessage());
        }
    }

    private void handleGetPrioritized(HttpExchange httpExchange) throws IOException {
        if (taskManager instanceof InMemoryTaskManager) {
            InMemoryTaskManager inMemoryTaskManager = (InMemoryTaskManager) taskManager;
            List<Task> prioritizedTasks = new ArrayList<>(inMemoryTaskManager.getPrioritizedTasks());
            String response = gson.toJson(prioritizedTasks);
            sendText(httpExchange, response);
        } else {
            sendText(httpExchange, "Метод getPrioritizedTasks не поддерживается");
        }
    }
}
