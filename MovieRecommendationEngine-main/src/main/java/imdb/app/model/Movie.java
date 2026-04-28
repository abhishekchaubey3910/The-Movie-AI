package imdb.app.model;

import java.util.List;

public record Movie(
        int id,
        String title,
        int year,
        List<String> genres,
        String industry,
        double rating,
        long votes,
        int runtimeMinutes,
        String director,
        String language,
        String description,
        String posterPath
) {
    public Movie(int id, String title, int year, List<String> genres, String industry,
                 double rating, long votes, int runtimeMinutes, String director,
                 String language, String description) {
        this(id, title, year, genres, industry, rating, votes, runtimeMinutes,
             director, language, description, null);
    }
}
