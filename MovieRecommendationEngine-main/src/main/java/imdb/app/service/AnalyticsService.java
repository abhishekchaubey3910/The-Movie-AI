package imdb.app.service;

import imdb.app.model.Movie;
import imdb.app.repository.MovieRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
public class AnalyticsService {
    private final MovieRepository movieRepository;

    public AnalyticsService(MovieRepository movieRepository) {
        this.movieRepository = movieRepository;
    }

    public Map<String, Object> buildDashboard() {
        List<Movie> movies = movieRepository.findAll();
        Map<String, Object> analytics = new LinkedHashMap<>();

        analytics.put("totalMovies", movies.size());
        analytics.put("averageRating", round(movies.stream().mapToDouble(Movie::rating).average().orElse(0)));
        analytics.put("averageRuntime", round(movies.stream().mapToInt(Movie::runtimeMinutes).average().orElse(0)));
        analytics.put("topGenres", topGenres(movies));
        analytics.put("decadeDistribution", decadeDistribution(movies));
        analytics.put("ratingBuckets", ratingBuckets(movies));
        analytics.put("topRatedMovies", movies.stream()
                .sorted(Comparator.comparingDouble(Movie::rating).reversed())
                .limit(5)
                .map(this::movieSummary)
                .collect(Collectors.toList()));

        return analytics;
    }

    private List<Map<String, Object>> topGenres(List<Movie> movies) {
        Map<String, Long> counts = movies.stream()
                .flatMap(movie -> movie.genres().stream())
                .collect(Collectors.groupingBy(genre -> genre, TreeMap::new, Collectors.counting()));

        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(entry -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("label", entry.getKey());
                    item.put("value", entry.getValue());
                    return item;
                })
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private List<Map<String, Object>> decadeDistribution(List<Movie> movies) {
        Map<Integer, Long> counts = movies.stream()
                .collect(Collectors.groupingBy(movie -> (movie.year() / 10) * 10, TreeMap::new, Collectors.counting()));

        return counts.entrySet().stream()
                .map(entry -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("label", entry.getKey() + "s");
                    item.put("value", entry.getValue());
                    return item;
                })
                .collect(Collectors.toList());
    }

    private List<Map<String, Object>> ratingBuckets(List<Movie> movies) {
        Map<String, Long> buckets = new LinkedHashMap<>();
        buckets.put("9.0+", 0L);
        buckets.put("8.5-8.9", 0L);
        buckets.put("8.0-8.4", 0L);
        buckets.put("Below 8.0", 0L);

        for (Movie movie : movies) {
            if (movie.rating() >= 9.0) {
                buckets.put("9.0+", buckets.get("9.0+") + 1);
            } else if (movie.rating() >= 8.5) {
                buckets.put("8.5-8.9", buckets.get("8.5-8.9") + 1);
            } else if (movie.rating() >= 8.0) {
                buckets.put("8.0-8.4", buckets.get("8.0-8.4") + 1);
            } else {
                buckets.put("Below 8.0", buckets.get("Below 8.0") + 1);
            }
        }

        return buckets.entrySet().stream()
                .map(entry -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("label", entry.getKey());
                    item.put("value", entry.getValue());
                    return item;
                })
                .collect(Collectors.toList());
    }

    private Map<String, Object> movieSummary(Movie movie) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("title", movie.title());
        item.put("year", movie.year());
        item.put("industry", movie.industry());
        item.put("rating", movie.rating());
        item.put("genres", movie.genres());
        return item;
    }

    private double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
