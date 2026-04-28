package imdb.app.service;

import imdb.app.model.Movie;
import imdb.app.model.RecommendationResult;
import imdb.app.repository.MovieRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class RecommendationService {
    private final MovieRepository movieRepository;

    public RecommendationService(MovieRepository movieRepository) {
        this.movieRepository = movieRepository;
    }

    public Map<String, Object> recommend(String preferredGenre, String preferredIndustry, int page, int size) {
        String normalizedGenre = preferredGenre == null ? "" : preferredGenre.trim().toLowerCase(Locale.ROOT);
        String normalizedIndustry = preferredIndustry == null ? "" : preferredIndustry.trim();
        List<Movie> candidates = movieRepository.search(preferredGenre, preferredIndustry);
        List<RecommendationResult> all = new ArrayList<>();

        for (Movie movie : candidates) {
            double score = calculateScore(movie, normalizedGenre, normalizedIndustry);
            all.add(new RecommendationResult(movie, score, buildReason(movie, preferredGenre, preferredIndustry)));
        }

        all.sort(Comparator.comparingDouble(RecommendationResult::score).reversed());

        int totalResults = all.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) totalResults / size));
        page = Math.max(1, Math.min(page, totalPages));
        int fromIndex = (page - 1) * size;
        int toIndex = Math.min(fromIndex + size, totalResults);

        List<RecommendationResult> pageResults = fromIndex < totalResults
                ? all.subList(fromIndex, toIndex)
                : List.of();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("recommendations", pageResults);
        result.put("currentPage", page);
        result.put("totalPages", totalPages);
        result.put("totalResults", totalResults);
        result.put("pageSize", size);
        return result;
    }

    private double calculateScore(Movie movie, String preferredGenre, String preferredIndustry) {
        double score = movie.rating() * 10;
        score += Math.min(movie.votes() / 175000.0, 14);

        if (!preferredGenre.isBlank()) {
            score += 10;
        }

        if (!preferredIndustry.isBlank() && !preferredIndustry.equalsIgnoreCase("World Cinema")) {
            score += 6;
        }

        return score;
    }

    private String buildReason(Movie movie, String preferredGenre, String preferredIndustry) {
        List<String> reasons = new ArrayList<>();

        if (preferredGenre != null && !preferredGenre.isBlank()) {
            reasons.add("fits your " + preferredGenre + " preference");
        }

        if (preferredIndustry != null && preferredIndustry.equalsIgnoreCase("Indian")) {
            reasons.add("comes from Indian cinema in " + movie.language());
        } else if (preferredIndustry != null && preferredIndustry.equalsIgnoreCase("Hollywood")) {
            reasons.add("is a strong Hollywood pick");
        } else {
            reasons.add("stands out across the broader world cinema catalog");
        }

        if (movie.rating() >= 8.5) {
            reasons.add("has a standout rating");
        }

        return String.join(" and ", reasons);
    }
}
