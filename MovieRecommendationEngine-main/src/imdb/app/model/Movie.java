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
        String description
) {
}
