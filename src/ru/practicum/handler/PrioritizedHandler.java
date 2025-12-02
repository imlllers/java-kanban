package ru.practicum.handler;

import com.sun.net.httpserver.HttpExchange;
import ru.practicum.exception.NotFoundException;
import ru.practicum.manager.InMemoryTaskManager;
import ru.practicum.manager.TaskManager;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

import ru.practicum.model.Endpoint;
import ru.practicum.model.Task;

public class PrioritizedHandler extends BaseHttpHandler {

    public PrioritizedHandler(TaskManager taskManager) {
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
                case GET_PRIORITIZED:
                    handleGetPrioritized(httpExchange);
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
        String[] pathParts = path.split("/");
        switch (method) {
            case "GET":
                if (pathParts.length == 2 && "prioritized".equals(pathParts[1])) {
                    return Endpoint.GET_PRIORITIZED;
                }
                break;
        }
        return Endpoint.UNKNOWN;
    }

    private void handleGetPrioritized(HttpExchange httpExchange) throws IOException {
        TreeSet<Task> prioritizedTasks = taskManager.getPrioritizedTasks();
        sendText(httpExchange, gson.toJson(prioritizedTasks));
    }
}
