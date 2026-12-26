package ru.practicum.moviehub.store;

import ru.practicum.moviehub.model.Movie;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MoviesStore {
    private final Map<Integer, Movie> movies = new LinkedHashMap<>();
    private int nextId = 1;

    public synchronized Movie add(Movie input) {
        Movie movie = new Movie(nextId++, input.getTitle(), input.getYear());
        movies.put(movie.getId(), movie);
        return movie;
    }

    public synchronized List<Movie> getAll() {
        return List.copyOf(movies.values());
    }

    public synchronized Movie getById(int id) {
        return movies.get(id);
    }

    public synchronized boolean delete(int id) {
        return movies.remove(id) != null;
    }

    public synchronized void clear() {
        movies.clear();
        nextId = 1;
    }
}
