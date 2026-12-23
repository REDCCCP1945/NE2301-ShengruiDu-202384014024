package com.ne2301.designpattern.chain;

import com.ne2301.designpattern.chain.core.Pipeline;
import com.ne2301.designpattern.chain.handler.AuthHandler;
import com.ne2301.designpattern.chain.handler.BackendHandler;
import com.ne2301.designpattern.chain.handler.CacheHandler;
import com.ne2301.designpattern.chain.handler.RateLimitHandler;
import com.ne2301.designpattern.chain.handler.ValidationHandler;
import com.ne2301.designpattern.chain.http.HttpRequest;
import com.ne2301.designpattern.chain.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Demo entry point: five scenarios that each assemble a different chain over the same handlers.
 *
 * <p>Two facts are being demonstrated and both are visible in the console output:
 *
 * <ol>
 *   <li>a request walks the links in order and stops at the first link that answers it;</li>
 *   <li>the same handler classes can be combined into different chains without touching them,
 *       which is the whole point of putting the responsibility in objects.</li>
 * </ol>
 */
public final class App {

    private static final int RATE_LIMIT = 5;
    private static final long WINDOW_MILLIS = 60_000L;
    private static final String HERITAGE_PATH = "/api/heritage/silk";

    private static final List<Result> RESULTS = new ArrayList<>();

    private App() {
    }

    public static void main(String[] args) {
        banner();

        authenticatedReadAndCache();
        rejectedToken();
        malformedPayload();
        rateLimitedClient();
        publicChainWithoutAuth();

        summary();
    }

    // ---------------------------------------------------------------- scenarios

    /**
     * Scenario 1: the full production chain. The second identical read must be answered by the
     * cache link, so the backend invocation count stays at one.
     */
    private static void authenticatedReadAndCache() {
        section("Scenario 1 - authenticated read, then the same read again");

        BackendHandler backend = new BackendHandler();
        Pipeline pipeline = Pipeline.of(
                new AuthHandler(Set.of(Requests.VALID_TOKEN)),
                new RateLimitHandler(RATE_LIMIT, WINDOW_MILLIS),
                new ValidationHandler(),
                new CacheHandler(),
                backend);

        System.out.println("Chain: " + pipeline.describe());
        run(pipeline, "1a", Requests.authedGet(HERITAGE_PATH, Requests.CLIENT_A));
        run(pipeline, "1b", Requests.authedGet(HERITAGE_PATH, Requests.CLIENT_A));
        System.out.println("Backend invocations through this chain: " + backend.invocations());
    }

    /** Scenario 2: no token, so the first link answers and nothing behind it runs. */
    private static void rejectedToken() {
        section("Scenario 2 - no bearer token");

        BackendHandler backend = new BackendHandler();
        Pipeline pipeline = Pipeline.of(
                new AuthHandler(Set.of(Requests.VALID_TOKEN)),
                new RateLimitHandler(RATE_LIMIT, WINDOW_MILLIS),
                new ValidationHandler(),
                new CacheHandler(),
                backend);

        System.out.println("Chain: " + pipeline.describe());
        run(pipeline, "2a", Requests.get(HERITAGE_PATH, Requests.CLIENT_B));
        System.out.println("Backend invocations through this chain: " + backend.invocations()
                + "  (the request never arrived)");
    }

    /** Scenario 3: the token is fine but the payload shape is not. */
    private static void malformedPayload() {
        section("Scenario 3 - authenticated write with a non-JSON payload");

        BackendHandler backend = new BackendHandler();
        Pipeline pipeline = Pipeline.of(
                new AuthHandler(Set.of(Requests.VALID_TOKEN)),
                new RateLimitHandler(RATE_LIMIT, WINDOW_MILLIS),
                new ValidationHandler(),
                new CacheHandler(),
                backend);

        System.out.println("Chain: " + pipeline.describe());
        run(pipeline, "3a", Requests.authedPost(HERITAGE_PATH, "name=embroidery",
                "application/x-www-form-urlencoded", Requests.CLIENT_B));
        System.out.println("Backend invocations through this chain: " + backend.invocations()
                + "  (rejected before the cache and the backend)");
    }

    /**
     * Scenario 4: a short chain without validation or caching, so that the rate limiter is the
     * only thing standing between the client and the backend. Five requests fit the window and
     * the last two are refused, which the backend counter proves.
     */
    private static void rateLimitedClient() {
        section("Scenario 4 - seven reads from one address, limit is " + RATE_LIMIT);

        BackendHandler backend = new BackendHandler();
        Pipeline pipeline = Pipeline.of(
                new AuthHandler(Set.of(Requests.VALID_TOKEN)),
                new RateLimitHandler(RATE_LIMIT, WINDOW_MILLIS),
                backend);

        System.out.println("Chain: " + pipeline.describe());
        for (int i = 1; i <= 7; i++) {
            run(pipeline, "4." + i, Requests.authedGet(HERITAGE_PATH, Requests.CLIENT_C));
        }
        System.out.println("Backend invocations through this chain: " + backend.invocations()
                + "  (only the requests that passed the limiter)");
    }

    /**
     * Scenario 5: the same handler classes, a different chain. An unprotected read endpoint does
     * not need the auth link at all, and the client code that sends the request is unchanged.
     */
    private static void publicChainWithoutAuth() {
        section("Scenario 5 - public endpoint, chain assembled without the auth link");

        BackendHandler backend = new BackendHandler();
        Pipeline pipeline = Pipeline.of(
                new ValidationHandler(),
                new CacheHandler(),
                backend);

        System.out.println("Chain: " + pipeline.describe());
        run(pipeline, "5a", Requests.get("/api/heritage/public", Requests.CLIENT_D));
        System.out.println("Backend invocations through this chain: " + backend.invocations());
    }

    // ---------------------------------------------------------------- plumbing

    private static void run(Pipeline pipeline, String step, HttpRequest request) {
        System.out.println();
        System.out.println("[" + step + "] " + request);
        HttpResponse response = pipeline.handle(request);
        String cache = response.header("X-Cache");
        System.out.println("  => " + response.status() + "  " + response.body()
                + (cache == null ? "" : "   X-Cache=" + cache));
        RESULTS.add(new Result(step, request.toString(), response.status(),
                cache == null ? "-" : "X-Cache=" + cache));
    }

    private static void banner() {
        System.out.println("================================================================");
        System.out.println(" Chain of Responsibility - Proof of Concept");
        System.out.println(" NE2301 Object-Oriented Design / Shengrui Du / 202384014024");
        System.out.println(" Pattern studied from github.com/iluwatar/java-design-patterns");
        System.out.println("================================================================");
    }

    private static void section(String title) {
        System.out.println();
        System.out.println("----------------------------------------------------------------");
        System.out.println(" " + title);
        System.out.println("----------------------------------------------------------------");
    }

    private static void summary() {
        section("Result summary");
        System.out.printf("%-6s %-28s %6s  %s%n", "step", "request", "status", "note");
        for (Result result : RESULTS) {
            System.out.printf("%-6s %-28s %6d  %s%n",
                    result.step(), result.request(), result.status(), result.note());
        }
        System.out.println();
        System.out.println(RESULTS.size() + " requests were sent through five different chains.");
        System.out.println("Golden path: 200, cached on the second read, and no backend call "
                + "for any rejected request.");
    }

    /** One row of the closing table. */
    private record Result(String step, String request, int status, String note) {
    }
}
