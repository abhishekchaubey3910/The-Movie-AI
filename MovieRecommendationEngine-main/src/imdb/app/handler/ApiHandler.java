package imdb.app.handler;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import imdb.app.model.Movie;
import imdb.app.model.RecommendationResult;
import imdb.app.repository.MovieRepository;
import imdb.app.service.AnalyticsService;
import imdb.app.service.RecommendationService;
import imdb.app.util.JsonUtil;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ApiHandler implements HttpHandler {
    private final MovieRepository movieRepository;
    private final RecommendationService recommendationService;
    private final AnalyticsService analyticsService;

    public ApiHandler(
            MovieRepository movieRepository,
            RecommendationService recommendationService,
            AnalyticsService analyticsService
    ) {
        this.movieRepository = movieRepository;
        this.recommendationService = recommendationService;
        this.analyticsService = analyticsService;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            writeJson(exchange, 405, Map.of("error", "Only GET is supported."));
            return;
        }

        String path = exchange.getRequestURI().getPath();
        if (path.equals("/api/movies")) {
            handleMovies(exchange);
            return;
        }

        if (path.equals("/api/genres")) {
            writeJson(exchange, 200, Map.of("genres", movieRepository.findAllGenres()));
            return;
        }

        if (path.equals("/api/recommendations")) {
            handleRecommendations(exchange);
            return;
        }

        if (path.equals("/api/analytics")) {
            writeJson(exchange, 200, analyticsService.buildDashboard());
            return;
        }

        writeJson(exchange, 404, Map.of("error", "API route not found."));
    }

    private void handleMovies(HttpExchange exchange) throws IOException {
        Map<String, String> query = parseQuery(exchange.getRequestURI());
        String genre = query.get("genre");
        String industry = query.get("industry");

        List<Map<String, Object>> moviePayload = movieRepository.search(genre, industry)
                .stream()
                .map(this::movieToMap)
                .toList();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("movies", moviePayload);
        response.put("count", moviePayload.size());
        writeJson(exchange, 200, response);
    }

    private void handleRecommendations(HttpExchange exchange) throws IOException {
        Map<String, String> query = parseQuery(exchange.getRequestURI());
        String genre = query.get("genre");
        String industry = query.get("industry");

        List<Map<String, Object>> response = recommendationService.recommend(genre, industry)
                .stream()
                .map(this::recommendationToMap)
                .toList();

        writeJson(exchange, 200, Map.of("recommendations", response, "count", response.size()));
    }

    private Map<String, Object> movieToMap(Movie movie) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", movie.id());
        item.put("title", movie.title());
        item.put("year", movie.year());
        item.put("genres", movie.genres());
        item.put("industry", movie.industry());
        item.put("rating", movie.rating());
        item.put("votes", movie.votes());
        item.put("runtimeMinutes", movie.runtimeMinutes());
        item.put("director", movie.director());
        item.put("language", movie.language());
        item.put("description", movie.description());
        return item;
    }

    private Map<String, Object> recommendationToMap(RecommendationResult result) {
        Map<String, Object> item = movieToMap(result.movie());
        item.put("score", Math.round(result.score() * 10.0) / 10.0);
        item.put("reason", result.reason());
        return item;
    }

    private void writeJson(HttpExchange exchange, int statusCode, Object body) throws IOException {
        byte[] data = JsonUtil.toJson(body).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(statusCode, data.length);
        try (OutputStream outputStream = exchange.getResponseBody()) {
            outputStream.write(data);
        }
    }

    private void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
    }

    private Map<String, String> parseQuery(URI uri) {
        Map<String, String> values = new LinkedHashMap<>();
        String rawQuery = uri.getRawQuery();
        if (rawQuery == null || rawQuery.isBlank()) {
            return values;
        }

        for (String pair : rawQuery.split("&")) {
            if (pair.isBlank()) {
                continue;
            }

            String[] segments = pair.split("=", 2);
            String key = decode(segments[0]);
            String value = segments.length > 1 ? decode(segments[1]) : "";
            values.put(key, value);
        }
        return values;
    }

    private String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }
}
