package codetwin.web;

import codetwin.exception.CodeTwinException;
import codetwin.io.FileLoader;
import codetwin.model.ComparisonResult;
import codetwin.model.SourceFile;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** Converts between uploaded JSON and CodeTwin objects. */
final class Uploads {

    private Uploads() {
    }

    /** Builds a SourceFile from {"name": "...", "code": "..."}. Only the last part of the name is kept. */
    static SourceFile toSourceFile(Map<String, Object> upload) throws CodeTwinException, RequestException {
        String name = ApiHandler.text(upload, "name").replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}]", "").trim();
        if (name.isEmpty() || name.length() > 120)
            throw new RequestException(400, "Each file needs a name of 1 to 120 characters");
        try {
            return FileLoader.fromText(Path.of(name), ApiHandler.text(upload, "code"));
        } catch (InvalidPathException e) {
            throw new RequestException(400, "Invalid file name: " + name);
        }
    }

    /** The full result of comparing two files, including every line, for the side-by-side view. */
    static Map<String, Object> describe(ComparisonResult result) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("similarity", round(result.similarity()));
        out.put("verdict", result.verdict().label());
        out.put("verdictKey", result.verdict().name());
        out.put("first", side(result.first(), result.matchedLinesFirst(), result.percentLinesMatchedFirst()));
        out.put("second", side(result.second(), result.matchedLinesSecond(), result.percentLinesMatchedSecond()));
        out.put("linksFirstToSecond", stringKeys(result.linksFirstToSecond()));
        out.put("linksSecondToFirst", stringKeys(result.linksSecondToFirst()));
        return out;
    }

    /** A short summary of a pair, for the class table and heatmap. */
    static Map<String, Object> summarize(ComparisonResult result, int first, int second) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("a", first);
        out.put("b", second);
        out.put("similarity", round(result.similarity()));
        out.put("percentA", round(result.percentLinesMatchedFirst()));
        out.put("percentB", round(result.percentLinesMatchedSecond()));
        out.put("verdict", result.verdict().label());
        out.put("verdictKey", result.verdict().name());
        return out;
    }

    private static Map<String, Object> side(SourceFile file, Set<Integer> matched, double percent) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("name", file.name());
        out.put("language", file.language());
        out.put("lines", file.lines());
        out.put("matched", new TreeSet<>(matched));
        out.put("percent", round(percent));
        return out;
    }

    /** JSON object keys must be strings. */
    private static Map<String, Integer> stringKeys(Map<Integer, Integer> links) {
        Map<String, Integer> out = new LinkedHashMap<>();
        links.forEach((from, to) -> out.put(String.valueOf(from), to));
        return out;
    }

    static List<Object> names(List<SourceFile> files) {
        List<Object> names = new ArrayList<>();
        for (SourceFile file : files)
            names.add(file.name());
        return names;
    }

    private static double round(double value) {
        return Math.round(value * 10) / 10.0;
    }
}
