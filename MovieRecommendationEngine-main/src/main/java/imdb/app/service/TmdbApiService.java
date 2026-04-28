package imdb.app.service;

import imdb.app.model.Movie;
import imdb.app.model.TmdbMovieResponse;
import imdb.app.model.TmdbMovieResponse.TmdbGenre;
import imdb.app.model.TmdbMovieResponse.TmdbGenreList;
import imdb.app.model.TmdbMovieResponse.TmdbMovie;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class TmdbApiService {

    private static final Logger log = LoggerFactory.getLogger(TmdbApiService.class);

    private final String apiKey;
    private final String baseUrl;
    private final RestTemplate restTemplate;
    private Map<Integer, String> genreMap;

    public TmdbApiService(
            @Value("${tmdb.api.key}") String apiKey,
            @Value("${tmdb.api.base-url}") String baseUrl
    ) {
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
        this.restTemplate = new RestTemplate();
        this.genreMap = new HashMap<>();
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    public List<Movie> discoverTopRatedMovies(int startId) {
        if (!isConfigured()) {
            log.warn("TMDB API key not configured, skipping API fetch");
            return Collections.emptyList();
        }

        try {
            loadGenreMap();
            List<Movie> movies = new ArrayList<>();
            int idCounter = startId;

            // 1. Fetch global top movies (reduce initial load to 1 page)
            idCounter = fetchPages(movies, idCounter, 1000, "", 1);

            // 2. Fetch top Indian movies explicitly (reduce initial load to 1 page)
            idCounter = fetchPages(movies, idCounter, 300, "&with_original_language=hi", 1); // Hindi
            idCounter = fetchPages(movies, idCounter, 200, "&with_original_language=ta", 1); // Tamil
            idCounter = fetchPages(movies, idCounter, 200, "&with_original_language=te", 1); // Telugu
            idCounter = fetchPages(movies, idCounter, 100, "&with_original_language=ml", 1); // Malayalam
            idCounter = fetchPages(movies, idCounter, 100, "&with_original_language=kn", 1); // Kannada
            idCounter = fetchPages(movies, idCounter, 50, "&with_original_language=bn", 1);  // Bengali

            log.info("Fetched {} movies from TMDB API", movies.size());
            return movies;
        } catch (Exception e) {
            log.error("Failed to fetch movies from TMDB: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    public List<Movie> fetchMoviesByIndustry(String industry, int page, int startId) {
        if (!isConfigured()) return Collections.emptyList();
        loadGenreMap();
        List<Movie> movies = new ArrayList<>();
        
        if (industry == null || industry.isBlank() || industry.equalsIgnoreCase("world cinema")) {
            fetchSinglePage(movies, startId, 1000, "", page);
        } else if (industry.equalsIgnoreCase("indian")) {
            // Distribute Indian cinema across its top languages for this specific page
            int idCounter = startId;
            idCounter = fetchSinglePage(movies, idCounter, 300, "&with_original_language=hi", page);
            idCounter = fetchSinglePage(movies, idCounter, 200, "&with_original_language=ta", page);
            idCounter = fetchSinglePage(movies, idCounter, 200, "&with_original_language=te", page);
            idCounter = fetchSinglePage(movies, idCounter, 100, "&with_original_language=ml", page);
            idCounter = fetchSinglePage(movies, idCounter, 100, "&with_original_language=kn", page);
            idCounter = fetchSinglePage(movies, idCounter, 50, "&with_original_language=bn", page);
        } else if (industry.equalsIgnoreCase("hollywood")) {
            fetchSinglePage(movies, startId, 1000, "&with_original_language=en", page);
        }
        
        return movies;
    }

    private int fetchPages(List<Movie> movies, int idCounter, int minVoteCount, String extraParams, int totalPages) {
        for (int page = 1; page <= totalPages; page++) {
            String url = baseUrl + "/discover/movie?api_key=" + apiKey
                    + "&sort_by=vote_average.desc&vote_count.gte=" + minVoteCount + "&page=" + page
                    + extraParams;

            try {
                TmdbMovieResponse response = restTemplate.getForObject(url, TmdbMovieResponse.class);
                if (response != null && response.getResults() != null) {
                    for (TmdbMovie tmdbMovie : response.getResults()) {
                        // Avoid duplicates if the same movie comes up in global and language-specific queries
                        boolean exists = movies.stream().anyMatch(m -> m.title().equals(tmdbMovie.getTitle()));
                        if (!exists) {
                            Movie movie = mapToMovie(tmdbMovie, idCounter++);
                            if (movie != null) {
                                movies.add(movie);
                            }
                        }
                    }
                }
            } catch (Exception e) {
                log.error("Failed to fetch TMDB page {}: {}", page, e.getMessage());
            }
        }
        return idCounter;
    }

    private int fetchSinglePage(List<Movie> movies, int idCounter, int minVoteCount, String extraParams, int page) {
        String url = baseUrl + "/discover/movie?api_key=" + apiKey
                + "&sort_by=vote_average.desc&vote_count.gte=" + minVoteCount + "&page=" + page
                + extraParams;

        try {
            TmdbMovieResponse response = restTemplate.getForObject(url, TmdbMovieResponse.class);
            if (response != null && response.getResults() != null) {
                for (TmdbMovie tmdbMovie : response.getResults()) {
                    boolean exists = movies.stream().anyMatch(m -> m.title().equals(tmdbMovie.getTitle()));
                    if (!exists) {
                        Movie movie = mapToMovie(tmdbMovie, idCounter++);
                        if (movie != null) movies.add(movie);
                    }
                }
            }
        } catch (Exception e) {
            log.error("Failed to fetch TMDB single page {}: {}", page, e.getMessage());
        }
        return idCounter;
    }

    private void loadGenreMap() {
        if (!genreMap.isEmpty()) {
            return;
        }

        try {
            String url = baseUrl + "/genre/movie/list?api_key=" + apiKey;
            TmdbGenreList genreList = restTemplate.getForObject(url, TmdbGenreList.class);
            if (genreList != null && genreList.getGenres() != null) {
                for (TmdbGenre genre : genreList.getGenres()) {
                    genreMap.put(genre.getId(), genre.getName());
                }
            }
        } catch (Exception e) {
            log.error("Failed to load TMDB genre list: {}", e.getMessage());
        }
    }

    private Movie mapToMovie(TmdbMovie tmdb, int id) {
        if (tmdb.getTitle() == null || tmdb.getTitle().isBlank()) {
            return null;
        }

        int year = 0;
        if (tmdb.getReleaseDate() != null && tmdb.getReleaseDate().length() >= 4) {
            try {
                year = Integer.parseInt(tmdb.getReleaseDate().substring(0, 4));
            } catch (NumberFormatException ignored) {
            }
        }

        List<String> genres = new ArrayList<>();
        if (tmdb.getGenreIds() != null) {
            for (int genreId : tmdb.getGenreIds()) {
                String genreName = genreMap.get(genreId);
                if (genreName != null) {
                    genres.add(genreName);
                }
            }
        }

        String language = mapLanguage(tmdb.getOriginalLanguage());
        String industry = resolveIndustry(tmdb.getOriginalLanguage());
        String posterUrl = tmdb.getPosterPath() != null
                ? "https://image.tmdb.org/t/p/w500" + tmdb.getPosterPath()
                : null;

        return new Movie(
                id,
                tmdb.getTitle(),
                year,
                genres.isEmpty() ? List.of("Drama") : genres,
                industry,
                Math.round(tmdb.getVoteAverage() * 10.0) / 10.0,
                tmdb.getVoteCount(),
                0,
                "",
                language,
                tmdb.getOverview() != null ? tmdb.getOverview() : "",
                posterUrl
        );
    }

    private String mapLanguage(String isoCode) {
        if (isoCode == null) return "Unknown";
        return switch (isoCode) {
            case "en" -> "English";
            case "hi" -> "Hindi";
            case "ta" -> "Tamil";
            case "te" -> "Telugu";
            case "ml" -> "Malayalam";
            case "bn" -> "Bengali";
            case "kn" -> "Kannada";
            case "as" -> "Assamese";
            case "ko" -> "Korean";
            case "ja" -> "Japanese";
            case "zh" -> "Mandarin";
            case "es" -> "Spanish";
            case "fr" -> "French";
            case "de" -> "German";
            case "it" -> "Italian";
            case "pt" -> "Portuguese";
            case "da" -> "Danish";
            case "sv" -> "Swedish";
            case "no" -> "Norwegian";
            case "fa" -> "Persian";
            case "th" -> "Thai";
            case "tr" -> "Turkish";
            case "ru" -> "Russian";
            case "pl" -> "Polish";
            case "ar" -> "Arabic";
            default -> isoCode.toUpperCase();
        };
    }

    private String resolveIndustry(String isoCode) {
        if (isoCode == null) return "World Cinema";
        return switch (isoCode) {
            case "en" -> "Hollywood";
            case "hi", "ta", "te", "ml", "bn", "kn", "as", "mr", "pa", "gu" -> "Indian";
            default -> "World Cinema";
        };
    }

    public String searchPosterUrl(String title, int year) {
        if (!isConfigured()) {
            return null;
        }
        try {
            String encodedTitle = java.net.URLEncoder.encode(title, java.nio.charset.StandardCharsets.UTF_8);
            String url = baseUrl + "/search/movie?api_key=" + apiKey
                    + "&query=" + encodedTitle + "&year=" + year;
            TmdbMovieResponse response = restTemplate.getForObject(url, TmdbMovieResponse.class);
            if (response != null && response.getResults() != null && !response.getResults().isEmpty()) {
                String posterPath = response.getResults().get(0).getPosterPath();
                if (posterPath != null) {
                    return "https://image.tmdb.org/t/p/w500" + posterPath;
                }
            }
        } catch (Exception e) {
            log.debug("Could not find poster for '{}': {}", title, e.getMessage());
        }
        return null;
    }
}
