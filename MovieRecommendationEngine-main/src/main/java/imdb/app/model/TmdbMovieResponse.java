package imdb.app.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class TmdbMovieResponse {

    private int page;
    private List<TmdbMovie> results;

    @JsonProperty("total_results")
    private int totalResults;

    @JsonProperty("total_pages")
    private int totalPages;

    public int getPage() { return page; }
    public void setPage(int page) { this.page = page; }

    public List<TmdbMovie> getResults() { return results; }
    public void setResults(List<TmdbMovie> results) { this.results = results; }

    public int getTotalResults() { return totalResults; }
    public void setTotalResults(int totalResults) { this.totalResults = totalResults; }

    public int getTotalPages() { return totalPages; }
    public void setTotalPages(int totalPages) { this.totalPages = totalPages; }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TmdbMovie {
        private int id;
        private String title;

        @JsonProperty("original_title")
        private String originalTitle;

        @JsonProperty("release_date")
        private String releaseDate;

        @JsonProperty("vote_average")
        private double voteAverage;

        @JsonProperty("vote_count")
        private long voteCount;

        private String overview;

        @JsonProperty("genre_ids")
        private List<Integer> genreIds;

        @JsonProperty("original_language")
        private String originalLanguage;

        @JsonProperty("poster_path")
        private String posterPath;

        public int getId() { return id; }
        public void setId(int id) { this.id = id; }

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getOriginalTitle() { return originalTitle; }
        public void setOriginalTitle(String originalTitle) { this.originalTitle = originalTitle; }

        public String getReleaseDate() { return releaseDate; }
        public void setReleaseDate(String releaseDate) { this.releaseDate = releaseDate; }

        public double getVoteAverage() { return voteAverage; }
        public void setVoteAverage(double voteAverage) { this.voteAverage = voteAverage; }

        public long getVoteCount() { return voteCount; }
        public void setVoteCount(long voteCount) { this.voteCount = voteCount; }

        public String getOverview() { return overview; }
        public void setOverview(String overview) { this.overview = overview; }

        public List<Integer> getGenreIds() { return genreIds; }
        public void setGenreIds(List<Integer> genreIds) { this.genreIds = genreIds; }

        public String getOriginalLanguage() { return originalLanguage; }
        public void setOriginalLanguage(String originalLanguage) { this.originalLanguage = originalLanguage; }

        public String getPosterPath() { return posterPath; }
        public void setPosterPath(String posterPath) { this.posterPath = posterPath; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TmdbGenreList {
        private List<TmdbGenre> genres;

        public List<TmdbGenre> getGenres() { return genres; }
        public void setGenres(List<TmdbGenre> genres) { this.genres = genres; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TmdbGenre {
        private int id;
        private String name;

        public int getId() { return id; }
        public void setId(int id) { this.id = id; }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
    }
}
