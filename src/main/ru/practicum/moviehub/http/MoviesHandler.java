package ru.practicum.moviehub.http;

import com.google.gson.JsonParseException;
import com.sun.net.httpserver.HttpExchange;
import ru.practicum.moviehub.model.Movie;
import ru.practicum.moviehub.store.MoviesStore;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class MoviesHandler extends BaseHttpHandler {
    private final MoviesStore store;

    public MoviesHandler(MoviesStore store) {
        this.store = store;
    }

    @Override
    public void handle(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (path.equals("/movies")) {
            switch (ex.getRequestMethod()) {
                case "GET" -> sendJson(ex, 200, gson.toJson(store.getAll()));
                case "POST" -> createMovie(ex);
                default -> methodNotAllowed(ex, "GET, POST");
            }
        } else if (path.startsWith("/movies/") && path.indexOf('/', 8) == -1) {
            handleMovie(ex, path.substring(8));
        } else {
            sendError(ex, 404, "Путь не найден");
        }
    }

    private void createMovie(HttpExchange ex) throws IOException {
        Movie input;
        try {
            String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            input = gson.fromJson(body, Movie.class);
        } catch (JsonParseException e) {
            sendError(ex, 400, "Некорректный JSON");
            return;
        }
        if (input == null || input.getTitle() == null || input.getTitle().isBlank() || input.getYear() <= 0) {
            sendError(ex, 400, "Укажите название фильма и положительный год выпуска");
            return;
        }
        sendJson(ex, 201, gson.toJson(store.add(input)));
    }

    private void handleMovie(HttpExchange ex, String value) throws IOException {
        int id;
        try {
            id = Integer.parseInt(value);
        } catch (NumberFormatException e) {
            id = 0;
        }
        if (id <= 0) {
            sendError(ex, 400, "Идентификатор должен быть положительным целым числом");
            return;
        }
        switch (ex.getRequestMethod()) {
            case "GET" -> {
                Movie movie = store.getById(id);
                if (movie == null) {
                    sendError(ex, 404, "Фильм не найден");
                } else {
                    sendJson(ex, 200, gson.toJson(movie));
                }
            }
            case "DELETE" -> {
                if (store.delete(id)) {
                    sendNoContent(ex);
                } else {
                    sendError(ex, 404, "Фильм не найден");
                }
            }
            default -> methodNotAllowed(ex, "GET, DELETE");
        }
    }

    private void methodNotAllowed(HttpExchange ex, String allowed) throws IOException {
        ex.getResponseHeaders().set("Allow", allowed);
        sendError(ex, 405, "Метод не поддерживается");
    }
}
