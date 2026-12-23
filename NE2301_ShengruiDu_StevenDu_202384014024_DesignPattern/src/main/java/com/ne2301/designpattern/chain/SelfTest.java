package com.ne2301.designpattern.chain;

import com.ne2301.designpattern.chain.core.Pipeline;
import com.ne2301.designpattern.chain.core.RequestHandler;
import com.ne2301.designpattern.chain.core.Trace;
import com.ne2301.designpattern.chain.handler.AuthHandler;
import com.ne2301.designpattern.chain.handler.BackendHandler;
import com.ne2301.designpattern.chain.handler.CacheHandler;
import com.ne2301.designpattern.chain.handler.RateLimitHandler;
import com.ne2301.designpattern.chain.handler.ValidationHandler;
import com.ne2301.designpattern.chain.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Executable checks for the chain.
 *
 * <p>The project has no third-party dependency, so this is a hand-rolled test harness instead of
 * JUnit. Each check builds fresh handler instances, which matters because the limiter and the
 * cache keep state. The process exits with status 1 when a check fails, so the run script can
 * fail the build.
 */
public final class SelfTest {

    private static final int LIMIT = 5;
    private static final long WINDOW = 60_000L;

    private static int passed;
    private static final List<String> failures = new ArrayList<>();

    private SelfTest() {
    }

    public static void main(String[] args) {
        Trace.setEnabled(false);

        System.out.println("Self-test: Chain of Responsibility POC");
        System.out.println();

        unpreparedClientIsStoppedAtTheAuthLink();
        authorisedClientReachesTheBackend();
        nonJsonPayloadIsRefused();
        emptyJsonBodyIsRefused();
        secondReadIsServedByTheCache();
        writeRequestIsNeverCached();
        limiterRefusesRequestsBeyondTheWindowQuota();
        setNextReturnsTheSuccessor();
        describeReportsTheChainOrder();
        chainWithoutAuthServesAnonymousTraffic();

        report();
    }

    private static void unpreparedClientIsStoppedAtTheAuthLink() {
        BackendHandler backend = new BackendHandler();
        Pipeline pipeline = fullChain(backend);

        HttpResponse response = pipeline.handle(Requests.get("/api/heritage/silk", Requests.CLIENT_A));

        check("anonymous read returns 401", response.status() == 401);
        check("anonymous read never reaches the backend", backend.invocations() == 0);
    }

    private static void authorisedClientReachesTheBackend() {
        BackendHandler backend = new BackendHandler();
        Pipeline pipeline = fullChain(backend);

        HttpResponse response = pipeline.handle(
                Requests.authedGet("/api/heritage/silk", Requests.CLIENT_A));

        check("authenticated read returns 200", response.status() == 200);
        check("authenticated read reaches the backend exactly once",
                backend.invocations() == 1);
    }

    private static void nonJsonPayloadIsRefused() {
        BackendHandler backend = new BackendHandler();
        Pipeline pipeline = fullChain(backend);

        HttpResponse response = pipeline.handle(Requests.authedPost("/api/heritage/silk",
                "name=embroidery", "application/x-www-form-urlencoded", Requests.CLIENT_B));

        check("non-JSON write returns 400", response.status() == 400);
        check("non-JSON write never reaches the backend", backend.invocations() == 0);
    }

    private static void emptyJsonBodyIsRefused() {
        BackendHandler backend = new BackendHandler();
        Pipeline pipeline = fullChain(backend);

        HttpResponse response = pipeline.handle(
                Requests.authedPost("/api/heritage/silk", "", Requests.CLIENT_B));

        check("empty JSON body returns 400", response.status() == 400);
        check("empty body never reaches the backend", backend.invocations() == 0);
    }

    private static void secondReadIsServedByTheCache() {
        BackendHandler backend = new BackendHandler();
        Pipeline pipeline = fullChain(backend);

        HttpResponse first = pipeline.handle(
                Requests.authedGet("/api/heritage/silk", Requests.CLIENT_A));
        HttpResponse second = pipeline.handle(
                Requests.authedGet("/api/heritage/silk", Requests.CLIENT_A));

        check("first read is a cache miss", "MISS".equals(first.header("X-Cache")));
        check("second read is a cache hit", "HIT".equals(second.header("X-Cache")));
        check("cache hit does not call the backend again", backend.invocations() == 1);
    }

    private static void writeRequestIsNeverCached() {
        BackendHandler backend = new BackendHandler();
        Pipeline pipeline = fullChain(backend);

        String body = "{\"name\":\"embroidery\"}";
        HttpResponse first = pipeline.handle(
                Requests.authedPost("/api/heritage/silk", body, Requests.CLIENT_B));
        HttpResponse second = pipeline.handle(
                Requests.authedPost("/api/heritage/silk", body, Requests.CLIENT_B));

        check("write response carries no cache marker", first.header("X-Cache") == null
                && second.header("X-Cache") == null);
        check("two identical writes reach the backend twice", backend.invocations() == 2);
    }

    private static void limiterRefusesRequestsBeyondTheWindowQuota() {
        BackendHandler backend = new BackendHandler();
        Pipeline pipeline = Pipeline.of(
                new AuthHandler(Set.of(Requests.VALID_TOKEN)),
                new RateLimitHandler(2, WINDOW),
                backend);

        int lastStatus = 0;
        for (int i = 0; i < 3; i++) {
            lastStatus = pipeline.handle(
                    Requests.authedGet("/api/heritage/silk", Requests.CLIENT_C)).status();
        }

        check("request beyond the quota returns 429", lastStatus == 429);
        check("only the requests inside the quota reach the backend",
                backend.invocations() == 2);
    }

    private static void setNextReturnsTheSuccessor() {
        RequestHandler head = new AuthHandler(Set.of(Requests.VALID_TOKEN));
        BackendHandler backend = new BackendHandler();

        RequestHandler returned = head.setNext(backend);

        check("setNext returns the attached successor", returned == backend);
        check("head reports a successor", head.hasNext());
        check("terminal handler has no successor", !backend.hasNext());
    }

    private static void describeReportsTheChainOrder() {
        Pipeline pipeline = Pipeline.of(
                new AuthHandler(Set.of(Requests.VALID_TOKEN)),
                new ValidationHandler(),
                new CacheHandler(),
                new BackendHandler());

        check("describe keeps the assembly order",
                "auth -> validate -> cache -> backend".equals(pipeline.describe()));
    }

    private static void chainWithoutAuthServesAnonymousTraffic() {
        BackendHandler backend = new BackendHandler();
        Pipeline pipeline = Pipeline.of(
                new ValidationHandler(),
                new CacheHandler(),
                backend);

        HttpResponse response = pipeline.handle(
                Requests.get("/api/heritage/public", Requests.CLIENT_D));

        check("a chain without the auth link serves anonymous traffic",
                response.status() == 200);
    }

    // ---------------------------------------------------------------- harness

    private static Pipeline fullChain(BackendHandler backend) {
        return Pipeline.of(
                new AuthHandler(Set.of(Requests.VALID_TOKEN)),
                new RateLimitHandler(LIMIT, WINDOW),
                new ValidationHandler(),
                new CacheHandler(),
                backend);
    }

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("  PASS  " + name);
        } else {
            failures.add(name);
            System.out.println("  FAIL  " + name);
        }
    }

    private static void report() {
        int total = passed + failures.size();
        System.out.println();
        System.out.println("----------------------------------------------------------------");
        System.out.println(" " + passed + " passed, " + failures.size() + " failed, "
                + total + " checks");
        if (failures.isEmpty()) {
            System.out.println(" RESULT: ALL SELF-TESTS PASSED");
        } else {
            System.out.println(" RESULT: FAILURES");
            for (String failure : failures) {
                System.out.println("   - " + failure);
            }
        }
        System.out.println("----------------------------------------------------------------");
        if (!failures.isEmpty()) {
            System.exit(1);
        }
    }
}
