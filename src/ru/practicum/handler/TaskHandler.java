package ru.practicum.handler;

import com.sun.net.httpserver.HttpExchange;
import ru.practicum.exception.NotFoundException;
import ru.practicum.exception.TimeConflictException;
import ru.practicum.manager.TaskManager;
import ru.practicum.model.Endpoint;
import ru.practicum.model.Task;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

public class TaskHandler extends BaseHttpHandler {
    public TaskHandler(TaskManager taskManager) {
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
                case GET_TASKS:
                    handleGetTasks(httpExchange);
                    break;
                case GET_TASK_BY_ID:
                    handleGetTaskById(httpExchange);
                    break;
                case POST_TASK:
                    handlePostTask(httpExchange);
                    break;
                case DELETE_TASK_BY_ID:
                    handleDeleteTask(httpExchange);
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

    private void handleGetTasks(HttpExchange httpExchange) throws IOException {
        String response = gson.toJson(taskManager.getAllTasks());
        sendText(httpExchange, response);
    }

    private void handleGetTaskById(HttpExchange httpExchange) throws IOException {
        Optional<Integer> taskIdOpt = getTaskId(httpExchange);
        if (taskIdOpt.isEmpty()) {
            sendRequestError(httpExchange, "Неверный идентификатор задачи");
            return;
        }
        Task task = taskManager.getTask(taskIdOpt.get());
        String response = gson.toJson(task);
        sendText(httpExchange, response);
    }

    private void handlePostTask(HttpExchange exchange) throws IOException {
        try {
            Optional<Integer> taskIdOpt = getTaskId(exchange);
            Task taskFromJson = readTaskFromJson(exchange);
            if (taskIdOpt.isEmpty()) {
                taskManager.createTask(taskFromJson);
                sendText(exchange, gson.toJson(taskFromJson));
                return;
            }
            int taskId = taskIdOpt.get();
            taskManager.getTask(taskId);
            taskFromJson.setId(taskId);
            taskManager.updateTask(taskFromJson);

            sendText(exchange, gson.toJson(taskFromJson));
        } catch (TimeConflictException e) {
            sendHasInteractions(exchange, e.getMessage());
        }
    }

    private void handleDeleteTask(HttpExchange httpExchange) throws IOException {
        Optional<Integer> taskIdOpt = getTaskId(httpExchange);
        if (taskIdOpt.isEmpty()) {
            sendRequestError(httpExchange, "Неверный идентификатор задачи");
            return;
        }
        taskManager.deleteTask(taskIdOpt.get());
        sendText(httpExchange, "Задача удалена");
    }

    private Endpoint getEndpoint(String requestPath, String requestMethod) {
        String[] pathParts = requestPath.split("/");
        switch (requestMethod) {
            case "GET":
                if (pathParts.length == 2) {
                    return Endpoint.GET_TASKS;
                }
                if (pathParts.length == 3) {
                    return Endpoint.GET_TASK_BY_ID;
                }
                break;
            case "POST":
                if (pathParts.length == 2 || pathParts.length == 3) {
                    return Endpoint.POST_TASK;
                }
                break;
            case "DELETE":
                if (pathParts.length == 3) {
                    return Endpoint.DELETE_TASK_BY_ID;
                }
                break;
        }
        return Endpoint.UNKNOWN;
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
