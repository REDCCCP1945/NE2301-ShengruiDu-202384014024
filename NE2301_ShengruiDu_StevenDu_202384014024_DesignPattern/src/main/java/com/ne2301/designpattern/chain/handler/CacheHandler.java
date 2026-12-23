package com.ne2301.designpattern.chain.handler;

import com.ne2301.designpattern.chain.core.RequestHandler;
import com.ne2301.designpattern.chain.core.Trace;
import com.ne2301.designpattern.chain.http.HttpRequest;
import com.ne2301.designpattern.chain.http.HttpResponse;
import java.util.HashMap;
import java.util.Map;

/**
 * Fourth link: serves repeated readable requests from memory.
 *
 * <p>This handler is the reason the chain must return a response rather than just {@code void}.
 * It calls the rest of the chain first and only then decides what to do with the result, which is
 * the same wrapping shape as {@code Filter#doFilter} in the servlet API: the "next" call is
 * surrounded by its own before and after logic.
 */
public final class CacheHandler extends RequestHandler {

    private final Map<String, HttpResponse> cache = new HashMap<>();

    @Override
    public String name() {
        return "cache";
    }

    @Override
    public HttpResponse handle(HttpRequest request) {
        if (!"GET".equalsIgnoreCase(request.method())) {
            Trace.log(name(), "SKIP", "only GET responses are cached");
            return handleNext(request);
        }

        String key = request.method().toUpperCase() + " " + request.path();
        HttpResponse cached = cache.get(key);
        if (cached != null) {
            Trace.log(name(), "HIT", key + " served from memory, backend not called");
            return cached.copy().header("X-Cache", "HIT");
        }

        Trace.log(name(), "MISS", key + " delegated downstream");
        HttpResponse response = handleNext(request);
        if (response.successful()) {
            // Store the response without the marker that the caller will see.
            cache.put(key, response.copy());
            Trace.log(name(), "STORE", key + " cached with status " + response.status());
        }
        return response.header("X-Cache", "MISS");
    }
}
