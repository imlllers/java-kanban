package ru.practicum.handler;

import com.google.gson.GsonBuilder;
import com.sun.net.httpserver.HttpExchange;
import ru.practicum.adapter.DurationAdapter;
import ru.practicum.adapter.LocalDateTimeAdapter;
import ru.practicum.exception.NotFoundException;
import ru.practicum.manager.TaskManager;
import ru.practicum.model.Subtask;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import com.google.gson.Gson;

public class SubtaskHandler extends BaseHttpHandler {
    private final TaskManager taskManager;
    private final Gson gson = new GsonBuilder()
            .setPrettyPrinting()
            .registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter())
            .registerTypeAdapter(Duration.class, new DurationAdapter())
            .create();

    public SubtaskHandler(TaskManager taskManager) {
        this.taskManager = taskManager;
    }

    @Override
    public void handle(HttpExchange httpExchange) throws IOException {
        try {
            String endpoint = getEndpoint(httpExchange.getRequestURI().getPath(), httpExchange.getRequestMethod());
            switch (endpoint) {
                case "get_subtasks":
                    handleGetSubtasks(httpExchange);
                    break;
                case "get_subtasks_id":
                    handleGetSubtaskById(httpExchange);
                    break;
                case "post_subtasks":
                    handlePostSubtask(httpExchange);
                    break;
                case "delete_subtasks_id":
                    handleDeleteSubtask(httpExchange);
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

    private void handleGetSubtasks(HttpExchange httpExchange) throws IOException {
        String response = gson.toJson(taskManager.getAllSubtasks());
        sendText(httpExchange, response);
    }

    private void handleGetSubtaskById(HttpExchange httpExchange) throws IOException {
        Optional<Integer> subtaskIdOpt = getSubtaskId(httpExchange);
        if (subtaskIdOpt.isEmpty()) {
            sendText(httpExchange, "Неверный идентификатор подзадачи");
            return;
        }
        Subtask subtask = taskManager.getSubtask(subtaskIdOpt.get());
        String response = gson.toJson(subtask);
        sendText(httpExchange, response);
    }

    private void handlePostSubtask(HttpExchange exchange) throws IOException {
        Optional<Integer> subtaskIdOpt = getSubtaskId(exchange);
        Subtask subtaskFromJson = readSubtaskFromJson(exchange);
        if (subtaskIdOpt.isEmpty()) {
            int id = taskManager.createSubtask(subtaskFromJson);
            if (id == -1) {
                sendHasInteractions(exchange,
                        "Время задачи пересекается с существующей");
                return;
            }
            String response = gson.toJson(subtaskFromJson);
            sendText(exchange, response);
            return;
        }
        int subtaskId = subtaskIdOpt.get();
        taskManager.getSubtask(subtaskId);
        subtaskFromJson.setId(subtaskId);
        if (!taskManager.isTaskTimeValid(subtaskFromJson)) {
            sendHasInteractions(exchange,
                    "Время задачи пересекается с существующей");
            return;
        }
        taskManager.updateSubtask(subtaskFromJson);
        String response = gson.toJson(subtaskFromJson);
        sendText(exchange, response);
    }

    private void handleDeleteSubtask(HttpExchange httpExchange) throws IOException {
        Optional<Integer> subtaskIdOpt = getSubtaskId(httpExchange);
        if (subtaskIdOpt.isEmpty()) {
            sendText(httpExchange, "Неверный идентификатор подзадачи");
            return;
        }
        taskManager.deleteSubtask(subtaskIdOpt.get());
        sendText(httpExchange, "Подзадача удалена");
    }

    private String getEndpoint(String requestPath, String requestMethod) {
        String[] pathParts = requestPath.split("/");
        if ("GET".equals(requestMethod) && pathParts.length == 2) {
            return "get_subtasks";
        }
        if ("GET".equals(requestMethod) && pathParts.length == 3) {
            return "get_subtasks_id";
        }
        if ("POST".equals(requestMethod) && pathParts.length == 2) {
            return "post_subtasks";
        }
        if ("POST".equals(requestMethod) && pathParts.length == 3) {
            return "post_subtasks";
        }
        if ("DELETE".equals(requestMethod) && pathParts.length == 3) {
            return "delete_subtasks_id";
        }
        return "unknown";
    }

    private Optional<Integer> getSubtaskId(HttpExchange httpExchange) {
        String[] pathParts = httpExchange.getRequestURI().getPath().split("/");
        if (pathParts.length >= 3) {
            try {
                int subtaskId = Integer.parseInt(pathParts[2]);
                return Optional.of(subtaskId);
            } catch (NumberFormatException e) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    private Subtask readSubtaskFromJson(HttpExchange httpExchange) throws IOException {
        Subtask subtask = gson.fromJson(new InputStreamReader(httpExchange.getRequestBody(), StandardCharsets.UTF_8),
                Subtask.class);
        if (subtask == null) {
            throw new IllegalArgumentException("Не удалось прочитать данные подзадачи из JSON");
        }
        return subtask;
    }
}
