package imdb.app.repository;

import imdb.app.model.Movie;
import imdb.app.service.TmdbApiService;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class MovieRepository {

    private static final Logger log = LoggerFactory.getLogger(MovieRepository.class);

    private final TmdbApiService tmdbApiService;
    private final List<Movie> movies = new ArrayList<>();
    private final Map<String, Integer> nextTmdbPage = new HashMap<>();

    public MovieRepository(TmdbApiService tmdbApiService) {
        this.tmdbApiService = tmdbApiService;
    }

    @PostConstruct
    public void init() {
        movies.addAll(buildFallbackMovies());
        log.info("Loaded {} fallback movies", movies.size());

        try {
            // Initial fetch of 1 page for World Cinema and Indian
            List<Movie> tmdbMovies = new ArrayList<>();
            tmdbMovies.addAll(tmdbApiService.fetchMoviesByIndustry("world cinema", 1, movies.size() + 1));
            tmdbMovies.addAll(tmdbApiService.fetchMoviesByIndustry("indian", 1, movies.size() + tmdbMovies.size() + 1));

            if (!tmdbMovies.isEmpty()) {
                movies.addAll(tmdbMovies);
                log.info("Added {} movies from TMDB on startup, total: {}", tmdbMovies.size(), movies.size());
            }

            nextTmdbPage.put("world cinema", 2);
            nextTmdbPage.put("indian", 2);

        } catch (Exception e) {
            log.warn("Could not fetch TMDB movies on startup, using fallback data only: {}", e.getMessage());
        }

        enrichFallbackPosters();
    }

    private void enrichFallbackPosters() {
        if (!tmdbApiService.isConfigured()) {
            return;
        }
        log.info("Fetching poster images for fallback movies...");
        int enriched = 0;
        for (int i = 0; i < movies.size(); i++) {
            Movie movie = movies.get(i);
            if (movie.posterPath() == null) {
                String posterUrl = tmdbApiService.searchPosterUrl(movie.title(), movie.year());
                if (posterUrl != null) {
                    movies.set(i, new Movie(
                            movie.id(), movie.title(), movie.year(), movie.genres(),
                            movie.industry(), movie.rating(), movie.votes(),
                            movie.runtimeMinutes(), movie.director(), movie.language(),
                            movie.description(), posterUrl
                    ));
                    enriched++;
                }
            }
        }
        log.info("Enriched {} fallback movies with TMDB poster images", enriched);
    }

    public List<Movie> findAll() {
        return new ArrayList<>(movies);
    }

    public Optional<Movie> findById(int id) {
        return movies.stream().filter(movie -> movie.id() == id).findFirst();
    }

    public synchronized int fetchMoreFromTmdb(String industry) {
        if (!tmdbApiService.isConfigured()) {
            return 0;
        }

        String targetIndustry = (industry == null || industry.isBlank()) ? "world cinema" : industry.trim().toLowerCase(Locale.ROOT);
        // We broadly categorize fetches as either "indian" or "world cinema" unless it's hollywood
        if (!targetIndustry.equals("indian") && !targetIndustry.equals("hollywood")) {
            targetIndustry = "world cinema"; 
        }

        int startId = movies.size() + 1;
        int pageToFetch = nextTmdbPage.getOrDefault(targetIndustry, 2);

        List<Movie> newMovies = tmdbApiService.fetchMoviesByIndustry(targetIndustry, pageToFetch, startId);
        
        int addedCount = 0;
        if (newMovies != null && !newMovies.isEmpty()) {
            for (Movie movie : newMovies) {
                // Ensure no exact title duplicates
                boolean exists = movies.stream().anyMatch(m -> m.title().equalsIgnoreCase(movie.title()));
                if (!exists) {
                    movies.add(movie);
                    addedCount++;
                }
            }
        }
        
        // Always increment the page to fetch next, even if this page returned few results
        nextTmdbPage.put(targetIndustry, pageToFetch + 1);
        
        log.info("Fetched more from TMDB. Industry: '{}', Page: {}, Added: {}", targetIndustry, pageToFetch, addedCount);
        return addedCount;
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

    private List<Movie> buildFallbackMovies() {
        List<Movie> movieList = new ArrayList<>();
        int id = 1;

        // ── Indian Cinema ──────────────────────────────────────────
        movieList.add(new Movie(id++, "Drishyam", 2013, List.of("Crime", "Drama", "Thriller"), "Indian", 8.2, 93000, 160, "Jeethu Joseph", "Malayalam", "A cable operator protects his family with nerve and precision after a terrible accident."));
        movieList.add(new Movie(id++, "3 Idiots", 2009, List.of("Comedy", "Drama"), "Indian", 8.4, 430000, 170, "Rajkumar Hirani", "Hindi", "Three engineering students question a rigid education system and redefine success."));
        movieList.add(new Movie(id++, "Super Deluxe", 2019, List.of("Crime", "Drama", "Thriller"), "Indian", 8.2, 62000, 176, "Thiagarajan Kumararaja", "Tamil", "Interlocking lives collide across one unpredictable day of secrets, shame, and survival."));
        movieList.add(new Movie(id++, "Eega", 2012, List.of("Action", "Comedy", "Fantasy"), "Indian", 7.7, 29000, 145, "S. S. Rajamouli", "Telugu", "A murdered man returns as a housefly to take revenge on the businessman who killed him."));
        movieList.add(new Movie(id++, "Nayak", 1966, List.of("Drama"), "Indian", 8.3, 19000, 120, "Satyajit Ray", "Bengali", "A film star reflects on fame, vanity, and regret during a train journey."));
        movieList.add(new Movie(id++, "Village Rockstars", 2017, List.of("Drama"), "Indian", 7.4, 6000, 87, "Rima Das", "Assamese", "A village girl dreams of owning a guitar and starting a band despite harsh realities."));
        movieList.add(new Movie(id++, "Kantara", 2022, List.of("Action", "Adventure", "Drama"), "Indian", 8.2, 105000, 148, "Rishab Shetty", "Kannada", "A forest community battles power, tradition, and belief in a tense rural conflict."));

        // ── Hollywood ──────────────────────────────────────────────
        movieList.add(new Movie(id++, "The Shawshank Redemption", 1994, List.of("Drama"), "Hollywood", 9.3, 2900000, 142, "Frank Darabont", "English", "A banker forms an enduring friendship while finding purpose behind prison walls."));
        movieList.add(new Movie(id++, "The Dark Knight", 2008, List.of("Action", "Crime", "Drama"), "Hollywood", 9.0, 2900000, 152, "Christopher Nolan", "English", "Batman faces a ruthless criminal mastermind who turns Gotham into chaos."));
        movieList.add(new Movie(id++, "Inception", 2010, List.of("Action", "Adventure", "Sci-Fi"), "Hollywood", 8.8, 2600000, 148, "Christopher Nolan", "English", "A specialist in dream infiltration attempts one final impossible mission."));
        movieList.add(new Movie(id++, "Interstellar", 2014, List.of("Adventure", "Drama", "Sci-Fi"), "Hollywood", 8.7, 2200000, 169, "Christopher Nolan", "English", "Explorers travel through a wormhole in search of humanity's future."));
        movieList.add(new Movie(id++, "Whiplash", 2014, List.of("Drama", "Music"), "Hollywood", 8.5, 1000000, 106, "Damien Chazelle", "English", "An ambitious drummer is pushed to the limit by a demanding instructor."));
        movieList.add(new Movie(id++, "Coco", 2017, List.of("Animation", "Adventure", "Family"), "Hollywood", 8.4, 650000, 105, "Lee Unkrich", "English", "A boy crosses into the Land of the Dead to unlock his family's story."));
        movieList.add(new Movie(id++, "Dune", 2021, List.of("Action", "Adventure", "Drama"), "Hollywood", 8.0, 900000, 155, "Denis Villeneuve", "English", "A gifted young noble must survive a dangerous struggle over a desert planet."));

        // ── World Cinema – Korean ──────────────────────────────────
        movieList.add(new Movie(id++, "Parasite", 2019, List.of("Drama", "Thriller"), "World Cinema", 8.5, 1000000, 132, "Bong Joon Ho", "Korean", "A poor family slowly enters the household of a wealthy family with unexpected consequences."));
        movieList.add(new Movie(id++, "Oldboy", 2003, List.of("Action", "Drama", "Mystery"), "World Cinema", 8.4, 620000, 120, "Park Chan-wook", "Korean", "A man imprisoned for fifteen years embarks on a relentless quest for answers and revenge."));
        movieList.add(new Movie(id++, "Train to Busan", 2016, List.of("Action", "Horror", "Thriller"), "World Cinema", 7.6, 240000, 118, "Yeon Sang-ho", "Korean", "Passengers on a speeding train fight for survival during a sudden zombie outbreak."));
        movieList.add(new Movie(id++, "The Handmaiden", 2016, List.of("Drama", "Romance", "Thriller"), "World Cinema", 8.1, 130000, 168, "Park Chan-wook", "Korean", "A pickpocket hired to swindle an heiress finds herself caught in an intricate web of deception."));
        movieList.add(new Movie(id++, "Memories of Murder", 2003, List.of("Crime", "Drama", "Mystery"), "World Cinema", 8.1, 200000, 132, "Bong Joon Ho", "Korean", "Two detectives investigate a series of brutal unsolved killings in rural South Korea."));
        movieList.add(new Movie(id++, "A Taxi Driver", 2017, List.of("Action", "Drama", "History"), "World Cinema", 7.9, 55000, 137, "Jang Hoon", "Korean", "A taxi driver unknowingly becomes a witness to a historic democratic uprising."));
        movieList.add(new Movie(id++, "Decision to Leave", 2022, List.of("Crime", "Drama", "Romance"), "World Cinema", 7.3, 68000, 138, "Park Chan-wook", "Korean", "A detective becomes obsessed with a mysterious suspect during a murder investigation."));

        // ── World Cinema – Japanese ────────────────────────────────
        movieList.add(new Movie(id++, "Spirited Away", 2001, List.of("Animation", "Adventure", "Family"), "World Cinema", 8.6, 900000, 125, "Hayao Miyazaki", "Japanese", "A young girl enters a magical world to save her parents and herself."));
        movieList.add(new Movie(id++, "Seven Samurai", 1954, List.of("Action", "Drama"), "World Cinema", 8.6, 370000, 207, "Akira Kurosawa", "Japanese", "A village hires seven masterless samurai to protect them from bandits."));
        movieList.add(new Movie(id++, "Rashomon", 1950, List.of("Crime", "Drama", "Mystery"), "World Cinema", 8.2, 180000, 88, "Akira Kurosawa", "Japanese", "A crime is recounted from multiple conflicting perspectives in feudal Japan."));
        movieList.add(new Movie(id++, "Your Name", 2016, List.of("Animation", "Drama", "Fantasy"), "World Cinema", 8.4, 290000, 106, "Makoto Shinkai", "Japanese", "Two teenagers discover they are mysteriously swapping bodies across time and place."));
        movieList.add(new Movie(id++, "Shoplifters", 2018, List.of("Crime", "Drama"), "World Cinema", 8.0, 105000, 121, "Hirokazu Kore-eda", "Japanese", "A family of petty criminals takes in an abused child, hiding a deeper secret."));

        // ── World Cinema – French ──────────────────────────────────
        movieList.add(new Movie(id++, "Amelie", 2001, List.of("Comedy", "Romance"), "World Cinema", 8.3, 800000, 122, "Jean-Pierre Jeunet", "French", "A shy Parisian woman quietly transforms the lives of people around her."));
        movieList.add(new Movie(id++, "The Intouchables", 2011, List.of("Biography", "Comedy", "Drama"), "World Cinema", 8.5, 950000, 112, "Olivier Nakache and Eric Toledano", "French", "An unlikely friendship changes the lives of an aristocrat and his caregiver."));
        movieList.add(new Movie(id++, "Blue Is the Warmest Color", 2013, List.of("Drama", "Romance"), "World Cinema", 7.7, 140000, 180, "Abdellatif Kechiche", "French", "A young woman experiences a transformative and intense first love."));
        movieList.add(new Movie(id++, "A Prophet", 2009, List.of("Crime", "Drama"), "World Cinema", 7.9, 95000, 155, "Jacques Audiard", "French", "A young inmate rises through the brutal hierarchy of the French prison system."));
        movieList.add(new Movie(id++, "Portrait of a Lady on Fire", 2019, List.of("Drama", "Romance"), "World Cinema", 8.1, 120000, 122, "Celine Sciamma", "French", "A painter and her subject develop a forbidden connection on an isolated island."));

        // ── World Cinema – Spanish / Latin American ────────────────
        movieList.add(new Movie(id++, "Pan's Labyrinth", 2006, List.of("Drama", "Fantasy", "War"), "World Cinema", 8.2, 700000, 118, "Guillermo del Toro", "Spanish", "A young girl escapes into a dark fantasy world during postwar repression."));
        movieList.add(new Movie(id++, "The Secret in Their Eyes", 2009, List.of("Crime", "Drama", "Mystery"), "World Cinema", 8.2, 210000, 129, "Juan Jose Campanella", "Spanish", "A retired legal counselor revisits an unsolved murder that has haunted him for decades."));
        movieList.add(new Movie(id++, "Volver", 2006, List.of("Comedy", "Drama"), "World Cinema", 7.6, 110000, 121, "Pedro Almodovar", "Spanish", "A woman confronts family secrets, death, and unexpected revelations in Madrid."));
        movieList.add(new Movie(id++, "Roma", 2018, List.of("Drama"), "World Cinema", 7.7, 180000, 135, "Alfonso Cuaron", "Spanish", "A domestic worker's life becomes intertwined with the turbulence of 1970s Mexico City."));
        movieList.add(new Movie(id++, "Y Tu Mama Tambien", 2001, List.of("Drama", "Romance"), "World Cinema", 7.7, 120000, 106, "Alfonso Cuaron", "Spanish", "Two teenagers and an older woman embark on a road trip that changes them forever."));
        movieList.add(new Movie(id++, "Wild Tales", 2014, List.of("Comedy", "Drama", "Thriller"), "World Cinema", 8.1, 190000, 119, "Damian Szifron", "Spanish", "Six darkly comic tales of revenge, frustration, and unhinged human behavior."));
        movieList.add(new Movie(id++, "The Motorcycle Diaries", 2004, List.of("Adventure", "Biography", "Drama"), "World Cinema", 7.8, 110000, 126, "Walter Salles", "Spanish", "A young Ernesto Guevara's eye-opening motorcycle journey across South America."));

        // ── World Cinema – Brazilian / Portuguese ──────────────────
        movieList.add(new Movie(id++, "City of God", 2002, List.of("Crime", "Drama"), "World Cinema", 8.6, 820000, 130, "Fernando Meirelles", "Portuguese", "Two boys take different paths as violence escalates in a Rio de Janeiro neighborhood."));
        movieList.add(new Movie(id++, "Central Station", 1998, List.of("Drama"), "World Cinema", 8.0, 40000, 110, "Walter Salles", "Portuguese", "A retired teacher reluctantly helps a young boy search for his father across Brazil."));

        // ── World Cinema – German ──────────────────────────────────
        movieList.add(new Movie(id++, "The Lives of Others", 2006, List.of("Drama", "Thriller"), "World Cinema", 8.4, 400000, 137, "Florian Henckel von Donnersmarck", "German", "A surveillance agent in East Berlin grows sympathetic to the artists he is spying on."));
        movieList.add(new Movie(id++, "Das Boot", 1981, List.of("Drama", "War"), "World Cinema", 8.4, 260000, 149, "Wolfgang Petersen", "German", "A German U-boat crew faces the claustrophobic terror and futility of submarine warfare."));
        movieList.add(new Movie(id++, "Good Bye, Lenin!", 2003, List.of("Comedy", "Drama"), "World Cinema", 7.7, 130000, 121, "Wolfgang Becker", "German", "A devoted son recreates East Germany inside their apartment to protect his ailing mother."));

        // ── World Cinema – Italian ─────────────────────────────────
        movieList.add(new Movie(id++, "Cinema Paradiso", 1988, List.of("Drama", "Romance"), "World Cinema", 8.5, 290000, 155, "Giuseppe Tornatore", "Italian", "A filmmaker looks back on his childhood friendship with a cinema projectionist."));
        movieList.add(new Movie(id++, "Life Is Beautiful", 1997, List.of("Comedy", "Drama", "Romance"), "World Cinema", 8.6, 740000, 116, "Roberto Benigni", "Italian", "A father uses humor and imagination to shield his son from the horrors of a concentration camp."));
        movieList.add(new Movie(id++, "Bicycle Thieves", 1948, List.of("Drama"), "World Cinema", 8.3, 180000, 89, "Vittorio De Sica", "Italian", "A desperate father searches postwar Rome for his stolen bicycle, his only means of employment."));

        // ── World Cinema – Scandinavian ────────────────────────────
        movieList.add(new Movie(id++, "The Hunt", 2012, List.of("Drama"), "World Cinema", 8.3, 350000, 115, "Thomas Vinterberg", "Danish", "A kindergarten teacher's life is destroyed after a false accusation from a child."));
        movieList.add(new Movie(id++, "Let the Right One In", 2008, List.of("Drama", "Fantasy", "Horror"), "World Cinema", 7.9, 220000, 114, "Tomas Alfredson", "Swedish", "A bullied boy forms a mysterious bond with a vampire child in a snowy suburb."));
        movieList.add(new Movie(id++, "Another Round", 2020, List.of("Comedy", "Drama"), "World Cinema", 7.7, 180000, 117, "Thomas Vinterberg", "Danish", "Four teachers test a theory that maintaining a constant level of alcohol improves life."));

        // ── World Cinema – Iranian ─────────────────────────────────
        movieList.add(new Movie(id++, "A Separation", 2011, List.of("Drama"), "World Cinema", 8.3, 260000, 123, "Asghar Farhadi", "Persian", "A married couple faces an agonizing moral dilemma that tears their family apart."));
        movieList.add(new Movie(id++, "Children of Heaven", 1997, List.of("Drama", "Family"), "World Cinema", 8.2, 78000, 89, "Majid Majidi", "Persian", "A brother and sister share a single pair of shoes while hiding the loss from their parents."));

        // ── World Cinema – Chinese / Hong Kong ─────────────────────
        movieList.add(new Movie(id++, "Crouching Tiger, Hidden Dragon", 2000, List.of("Action", "Adventure", "Drama"), "World Cinema", 7.9, 300000, 120, "Ang Lee", "Mandarin", "A stolen sword draws warriors into a graceful story of honor, desire, and destiny."));
        movieList.add(new Movie(id++, "In the Mood for Love", 2000, List.of("Drama", "Romance"), "World Cinema", 8.1, 130000, 98, "Wong Kar-wai", "Cantonese", "Two neighbors suspect their spouses are having an affair and develop a restrained connection."));
        movieList.add(new Movie(id++, "Hero", 2002, List.of("Action", "Adventure", "Drama"), "World Cinema", 7.9, 200000, 99, "Zhang Yimou", "Mandarin", "An assassin recounts his encounters with three legendary warriors to the King of Qin."));

        // ── World Cinema – Thai ────────────────────────────────────
        movieList.add(new Movie(id++, "Uncle Boonmee Who Can Recall His Past Lives", 2010, List.of("Drama", "Fantasy"), "World Cinema", 6.7, 30000, 114, "Apichatpong Weerasethakul", "Thai", "A dying man is visited by the ghosts and spirits of his past lives in rural Thailand."));

        // ── World Cinema – Turkish ─────────────────────────────────
        movieList.add(new Movie(id++, "Once Upon a Time in Anatolia", 2011, List.of("Crime", "Drama"), "World Cinema", 7.8, 40000, 157, "Nuri Bilge Ceylan", "Turkish", "A group of men search the Anatolian steppe at night for a buried body."));

        return movieList;
    }
}
