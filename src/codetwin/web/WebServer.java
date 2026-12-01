package codetwin.web;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.util.concurrent.Executors;

/**
 * Starts the CodeTwin website.
 *
 *   java -cp out codetwin.web.WebServer          serves on port 8080 (or the PORT variable)
 *   java -cp out codetwin.web.WebServer 9000     serves on port 9000
 */
public final class WebServer {

    private WebServer() {
    }

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0])
                : Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/compare", new CompareHandler());
        server.createContext("/api/check", new CheckHandler());
        server.createContext("/api/samples", new SamplesHandler(Path.of("samples")));
        server.createContext("/", new StaticHandler());
        server.setExecutor(Executors.newFixedThreadPool(8));   /* up to 8 visitors are served at the same time */
        server.start();
        System.out.println("CodeTwin website running at http://localhost:" + port + "  (press Ctrl+C to stop)");
    }
}
