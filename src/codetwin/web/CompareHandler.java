package codetwin.web;

import codetwin.engine.SimilarityEngine;
import codetwin.exception.CodeTwinException;

import java.util.Map;

/** POST /api/compare  {"first": {name, code}, "second": {name, code}}  ->  full side-by-side result. */
class CompareHandler extends ApiHandler {

    private final SimilarityEngine engine = new SimilarityEngine();

    CompareHandler() {
        super("POST");
    }

    @Override
    protected Object respond(Map<String, Object> body) throws CodeTwinException, RequestException {
        return Uploads.describe(engine.compare(
                Uploads.toSourceFile(object(body.get("first"), "first")),
                Uploads.toSourceFile(object(body.get("second"), "second"))));
    }
}
