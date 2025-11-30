package ru.practicum.handler;

import com.google.gson.GsonBuilder;
import com.sun.net.httpserver.HttpExchange;
import ru.practicum.adapter.DurationAdapter;
import ru.practicum.adapter.LocalDateTimeAdapter;
import ru.practicum.exception.NotFoundException;
import ru.practicum.manager.TaskManager;
import ru.practicum.model.Task;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import com.google.gson.Gson;

public class TaskHandler extends BaseHttpHandler {
    private final TaskManager taskManager;
    private final Gson gson = new GsonBuilder()
            .setPrettyPrinting()
            .registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter())
            .registerTypeAdapter(Duration.class, new DurationAdapter())
            .create();

    public TaskHandler(TaskManager taskManager) {
        this.taskManager = taskManager;
    }

    @Override
    public void handle(HttpExchange httpExchange) throws IOException {
        try {
            String endpoint = getEndpoint(httpExchange.getRequestURI().getPath(), httpExchange.getRequestMethod());
            switch (endpoint) {
                case "get_tasks":
                    handleGetTasks(httpExchange);
                    break;
                case "get_tasks_id":
                    handleGetTaskById(httpExchange);
                    break;
                case "post_tasks":
                    handlePostTask(httpExchange);
                    break;
                case "delete_tasks_id":
                    handleDeleteTask(httpExchange);
                    break;
                default:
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

    private void handleGetTasks(HttpExchange httpExchange) throws IOException {
        String response = gson.toJson(taskManager.getAllTasks());
        sendText(httpExchange, response);
    }

    private void handleGetTaskById(HttpExchange httpExchange) throws IOException {
        Optional<Integer> taskIdOpt = getTaskId(httpExchange);
        if (taskIdOpt.isEmpty()) {
            sendText(httpExchange, "Неверный идентификатор задачи");
            return;
        }
        Task task = taskManager.getTask(taskIdOpt.get());
        String response = gson.toJson(task);
        sendText(httpExchange, response);
    }

    private void handlePostTask(HttpExchange exchange) throws IOException {
        Optional<Integer> taskIdOpt = getTaskId(exchange);
        Task taskFromJson = readTaskFromJson(exchange);
        if (taskIdOpt.isEmpty()) {
            int id = taskManager.createTask(taskFromJson);
            if (id == -1) {
                sendHasInteractions(exchange,
                        "Время задачи пересекается с существующей");
                return;
            }
            String response = gson.toJson(taskFromJson);
            sendText(exchange, response);
            return;
        }
        int taskId = taskIdOpt.get();
        taskManager.getTask(taskId);
        taskFromJson.setId(taskId);
        if (!taskManager.isTaskTimeValid(taskFromJson)) {
            sendHasInteractions(exchange,
                    "Время задачи пересекается с существующей");
            return;
        }
        taskManager.updateTask(taskFromJson);
        String response = gson.toJson(taskFromJson);
        sendText(exchange, response);
    }

    private void handleDeleteTask(HttpExchange httpExchange) throws IOException {
        Optional<Integer> taskIdOpt = getTaskId(httpExchange);
        if (taskIdOpt.isEmpty()) {
            sendText(httpExchange, "Неверный идентификатор задачи");
            return;
        }
        taskManager.deleteTask(taskIdOpt.get());
        sendText(httpExchange, "Задача удалена");
    }

    private String getEndpoint(String requestPath, String requestMethod) {
        String[] pathParts = requestPath.split("/");
        if ("GET".equals(requestMethod) && pathParts.length == 2) {
            return "get_tasks";
        }
        if ("GET".equals(requestMethod) && pathParts.length == 3) {
            return "get_tasks_id";
        }
        if ("POST".equals(requestMethod) && pathParts.length == 2) {
            return "post_tasks";
        }
        if ("POST".equals(requestMethod) && pathParts.length == 3) {
            return "post_tasks";
        }
        if ("DELETE".equals(requestMethod) && pathParts.length == 3) {
            return "delete_tasks_id";
        }
        return "unknown";
    }

    private Optional<Integer> getTaskId(HttpExchange httpExchange) {
        String[] pathParts = httpExchange.getRequestURI().getPath().split("/");
        if (pathParts.length >= 3) {
            try {
                int taskId = Integer.parseInt(pathParts[2]);
                return Optional.of(taskId);
            } catch (NumberFormatException e) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    private Task readTaskFromJson(HttpExchange httpExchange) throws IOException {
        Task task = gson.fromJson(new InputStreamReader(httpExchange.getRequestBody(), StandardCharsets.UTF_8),
                Task.class);
        if (task == null) {
            throw new IllegalArgumentException("Не удалось прочитать данные задачи из JSON");
        }
        return task;
    }
}
