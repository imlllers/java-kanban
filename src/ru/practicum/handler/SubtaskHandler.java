package ru.practicum.handler;

import com.sun.net.httpserver.HttpExchange;
import ru.practicum.exception.NotFoundException;
import ru.practicum.exception.TimeConflictException;
import ru.practicum.manager.TaskManager;
import ru.practicum.model.Endpoint;
import ru.practicum.model.Subtask;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

public class SubtaskHandler extends BaseHttpHandler {

    public SubtaskHandler(TaskManager taskManager) {
        super(taskManager);
    }

    @Override
    public void handle(HttpExchange httpExchange) throws IOException {
        try {
            Endpoint endpoint = getEndpoint(
                    httpExchange.getRequestURI().getPath(),
                    httpExchange.getRequestMethod()
            );
            switch (endpoint) {
                case GET_SUBTASKS:
                    handleGetSubtasks(httpExchange);
                    break;
                case GET_SUBTASK_BY_ID:
                    handleGetSubtaskById(httpExchange);
                    break;
                case POST_SUBTASK:
                    handlePostSubtask(httpExchange);
                    break;
                case DELETE_SUBTASK_BY_ID:
                    handleDeleteSubtask(httpExchange);
                    break;
                default:
                    sendNotFound(httpExchange, "Такого эндпоинта не существует");
            }
        } catch (NotFoundException e) {
            sendNotFound(httpExchange, e.getMessage());
        } catch (IllegalArgumentException e) {
            sendRequestError(httpExchange, e.getMessage());
        } catch (Exception e) {
            sendRequestError(httpExchange, "Внутренняя ошибка сервера: " + e.getMessage());
        }
    }

    private void handleGetSubtasks(HttpExchange httpExchange) throws IOException {
        sendText(httpExchange, gson.toJson(taskManager.getAllSubtasks()));
    }

    private void handleGetSubtaskById(HttpExchange httpExchange) throws IOException {
        Optional<Integer> id = getSubtaskId(httpExchange);
        if (id.isEmpty()) {
            sendRequestError(httpExchange, "Неверный идентификатор подзадачи");
            return;
        }
        Subtask subtask = taskManager.getSubtask(id.get());
        sendText(httpExchange, gson.toJson(subtask));
    }

    private void handlePostSubtask(HttpExchange exchange) throws IOException {
        try {
            Optional<Integer> idOpt = getSubtaskId(exchange);
            Subtask subtaskFromJson = readSubtaskFromJson(exchange);
            if (idOpt.isEmpty()) {
                taskManager.createSubtask(subtaskFromJson);
                sendText(exchange, gson.toJson(subtaskFromJson));
                return;
            }
            int id = idOpt.get();
            taskManager.getSubtask(id);
            subtaskFromJson.setId(id);
            taskManager.updateSubtask(subtaskFromJson);
            sendText(exchange, gson.toJson(subtaskFromJson));
        } catch (TimeConflictException e) {
            sendHasInteractions(exchange, e.getMessage());
        } catch (NotFoundException e) {
            sendNotFound(exchange, e.getMessage());
        }
    }

    private void handleDeleteSubtask(HttpExchange httpExchange) throws IOException {
        Optional<Integer> id = getSubtaskId(httpExchange);
        if (id.isEmpty()) {
            sendRequestError(httpExchange, "Неверный идентификатор подзадачи");
            return;
        }
        taskManager.deleteSubtask(id.get());
        sendText(httpExchange, "Подзадача удалена");
    }

    private Endpoint getEndpoint(String requestPath, String requestMethod) {
        String[] pathParts = requestPath.split("/");
        switch (requestMethod) {
            case "GET":
                if (pathParts.length == 2) {
                    return Endpoint.GET_SUBTASKS;
                }
                if (pathParts.length == 3) {
                    return Endpoint.GET_SUBTASK_BY_ID;
                }
                break;
            case "POST":
                if (pathParts.length == 2 || pathParts.length == 3) {
                    return Endpoint.POST_SUBTASK;
                }
                break;
            case "DELETE":
                if (pathParts.length == 3) {
                    return Endpoint.DELETE_SUBTASK_BY_ID;
                }
                break;
        }
        return Endpoint.UNKNOWN;
    }

    private Optional<Integer> getSubtaskId(HttpExchange httpExchange) {
        String[] parts = httpExchange.getRequestURI().getPath().split("/");
        if (parts.length >= 3) {
            try {
                return Optional.of(Integer.parseInt(parts[2]));
            } catch (NumberFormatException ignored) {
            }
        }
        return Optional.empty();
    }

    private Subtask readSubtaskFromJson(HttpExchange httpExchange) throws IOException {
        Subtask subtask = gson.fromJson(
                new InputStreamReader(httpExchange.getRequestBody(), StandardCharsets.UTF_8),
                Subtask.class
        );
        if (subtask == null) {
            throw new IllegalArgumentException("Не удалось прочитать данные подзадачи из JSON");
        }
        return subtask;
    }
}
