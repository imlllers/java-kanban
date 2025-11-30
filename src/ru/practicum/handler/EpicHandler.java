package ru.practicum.handler;

import com.google.gson.GsonBuilder;
import com.sun.net.httpserver.HttpExchange;
import ru.practicum.adapter.DurationAdapter;
import ru.practicum.adapter.LocalDateTimeAdapter;
import ru.practicum.exception.NotFoundException;
import ru.practicum.manager.TaskManager;
import ru.practicum.model.Epic;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import com.google.gson.Gson;

public class EpicHandler extends BaseHttpHandler {
    private final TaskManager taskManager;
    private final Gson gson = new GsonBuilder()
            .setPrettyPrinting()
            .registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter())
            .registerTypeAdapter(Duration.class, new DurationAdapter())
            .create();

    public EpicHandler(TaskManager taskManager) {
        this.taskManager = taskManager;
    }

    @Override
    public void handle(HttpExchange httpExchange) throws IOException {
        try {
            String endpoint = getEndpoint(httpExchange.getRequestURI().getPath(), httpExchange.getRequestMethod());
            switch (endpoint) {
                case "get_epics":
                    handleGetEpics(httpExchange);
                    break;
                case "get_epics_id":
                    handleGetEpicById(httpExchange);
                    break;
                case "get_epics_id_subtasks":
                    handleGetEpicSubtasks(httpExchange);
                    break;
                case "post_epics":
                    handlePostEpic(httpExchange);
                    break;
                case "delete_epics_id":
                    handleDeleteEpic(httpExchange);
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

    private void handleGetEpics(HttpExchange httpExchange) throws IOException {
        String response = gson.toJson(taskManager.getAllEpics());
        sendText(httpExchange, response);
    }

    private void handleGetEpicById(HttpExchange httpExchange) throws IOException {
        Optional<Integer> epicIdOpt = getEpicId(httpExchange);
        if (epicIdOpt.isEmpty()) {
            sendText(httpExchange, "Неверный идентификатор эпика");
            return;
        }
        Epic epic = taskManager.getEpic(epicIdOpt.get());
        String response = gson.toJson(epic);
        sendText(httpExchange, response);
    }

    private void handleGetEpicSubtasks(HttpExchange httpExchange) throws IOException {
        Optional<Integer> epicIdOpt = getEpicId(httpExchange);
        if (epicIdOpt.isEmpty()) {
            sendText(httpExchange, "Неверный идентификатор эпика");
            return;
        }
        taskManager.getEpic(epicIdOpt.get());
        String response = gson.toJson(taskManager.getAllEpicSubtasks(epicIdOpt.get()));
        sendText(httpExchange, response);
    }

    private void handlePostEpic(HttpExchange exchange) throws IOException {
        Optional<Integer> epicIdOpt = getEpicId(exchange);
        Epic epicFromJson = readEpicFromJson(exchange);
        if (epicIdOpt.isEmpty()) {
            taskManager.createEpic(epicFromJson);
            String response = gson.toJson(epicFromJson);
            sendText(exchange, response);
            return;
        }
        int epicId = epicIdOpt.get();
        taskManager.getEpic(epicId);
        epicFromJson.setId(epicId);
        taskManager.updateEpic(epicFromJson);
        String response = gson.toJson(epicFromJson);
        sendText(exchange, response);
    }

    private void handleDeleteEpic(HttpExchange httpExchange) throws IOException {
        Optional<Integer> epicIdOpt = getEpicId(httpExchange);
        if (epicIdOpt.isEmpty()) {
            sendText(httpExchange, "Неверный идентификатор эпика");
            return;
        }
        taskManager.deleteEpic(epicIdOpt.get());
        sendText(httpExchange, "Эпик удален");
    }

    private String getEndpoint(String requestPath, String requestMethod) {
        String[] pathParts = requestPath.split("/");
        if ("GET".equals(requestMethod) && pathParts.length == 2) {
            return "get_epics";
        }
        if ("GET".equals(requestMethod) && pathParts.length == 3) {
            return "get_epics_id";
        }
        if ("GET".equals(requestMethod) && pathParts.length == 4 && "subtasks".equals(pathParts[3])) {
            return "get_epics_id_subtasks";
        }
        if ("POST".equals(requestMethod) && pathParts.length == 2) {
            return "post_epics";
        }
        if ("POST".equals(requestMethod) && pathParts.length == 3) {
            return "post_epics";
        }
        if ("DELETE".equals(requestMethod) && pathParts.length == 3) {
            return "delete_epics_id";
        }
        return "unknown";
    }

    private Optional<Integer> getEpicId(HttpExchange httpExchange) {
        String[] pathParts = httpExchange.getRequestURI().getPath().split("/");
        if (pathParts.length >= 3) {
            try {
                int epicId = Integer.parseInt(pathParts[2]);
                return Optional.of(epicId);
            } catch (NumberFormatException e) {
                return Optional.empty();
            }
        }

        return Optional.empty();
    }

    private Epic readEpicFromJson(HttpExchange httpExchange) throws IOException {
        Epic epic = gson.fromJson(new InputStreamReader(httpExchange.getRequestBody(), StandardCharsets.UTF_8),
                Epic.class);
        if (epic == null) {
            throw new IllegalArgumentException("Не удалось прочитать данные эпика из JSON");
        }
        return epic;
    }
}
