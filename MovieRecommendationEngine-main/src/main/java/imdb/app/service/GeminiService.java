package imdb.app.service;

import imdb.app.model.Movie;
import imdb.app.repository.MovieRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class GeminiService {

    private static final Logger log = LoggerFactory.getLogger(GeminiService.class);

    private final String apiKey;
    private final String model;
    private final MovieRepository movieRepository;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public GeminiService(
            @Value("${gemini.api.key}") String apiKey,
            @Value("${gemini.api.model}") String model,
            MovieRepository movieRepository
    ) {
        this.apiKey = apiKey;
        this.model = model;
        this.movieRepository = movieRepository;
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    /**
     * Sends the user's natural language query to Gemini along with our movie catalog.
     * Gemini picks the best matches and writes personalized reasons.
     * Returns a list of maps, each containing movie data + AI-generated reason.
     */
    public List<Map<String, Object>> recommend(String userQuery) {
        if (!isConfigured()) {
            log.warn("Gemini API key not configured");
            return List.of();
        }

        List<Movie> allMovies = movieRepository.findAll();

        // Build a compact catalog string for the prompt
        String catalog = allMovies.stream()
                .map(m -> String.format(
                        "ID:%d | %s (%d) | %s | %s | %.1f★ | %s | %s",
                        m.id(), m.title(), m.year(),
                        String.join(",", m.genres()),
                        m.industry(), m.rating(), m.language(),
                        m.description() != null ? m.description() : ""
                ))
                .collect(Collectors.joining("\n"));

        String prompt = buildPrompt(userQuery, catalog);

        try {
            String responseJson = callGemini(prompt);
            return parseGeminiResponse(responseJson, allMovies);
        } catch (Exception e) {
            log.error("Gemini API call failed: {}", e.getMessage(), e);
            return List.of();
        }
    }

    private String buildPrompt(String userQuery, String catalog) {
        return """
                You are an expert movie recommendation AI. A user is looking for movie suggestions.
                
                USER'S REQUEST: "%s"
                
                Below is our movie catalog. Each line is:
                ID:number | Title (Year) | Genres | Industry | Rating★ | Language | Description
                
                --- CATALOG START ---
                %s
                --- CATALOG END ---
                
                INSTRUCTIONS:
                1. Pick the 6 best movies from the catalog that match the user's request.
                2. For each picked movie, write a short, engaging, personalized reason (2-3 sentences) explaining why this movie is perfect for what they asked. Be conversational and enthusiastic — like a film-lover friend giving advice.
                3. Respond ONLY with a valid JSON array. No markdown, no code fences, no extra text.
                4. Each element must have exactly these fields:
                   - "id": the movie ID number from the catalog
                   - "reason": your personalized recommendation pitch
                
                Example response format:
                [{"id": 10, "reason": "This is exactly the kind of film that..."}, {"id": 5, "reason": "If you love..."}]
                
                Respond with ONLY the JSON array:
                """.formatted(userQuery, catalog);
    }

    private String callGemini(String prompt) throws Exception {
        String url = String.format(
                "https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent?key=%s",
                model, apiKey
        );

        // Build the request body
        Map<String, Object> textPart = Map.of("text", prompt);
        Map<String, Object> content = Map.of("parts", List.of(textPart));
        Map<String, Object> generationConfig = Map.of(
                "temperature", 0.7,
                "maxOutputTokens", 2048,
                "responseMimeType", "application/json"
        );
        Map<String, Object> requestBody = Map.of(
                "contents", List.of(content),
                "generationConfig", generationConfig
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);

        try {
            String response = restTemplate.postForObject(url, request, String.class);
            log.debug("Gemini raw response: {}", response);

            // Extract the text content from Gemini's response structure
            JsonNode root = objectMapper.readTree(response);
            JsonNode candidates = root.path("candidates");
            if (candidates.isArray() && !candidates.isEmpty()) {
                JsonNode parts = candidates.get(0).path("content").path("parts");
                if (parts.isArray() && !parts.isEmpty()) {
                    return parts.get(0).path("text").asText();
                }
            }

            throw new RuntimeException("Unexpected Gemini response structure: " + response);
        } catch (org.springframework.web.client.HttpClientErrorException e) {
            log.error("Gemini API HTTP Error: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw e;
        }
    }

    private List<Map<String, Object>> parseGeminiResponse(String jsonText, List<Movie> allMovies) {
        List<Map<String, Object>> results = new ArrayList<>();

        try {
            // Clean up any markdown code fences Gemini might add despite instructions
            String cleaned = jsonText.trim();
            if (cleaned.startsWith("```")) {
                cleaned = cleaned.replaceAll("^```[a-zA-Z]*\\n?", "").replaceAll("```$", "").trim();
            }

            JsonNode array = objectMapper.readTree(cleaned);
            if (!array.isArray()) {
                log.warn("Gemini response is not a JSON array: {}", cleaned);
                return results;
            }

            for (JsonNode item : array) {
                int movieId = item.path("id").asInt(-1);
                String reason = item.path("reason").asText("");

                // Find the movie in our catalog
                Movie movie = allMovies.stream()
                        .filter(m -> m.id() == movieId)
                        .findFirst()
                        .orElse(null);

                if (movie != null) {
                    Map<String, Object> entry = new LinkedHashMap<>();
                    entry.put("id", movie.id());
                    entry.put("title", movie.title());
                    entry.put("year", movie.year());
                    entry.put("genres", movie.genres());
                    entry.put("industry", movie.industry());
                    entry.put("rating", movie.rating());
                    entry.put("votes", movie.votes());
                    entry.put("runtimeMinutes", movie.runtimeMinutes());
                    entry.put("director", movie.director());
                    entry.put("language", movie.language());
                    entry.put("description", movie.description());
                    entry.put("posterPath", movie.posterPath());
                    entry.put("reason", reason);
                    entry.put("aiPowered", true);
                    results.add(entry);
                }
            }
        } catch (Exception e) {
            log.error("Failed to parse Gemini response: {}", e.getMessage());
            log.debug("Raw Gemini text: {}", jsonText);
        }

        return results;
    }
}
