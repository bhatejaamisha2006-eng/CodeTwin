package codetwin.web;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** GET /api/samples  ->  the demo submissions, so visitors can try the site without their own files. */
class SamplesHandler extends ApiHandler {

    private final Path samples;

    SamplesHandler(Path samples) {
        super("GET");
        this.samples = samples;
    }

    @Override
    protected Object respond(Map<String, Object> body) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("classLab3", read(samples.resolve("class_lab3")));
        out.put("cPrograms", read(samples.resolve("c_programs")));
        return out;
    }

    private static List<Object> read(Path folder) {
        List<Object> files = new ArrayList<>();
        if (!Files.isDirectory(folder))
            return files;
        try (Stream<Path> paths = Files.list(folder)) {
            for (Path path : paths.filter(Files::isRegularFile).sorted().toList()) {
                Map<String, Object> file = new LinkedHashMap<>();
                file.put("name", path.getFileName().toString());
                file.put("code", Files.readString(path, StandardCharsets.UTF_8));
                files.add(file);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return files;
    }
}
