package sumdu.edu.ua.web;

import io.javalin.http.Context;
import io.javalin.validation.ValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.stream.Collectors;

/** Turns exceptions into the single JSON error format and logs them: WARN for 4xx, ERROR for 5xx. */
final class Errors {

    private static final Logger log = LoggerFactory.getLogger(Errors.class);

    private Errors() {
    }

    static void client(Context ctx, int status, String message) {
        log.warn("Client error {} on {} {}: {}", status, ctx.method(), target(ctx), message);
        ctx.status(status).json(Json.ErrorBody.of(status, message, target(ctx)));
    }

    static void server(Context ctx, Exception e) {
        log.error("Server error 500 on {} {}", ctx.method(), target(ctx), e);
        // The cause stays in the log; clients get no internals.
        ctx.status(500).json(Json.ErrorBody.of(500, "Internal server error", target(ctx)));
    }

    /** Javalin reports failed conversions as codes such as TYPE_CONVERSION_FAILED, keyed by parameter name. */
    static String describe(ValidationException e) {
        return e.getErrors().entrySet().stream()
                .flatMap(entry -> entry.getValue().stream().map(error -> switch (error.getMessage()) {
                    case "TYPE_CONVERSION_FAILED" ->
                            entry.getKey() + " must be an integer, got '" + error.getValue() + "'";
                    case "DESERIALIZATION_FAILED" -> "Body must be a JSON object with author and text";
                    default -> entry.getKey() + " " + error.getMessage();
                }))
                .collect(Collectors.joining("; "));
    }

    static String target(Context ctx) {
        return ctx.queryString() == null ? ctx.path() : ctx.path() + "?" + ctx.queryString();
    }
}
