package ru.practicum.handler;

import com.sun.net.httpserver.HttpExchange;
import ru.practicum.exception.NotFoundException;
import ru.practicum.manager.TaskManager;
import ru.practicum.model.Endpoint;
import ru.practicum.model.Epic;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

public class EpicHandler extends BaseHttpHandler {

    public EpicHandler(TaskManager taskManager) {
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
                case GET_EPICS:
                    handleGetEpics(httpExchange);
                    break;

                case GET_EPIC_BY_ID:
                    handleGetEpicById(httpExchange);
                    break;

                case GET_EPIC_SUBTASKS:
                    handleGetEpicSubtasks(httpExchange);
                    break;

                case POST_EPIC:
                    handlePostEpic(httpExchange);
                    break;

                case DELETE_EPIC_BY_ID:
                    handleDeleteEpic(httpExchange);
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

    private Endpoint getEndpoint(String path, String method) {
        String[] parts = path.split("/");
        switch (method) {
            case "GET":
                if (parts.length == 2) {
                    return Endpoint.GET_EPICS;
                }
                if (parts.length == 3) {
                    return Endpoint.GET_EPIC_BY_ID;
                }
                if (parts.length == 4 && "subtasks".equals(parts[3])) {
                    return Endpoint.GET_EPIC_SUBTASKS;
                }
                break;
            case "POST":
                if (parts.length == 2 || parts.length == 3) {
                    return Endpoint.POST_EPIC;
                }
                break;
            case "DELETE":
                if (parts.length == 3) {
                    return Endpoint.DELETE_EPIC_BY_ID;
                }
                break;
        }
        return Endpoint.UNKNOWN;
    }

    private void handleGetEpics(HttpExchange httpExchange) throws IOException {
        sendText(httpExchange, gson.toJson(taskManager.getAllEpics()));
    }

    private void handleGetEpicById(HttpExchange httpExchange) throws IOException {
        Optional<Integer> epicIdOpt = getEpicId(httpExchange);
        if (epicIdOpt.isEmpty()) {
            sendRequestError(httpExchange, "Неверный идентификатор эпика");
            return;
        }
        Epic epic = taskManager.getEpic(epicIdOpt.get());
        sendText(httpExchange, gson.toJson(epic));
    }

    private void handleGetEpicSubtasks(HttpExchange httpExchange) throws IOException {
        Optional<Integer> epicIdOpt = getEpicId(httpExchange);
        if (epicIdOpt.isEmpty()) {
            sendRequestError(httpExchange, "Неверный идентификатор эпика");
            return;
        }
        taskManager.getEpic(epicIdOpt.get());
        sendText(httpExchange, gson.toJson(taskManager.getAllEpicSubtasks(epicIdOpt.get())));
    }

    private void handlePostEpic(HttpExchange exchange) throws IOException {
        Optional<Integer> epicIdOpt = getEpicId(exchange);
        Epic epicFromJson = readEpicFromJson(exchange);

        if (epicIdOpt.isEmpty()) {
            taskManager.createEpic(epicFromJson);
            sendText(exchange, gson.toJson(epicFromJson));
            return;
        }

        int epicId = epicIdOpt.get();
        taskManager.getEpic(epicId);

        epicFromJson.setId(epicId);
        taskManager.updateEpic(epicFromJson);

        sendText(exchange, gson.toJson(epicFromJson));
    }

    private void handleDeleteEpic(HttpExchange httpExchange) throws IOException {
        Optional<Integer> epicIdOpt = getEpicId(httpExchange);

        if (epicIdOpt.isEmpty()) {
            sendRequestError(httpExchange, "Неверный идентификатор эпика");
            return;
        }

        taskManager.deleteEpic(epicIdOpt.get());
        sendText(httpExchange, "Эпик удален");
    }

    private Optional<Integer> getEpicId(HttpExchange httpExchange) {
        String[] parts = httpExchange.getRequestURI().getPath().split("/");
        if (parts.length >= 3) {
            try {
                return Optional.of(Integer.parseInt(parts[2]));
            } catch (NumberFormatException ignored) {
            }
        }
        return Optional.empty();
    }

    private Epic readEpicFromJson(HttpExchange httpExchange) throws IOException {
        Epic epic = gson.fromJson(
                new InputStreamReader(httpExchange.getRequestBody(), StandardCharsets.UTF_8),
                Epic.class
        );
        if (epic == null) {
            throw new IllegalArgumentException("Не удалось прочитать данные эпика из JSON");
        }
        return epic;
    }
}
