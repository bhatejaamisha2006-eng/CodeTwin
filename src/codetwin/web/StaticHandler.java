package codetwin.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Serves the website's HTML, CSS and JavaScript, which are packaged inside the program. */
class StaticHandler implements HttpHandler {

    private static final String ROOT = "/codetwin/web/static";
    private static final Map<String, String> TYPES = Map.of(
            "html", "text/html; charset=utf-8",
            "css", "text/css; charset=utf-8",
            "js", "text/javascript; charset=utf-8",
            "svg", "image/svg+xml",
            "png", "image/png",
            "ico", "image/x-icon");

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/"))
                path = "/index.html";
            InputStream resource = path.contains("..") ? null : StaticHandler.class.getResourceAsStream(ROOT + path);
            if (resource == null || !exchange.getRequestMethod().equals("GET")) {
                byte[] message = "Not found".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(404, message.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(message);
                }
                return;
            }
            byte[] bytes;
            try (resource) {
                bytes = resource.readAllBytes();
            }
            String extension = path.substring(path.lastIndexOf('.') + 1);
            exchange.getResponseHeaders().set("Content-Type", TYPES.getOrDefault(extension, "application/octet-stream"));
            exchange.getResponseHeaders().set("Cache-Control", "no-cache");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        }
    }
}
