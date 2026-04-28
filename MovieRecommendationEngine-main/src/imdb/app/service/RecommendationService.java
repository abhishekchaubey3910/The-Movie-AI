package imdb.app.service;

import imdb.app.model.Movie;
import imdb.app.model.RecommendationResult;
import imdb.app.repository.MovieRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class RecommendationService {
    private final MovieRepository movieRepository;

    public RecommendationService(MovieRepository movieRepository) {
        this.movieRepository = movieRepository;
    }

    public List<RecommendationResult> recommend(String preferredGenre, String preferredIndustry) {
        String normalizedGenre = preferredGenre == null ? "" : preferredGenre.trim().toLowerCase(Locale.ROOT);
        String normalizedIndustry = preferredIndustry == null ? "" : preferredIndustry.trim();
        List<Movie> candidates = movieRepository.search(preferredGenre, preferredIndustry);
        List<RecommendationResult> recommendations = new ArrayList<>();

        for (Movie movie : candidates) {
            double score = calculateScore(movie, normalizedGenre, normalizedIndustry);
            recommendations.add(new RecommendationResult(movie, score, buildReason(movie, preferredGenre, preferredIndustry)));
        }

        recommendations.sort(Comparator.comparingDouble(RecommendationResult::score).reversed());
        return recommendations.stream().limit(8).collect(Collectors.toList());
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
