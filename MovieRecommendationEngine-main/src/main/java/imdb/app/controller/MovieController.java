package imdb.app.controller;

import imdb.app.model.Movie;
import imdb.app.model.RecommendationResult;
import imdb.app.repository.MovieRepository;
import imdb.app.service.AnalyticsService;
import imdb.app.service.GeminiService;
import imdb.app.service.RecommendationService;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MovieController {

    private final MovieRepository movieRepository;
    private final RecommendationService recommendationService;
    private final AnalyticsService analyticsService;
    private final GeminiService geminiService;

    public MovieController(
            MovieRepository movieRepository,
            RecommendationService recommendationService,
            AnalyticsService analyticsService,
            GeminiService geminiService
    ) {
        this.movieRepository = movieRepository;
        this.recommendationService = recommendationService;
        this.analyticsService = analyticsService;
        this.geminiService = geminiService;
    }

    @GetMapping("/movies")
    public Map<String, Object> getMovies(
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) String industry
    ) {
        List<Movie> movies = movieRepository.search(genre, industry);
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("movies", movies);
        response.put("count", movies.size());
        return response;
    }

    @GetMapping("/movies/fetch-more")
    public Map<String, Object> fetchMoreMovies(
            @RequestParam(required = false) String industry
    ) {
        int addedCount = movieRepository.fetchMoreFromTmdb(industry);
        return Map.of("added", addedCount);
    }

    @GetMapping("/genres")
    public Map<String, Object> getGenres() {
        return Map.of("genres", movieRepository.findAllGenres());
    }

    @GetMapping("/recommendations")
    public Map<String, Object> getRecommendations(
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) String industry,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        Map<String, Object> result = recommendationService.recommend(genre, industry, page, size);

        @SuppressWarnings("unchecked")
        List<RecommendationResult> recommendations = (List<RecommendationResult>) result.get("recommendations");

        List<Map<String, Object>> response = recommendations.stream()
                .map(this::recommendationToMap)
                .toList();

        Map<String, Object> finalResult = new LinkedHashMap<>();
        finalResult.put("recommendations", response);
        finalResult.put("count", response.size());
        finalResult.put("currentPage", result.get("currentPage"));
        finalResult.put("totalPages", result.get("totalPages"));
        finalResult.put("totalResults", result.get("totalResults"));
        finalResult.put("pageSize", result.get("pageSize"));
        return finalResult;
    }

    @GetMapping("/analytics")
    public Map<String, Object> getAnalytics() {
        return analyticsService.buildDashboard();
    }

    @PostMapping("/ai-recommend")
    public Map<String, Object> aiRecommend(@RequestBody AiRequest request) {
        String query = request.query() != null ? request.query().trim() : "";
        Map<String, Object> response = new LinkedHashMap<>();

        if (query.isEmpty()) {
            response.put("recommendations", List.of());
            response.put("count", 0);
            response.put("error", "Please describe what kind of movie you're looking for.");
            return response;
        }

        List<Map<String, Object>> recommendations = geminiService.recommend(query);
        response.put("recommendations", recommendations);
        response.put("count", recommendations.size());
        response.put("query", query);
        return response;
    }

    private Map<String, Object> recommendationToMap(RecommendationResult result) {
        Map<String, Object> item = new LinkedHashMap<>();
        Movie movie = result.movie();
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
        item.put("posterPath", movie.posterPath());
        item.put("score", Math.round(result.score() * 10.0) / 10.0);
        item.put("reason", result.reason());
        return item;
    }

    public record AiRequest(String query) {}
}
