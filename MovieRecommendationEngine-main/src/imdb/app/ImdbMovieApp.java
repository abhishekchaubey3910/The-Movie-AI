package imdb.app;

import com.sun.net.httpserver.HttpServer;
import imdb.app.handler.ApiHandler;
import imdb.app.handler.StaticFileHandler;
import imdb.app.repository.MovieRepository;
import imdb.app.service.AnalyticsService;
import imdb.app.service.RecommendationService;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.util.concurrent.Executors;

public class ImdbMovieApp {
    public static void main(String[] args) throws IOException {
        int port = resolvePort(args);
        MovieRepository movieRepository = new MovieRepository();
        RecommendationService recommendationService = new RecommendationService(movieRepository);
        AnalyticsService analyticsService = new AnalyticsService(movieRepository);

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api", new ApiHandler(movieRepository, recommendationService, analyticsService));
        server.createContext("/", new StaticFileHandler(Path.of("web")));
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();

        System.out.println("IMDb-inspired movie app is running on http://localhost:" + port);
    }

    private static int resolvePort(String[] args) {
        if (args.length > 0) {
            try {
                return Integer.parseInt(args[0]);
            } catch (NumberFormatException ignored) {
            }
        }

        String envPort = System.getenv("PORT");
        if (envPort != null && !envPort.isBlank()) {
            try {
                return Integer.parseInt(envPort);
            } catch (NumberFormatException ignored) {
            }
        }

        envPort = System.getenv("APP_PORT");
        if (envPort != null && !envPort.isBlank()) {
            try {
                return Integer.parseInt(envPort);
            } catch (NumberFormatException ignored) {
            }
        }

        return 8080;
    }
}
