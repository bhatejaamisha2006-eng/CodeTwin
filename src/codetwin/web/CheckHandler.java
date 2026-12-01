package codetwin.web;

import codetwin.engine.SimilarityEngine;
import codetwin.exception.CodeTwinException;
import codetwin.model.ComparisonResult;
import codetwin.model.SourceFile;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * POST /api/check  {"files": [{name, code}, ...]}  ->  every pair compared.
 * Pairs refer to files by their position in the uploaded list, so two students may have
 * files with the same name.
 */
class CheckHandler extends ApiHandler {

    private static final int MAX_FILES = 80;

    private final SimilarityEngine engine = new SimilarityEngine();

    CheckHandler() {
        super("POST");
    }

    @Override
    protected Object respond(Map<String, Object> body) throws RequestException {
        List<Object> uploads = list(body, "files");
        if (uploads.size() < 2)
            throw new RequestException(400, "Add at least two files to check a class");
        if (uploads.size() > MAX_FILES)
            throw new RequestException(400, "At most " + MAX_FILES + " files can be checked at once");

        List<SourceFile> loaded = new ArrayList<>();
        Map<SourceFile, Integer> position = new IdentityHashMap<>();
        List<Object> names = new ArrayList<>();
        List<Object> skipped = new ArrayList<>();
        for (int i = 0; i < uploads.size(); i++) {
            Map<String, Object> upload = object(uploads.get(i), "Each file");
            names.add(text(upload, "name"));
            try {
                SourceFile file = Uploads.toSourceFile(upload);
                loaded.add(file);
                position.put(file, i);
            } catch (CodeTwinException e) {
                skipped.add(e.getMessage());
            }
        }

        List<ComparisonResult> results;
        try {
            results = engine.compareAll(loaded, percent -> { });
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RequestException(503, "The server is shutting down");
        }

        List<Object> pairs = new ArrayList<>();
        for (ComparisonResult r : results)
            pairs.add(Uploads.summarize(r, position.get(r.first()), position.get(r.second())));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("names", names);
        out.put("loaded", loaded.stream().map(position::get).toList());
        out.put("skipped", skipped);
        out.put("pairs", pairs);
        return out;
    }
}
