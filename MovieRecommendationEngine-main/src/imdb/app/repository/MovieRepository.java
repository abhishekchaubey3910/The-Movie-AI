package imdb.app.repository;

import imdb.app.model.Movie;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

public class MovieRepository {
    private final List<Movie> movies;

    public MovieRepository() {
        this.movies = buildMovies();
    }

    public List<Movie> findAll() {
        return new ArrayList<>(movies);
    }

    public Optional<Movie> findById(int id) {
        return movies.stream().filter(movie -> movie.id() == id).findFirst();
    }

    public List<Movie> search(String genre, String industry) {
        String normalizedGenre = genre == null ? "" : genre.trim().toLowerCase(Locale.ROOT);
        String normalizedIndustry = industry == null ? "" : industry.trim().toLowerCase(Locale.ROOT);

        return movies.stream()
                .filter(movie -> normalizedGenre.isBlank() || hasGenre(movie, normalizedGenre))
                .filter(movie -> matchesIndustry(movie, normalizedIndustry))
                .sorted(Comparator.comparingDouble(Movie::rating).reversed()
                        .thenComparing(Comparator.comparingLong(Movie::votes).reversed()))
                .collect(Collectors.toList());
    }

    public List<String> findAllGenres() {
        return movies.stream()
                .flatMap(movie -> movie.genres().stream())
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    private boolean hasGenre(Movie movie, String genre) {
        return movie.genres().stream().anyMatch(value -> value.equalsIgnoreCase(genre));
    }

    private boolean matchesIndustry(Movie movie, String industry) {
        if (industry.isBlank() || industry.equals("world cinema")) {
            return true;
        }
        return movie.industry().equalsIgnoreCase(industry);
    }

    private List<Movie> buildMovies() {
        List<Movie> movieList = new ArrayList<>();
        movieList.add(new Movie(1, "Drishyam", 2013, List.of("Crime", "Drama", "Thriller"), "Indian", 8.2, 93000, 160, "Jeethu Joseph", "Malayalam", "A cable operator protects his family with nerve and precision after a terrible accident."));
        movieList.add(new Movie(2, "3 Idiots", 2009, List.of("Comedy", "Drama"), "Indian", 8.4, 430000, 170, "Rajkumar Hirani", "Hindi", "Three engineering students question a rigid education system and redefine success."));
        movieList.add(new Movie(3, "Super Deluxe", 2019, List.of("Crime", "Drama", "Thriller"), "Indian", 8.2, 62000, 176, "Thiagarajan Kumararaja", "Tamil", "Interlocking lives collide across one unpredictable day of secrets, shame, and survival."));
        movieList.add(new Movie(4, "Eega", 2012, List.of("Action", "Comedy", "Fantasy"), "Indian", 7.7, 29000, 145, "S. S. Rajamouli", "Telugu", "A murdered man returns as a housefly to take revenge on the businessman who killed him."));
        movieList.add(new Movie(5, "Nayak", 1966, List.of("Drama"), "Indian", 8.3, 19000, 120, "Satyajit Ray", "Bengali", "A film star reflects on fame, vanity, and regret during a train journey."));
        movieList.add(new Movie(6, "Village Rockstars", 2017, List.of("Drama"), "Indian", 7.4, 6000, 87, "Rima Das", "Assamese", "A village girl dreams of owning a guitar and starting a band despite harsh realities."));
        movieList.add(new Movie(7, "Kantara", 2022, List.of("Action", "Adventure", "Drama"), "Indian", 8.2, 105000, 148, "Rishab Shetty", "Kannada", "A forest community battles power, tradition, and belief in a tense rural conflict."));
        movieList.add(new Movie(8, "The Shawshank Redemption", 1994, List.of("Drama"), "Hollywood", 9.3, 2900000, 142, "Frank Darabont", "English", "A banker forms an enduring friendship while finding purpose behind prison walls."));
        movieList.add(new Movie(9, "The Dark Knight", 2008, List.of("Action", "Crime", "Drama"), "Hollywood", 9.0, 2900000, 152, "Christopher Nolan", "English", "Batman faces a ruthless criminal mastermind who turns Gotham into chaos."));
        movieList.add(new Movie(10, "Inception", 2010, List.of("Action", "Adventure", "Sci-Fi"), "Hollywood", 8.8, 2600000, 148, "Christopher Nolan", "English", "A specialist in dream infiltration attempts one final impossible mission."));
        movieList.add(new Movie(11, "Interstellar", 2014, List.of("Adventure", "Drama", "Sci-Fi"), "Hollywood", 8.7, 2200000, 169, "Christopher Nolan", "English", "Explorers travel through a wormhole in search of humanity's future."));
        movieList.add(new Movie(12, "Whiplash", 2014, List.of("Drama", "Music"), "Hollywood", 8.5, 1000000, 106, "Damien Chazelle", "English", "An ambitious drummer is pushed to the limit by a demanding instructor."));
        movieList.add(new Movie(13, "Coco", 2017, List.of("Animation", "Adventure", "Family"), "Hollywood", 8.4, 650000, 105, "Lee Unkrich", "English", "A boy crosses into the Land of the Dead to unlock his family's story."));
        movieList.add(new Movie(14, "Dune", 2021, List.of("Action", "Adventure", "Drama"), "Hollywood", 8.0, 900000, 155, "Denis Villeneuve", "English", "A gifted young noble must survive a dangerous struggle over a desert planet."));
        movieList.add(new Movie(15, "Parasite", 2019, List.of("Drama", "Thriller"), "World Cinema", 8.5, 1000000, 132, "Bong Joon Ho", "Korean", "A poor family slowly enters the household of a wealthy family with unexpected consequences."));
        movieList.add(new Movie(16, "Spirited Away", 2001, List.of("Animation", "Adventure", "Family"), "World Cinema", 8.6, 900000, 125, "Hayao Miyazaki", "Japanese", "A young girl enters a magical world to save her parents and herself."));
        movieList.add(new Movie(17, "Amelie", 2001, List.of("Comedy", "Romance"), "World Cinema", 8.3, 800000, 122, "Jean-Pierre Jeunet", "French", "A shy Parisian woman quietly transforms the lives of people around her."));
        movieList.add(new Movie(18, "City of God", 2002, List.of("Crime", "Drama"), "World Cinema", 8.6, 820000, 130, "Fernando Meirelles", "Portuguese", "Two boys take different paths as violence escalates in a Rio de Janeiro neighborhood."));
        movieList.add(new Movie(19, "Pan's Labyrinth", 2006, List.of("Drama", "Fantasy", "War"), "World Cinema", 8.2, 700000, 118, "Guillermo del Toro", "Spanish", "A young girl escapes into a dark fantasy world during postwar repression."));
        movieList.add(new Movie(20, "Crouching Tiger, Hidden Dragon", 2000, List.of("Action", "Adventure", "Drama"), "World Cinema", 7.9, 300000, 120, "Ang Lee", "Mandarin", "A stolen sword draws warriors into a graceful story of honor, desire, and destiny."));
        movieList.add(new Movie(21, "The Intouchables", 2011, List.of("Biography", "Comedy", "Drama"), "World Cinema", 8.5, 950000, 112, "Olivier Nakache and Eric Toledano", "French", "An unlikely friendship changes the lives of an aristocrat and his caregiver."));
        return movieList;
    }
}
