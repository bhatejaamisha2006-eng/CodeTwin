package codetwin.web;

import codetwin.exception.CodeTwinException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * Base class for the JSON endpoints. It checks the HTTP method, reads and parses the request,
 * calls the subclass, and turns the result (or any error) into a JSON response.
 */
abstract class ApiHandler implements HttpHandler {

    /** Uploads larger than this are refused, so one request cannot exhaust the server's memory. */
    private static final int MAX_BODY_BYTES = 5 * 1024 * 1024;

    private final String method;

    ApiHandler(String method) {
        this.method = method;
    }

    /** Builds the response object for a valid request. body is null for GET requests. */
    protected abstract Object respond(Map<String, Object> body) throws CodeTwinException, RequestException;

    /*
     * Not try-with-resources: that would close the connection before the catch blocks run,
     * and the error response could no longer be sent. finally closes it after the reply.
     */
    @Override
    public final void handle(HttpExchange exchange) throws IOException {
        try {
            if (!exchange.getRequestMethod().equals(method)) {
                send(exchange, 405, Map.of("error", "Use " + method + " for this address"));
                return;
            }
            Map<String, Object> body = method.equals("POST") ? readBody(exchange) : null;
            send(exchange, 200, respond(body));
        } catch (CodeTwinException | IllegalArgumentException e) {
            send(exchange, 400, Map.of("error", e.getMessage()));
        } catch (RequestException e) {
            send(exchange, e.status(), Map.of("error", e.getMessage()));
        } catch (RuntimeException e) {
            send(exchange, 500, Map.of("error", "Something went wrong on the server"));
        } finally {
            exchange.close();
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> readBody(HttpExchange exchange) throws IOException, RequestException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (InputStream in = exchange.getRequestBody()) {
            byte[] chunk = new byte[8192];
            int read;
            while ((read = in.read(chunk)) != -1) {
                buffer.write(chunk, 0, read);
                if (buffer.size() > MAX_BODY_BYTES)
                    throw new RequestException(413, "Upload too large (limit 5 MB)");
            }
        }
        Object parsed = Json.parse(buffer.toString(StandardCharsets.UTF_8));
        if (!(parsed instanceof Map))
            throw new RequestException(400, "Expected a JSON object");
        return (Map<String, Object>) parsed;
    }

    static void send(HttpExchange exchange, int status, Object payload) throws IOException {
        byte[] bytes = Json.write(payload).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    /* ---------- helpers for reading request fields ---------- */

    static String text(Map<String, Object> map, String key) throws RequestException {
        if (map.get(key) instanceof String value)
            return value;
        throw new RequestException(400, "Missing text field \"" + key + "\"");
    }

    @SuppressWarnings("unchecked")
    static List<Object> list(Map<String, Object> map, String key) throws RequestException {
        if (map.get(key) instanceof List<?> value)
            return (List<Object>) value;
        throw new RequestException(400, "Missing list field \"" + key + "\"");
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> object(Object value, String what) throws RequestException {
        if (value instanceof Map<?, ?>)
            return (Map<String, Object>) value;
        throw new RequestException(400, what + " must be an object");
    }
}
