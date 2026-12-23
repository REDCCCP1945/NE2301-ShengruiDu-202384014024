package com.ne2301.designpattern.chain.handler;

import com.ne2301.designpattern.chain.core.RequestHandler;
import com.ne2301.designpattern.chain.core.Trace;
import com.ne2301.designpattern.chain.http.HttpRequest;
import com.ne2301.designpattern.chain.http.HttpResponse;
import java.util.Locale;
import java.util.Set;

/**
 * Third link: rejects structurally invalid request payloads.
 *
 * <p>Only the shape of the request is checked here. Whether the entity named in the body exists
 * is a question for the backend, and this handler deliberately does not ask it. Keeping the
 * check narrow is what makes the link reusable across routes.
 */
public final class ValidationHandler extends RequestHandler {

    /** Methods whose contract requires a JSON body in this API. */
    private static final Set<String> BODY_METHODS = Set.of("POST", "PUT", "PATCH");

    @Override
    public String name() {
        return "validate";
    }

    @Override
    public HttpResponse handle(HttpRequest request) {
        if (BODY_METHODS.contains(request.method().toUpperCase(Locale.ROOT))) {
            String contentType = request.header("Content-Type");
            if (contentType == null
                    || !contentType.toLowerCase(Locale.ROOT).contains("application/json")) {
                Trace.log(name(), "BLOCK", "400 unsupported content type: " + contentType);
                return HttpResponse.of(400,
                        "{\"error\":\"Content-Type must be application/json\"}");
            }
            if (request.body().isBlank()) {
                Trace.log(name(), "BLOCK", "400 empty body");
                return HttpResponse.of(400, "{\"error\":\"body must not be empty\"}");
            }
        }
        Trace.log(name(), "PASS", request.method() + " payload accepted");
        return handleNext(request);
    }
}
