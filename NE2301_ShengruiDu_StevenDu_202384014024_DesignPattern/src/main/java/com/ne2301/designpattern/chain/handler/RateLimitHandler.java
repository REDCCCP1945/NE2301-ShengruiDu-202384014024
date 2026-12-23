package com.ne2301.designpattern.chain.handler;

import com.ne2301.designpattern.chain.core.RequestHandler;
import com.ne2301.designpattern.chain.core.Trace;
import com.ne2301.designpattern.chain.http.HttpRequest;
import com.ne2301.designpattern.chain.http.HttpResponse;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Second link: a sliding-window rate limiter, one window per client IP.
 *
 * <p>The handler keeps state, and that is worth calling out. A handler instance is bound to one
 * pipeline instance, so this limiter counts only the traffic that this chain sees. Sharing one
 * limiter across tenants would be a bug; in a real deployment the counters would live in a
 * shared store such as Redis and the handler would stay stateless apart from that collaborator.
 */
public final class RateLimitHandler extends RequestHandler {

    private final int maxRequests;
    private final long windowMillis;
    private final Map<String, Deque<Long>> hitsByClient = new HashMap<>();

    /**
     * @param maxRequests  how many requests one client may send inside one window
     * @param windowMillis window length in milliseconds
     */
    public RateLimitHandler(int maxRequests, long windowMillis) {
        if (maxRequests < 1) {
            throw new IllegalArgumentException("maxRequests must be >= 1");
        }
        if (windowMillis < 1) {
            throw new IllegalArgumentException("windowMillis must be >= 1");
        }
        this.maxRequests = maxRequests;
        this.windowMillis = windowMillis;
    }

    @Override
    public String name() {
        return "rate-limit";
    }

    @Override
    public HttpResponse handle(HttpRequest request) {
        long now = System.currentTimeMillis();
        Deque<Long> hits = hitsByClient.computeIfAbsent(
                Objects.requireNonNull(request.clientIp()), ip -> new ArrayDeque<>());

        // Drop timestamps that have fallen out of the window before measuring.
        while (!hits.isEmpty() && now - hits.peekFirst() >= windowMillis) {
            hits.pollFirst();
        }

        if (hits.size() >= maxRequests) {
            long retryAfterSeconds = Math.max(1, windowMillis / 1000);
            Trace.log(name(), "BLOCK", "429 " + request.clientIp()
                    + " already used " + maxRequests + " requests in "
                    + (windowMillis / 1000) + "s");
            return HttpResponse.of(429, "{\"error\":\"too many requests\"}")
                    .header("Retry-After", Long.toString(retryAfterSeconds));
        }

        hits.addLast(now);
        Trace.log(name(), "PASS", hits.size() + "/" + maxRequests + " in the current window");
        return handleNext(request);
    }
}
