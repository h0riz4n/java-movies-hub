package ru.practicum.moviehub.http;

import com.google.gson.Gson;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ru.practicum.moviehub.api.ErrorResponse;
import ru.practicum.moviehub.model.Movie;
import ru.practicum.moviehub.store.MoviesStore;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class MoviesApiTest {
    private static final String BASE = "http://localhost:8080";
    private static final MoviesStore store = new MoviesStore();
    private static final Gson gson = new Gson();
    private static MoviesServer server;
    private static HttpClient client;

    @BeforeAll
    static void beforeAll() {
        server = new MoviesServer(store, 8080);
        server.start();
        client = HttpClient.newHttpClient();
    }

    @BeforeEach
    void beforeEach() {
        store.clear();
    }

    @AfterAll
    static void afterAll() {
        server.stop();
    }

    private HttpResponse<String> request(String method, String path, String body, int status)
            throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(BASE + path))
                .header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(status, response.statusCode(), response.body());
        if (status != 204) {
            assertEquals("application/json; charset=UTF-8", response.headers().firstValue("Content-Type").orElse(""));
        }
        if (status >= 400) {
            assertFalse(gson.fromJson(response.body(), ErrorResponse.class).getError().isBlank());
        }
        return response;
    }

    @Test
    void getMovies_whenEmpty_returnsEmptyArray() throws Exception {
        assertEquals("[]", request("GET", "/movies", "", 200).body().trim());
    }

    private Movie create(String title) throws Exception {
        String body = gson.toJson(new Movie(0, title, 2001));
        Movie movie = gson.fromJson(request("POST", "/movies", body, 201).body(), Movie.class);
        assertTrue(movie.getId() > 0);
        assertEquals(title, movie.getTitle());
        assertEquals(2001, movie.getYear());
        return movie;
    }

    @Test
    void getMovies_returnsCreatedMoviesInOrder() throws Exception {
        Movie first = create("Амели");
        Movie second = create("Другие");
        assertNotEquals(first.getId(), second.getId());
        List<Movie> movies = gson.fromJson(request("GET", "/movies", "", 200).body(),
                new ListOfMoviesTypeToken().getType());
        assertEquals(2, movies.size());
        assertEquals(first.getId(), movies.get(0).getId());
        assertEquals(second.getTitle(), movies.get(1).getTitle());
    }

    @Test
    void getMovie_returnsMovieById() throws Exception {
        Movie movie = create("Амели");
        assertEquals(gson.toJsonTree(movie), com.google.gson.JsonParser.parseString(
                request("GET", "/movies/" + movie.getId(), "", 200).body()));
    }

    @Test
    void deleteMovie_removesOnlySelectedMovie() throws Exception {
        String path = "/movies/" + create("Амели").getId();
        Movie other = create("Другие");
        assertEquals("", request("DELETE", path, "", 204).body());
        request("GET", path, "", 404);
        request("DELETE", path, "", 404);
        request("GET", "/movies/" + other.getId(), "", 200);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{", "null", "{}", "{\"title\":\"  \",\"year\":2001}",
            "{\"title\":\"Амели\"}", "{\"title\":\"Амели\",\"year\":-1}"})
    void invalidMovie_returnsBadRequest(String body) throws Exception {
        request("POST", "/movies", body, 400);
        assertEquals("[]", request("GET", "/movies", "", 200).body());
    }

    @Test
    void invalidRoutesAndMethods_returnErrors() throws Exception {
        request("GET", "/movies/abc", "", 400);
        request("GET", "/movies/0", "", 400);
        request("GET", "/movies/1/extra", "", 404);
        request("PUT", "/movies", "", 405);
        request("POST", "/movies/1", "", 405);
    }
}
