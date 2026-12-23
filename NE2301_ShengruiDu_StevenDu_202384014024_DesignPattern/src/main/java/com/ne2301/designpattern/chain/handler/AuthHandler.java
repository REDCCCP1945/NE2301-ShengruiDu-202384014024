package com.ne2301.designpattern.chain.handler;

import com.ne2301.designpattern.chain.core.RequestHandler;
import com.ne2301.designpattern.chain.core.Trace;
import com.ne2301.designpattern.chain.http.HttpRequest;
import com.ne2301.designpattern.chain.http.HttpResponse;
import java.util.Set;

/**
 * First link: rejects requests that do not carry a known bearer token.
 *
 * <p>This handler is the clearest illustration of the pattern's value. It knows nothing about
 * rate limiting, validation, caching or the backend, yet it can stop a request before any of
 * them run. The trust boundary is a single check in a single class.
 */
public final class AuthHandler extends RequestHandler {

    private static final String BEARER_PREFIX = "Bearer ";

    private final Set<String> validTokens;

    /**
     * @param validTokens the tokens this deployment accepts; copied so that later changes to the
     *                    caller's collection cannot widen the trust boundary at runtime
     */
    public AuthHandler(Set<String> validTokens) {
        this.validTokens = Set.copyOf(validTokens);
    }

    @Override
    public String name() {
        return "auth";
    }

    @Override
    public HttpResponse handle(HttpRequest request) {
        String header = request.header("Authorization");
        String token = header != null && header.startsWith(BEARER_PREFIX)
                ? header.substring(BEARER_PREFIX.length()).trim()
                : null;

        if (token == null || !validTokens.contains(token)) {
            Trace.log(name(), "BLOCK", "401 unauthorized for " + request);
            return HttpResponse.of(401, "{\"error\":\"missing or invalid bearer token\"}")
                    .header("WWW-Authenticate", "Bearer");
        }

        Trace.log(name(), "PASS", "bearer token accepted");
        return handleNext(request);
    }
}
