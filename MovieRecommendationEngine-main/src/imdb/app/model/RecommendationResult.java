package imdb.app.model;

public record RecommendationResult(
        Movie movie,
        double score,
        String reason
) {
}

