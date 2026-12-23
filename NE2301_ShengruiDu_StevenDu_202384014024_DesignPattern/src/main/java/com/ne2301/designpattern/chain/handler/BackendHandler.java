package com.ne2301.designpattern.chain.handler;

import com.ne2301.designpattern.chain.core.RequestHandler;
import com.ne2301.designpattern.chain.core.Trace;
import com.ne2301.designpattern.chain.http.HttpRequest;
import com.ne2301.designpattern.chain.http.HttpResponse;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Terminal link: the only handler that produces domain data.
 *
 * <p>It is a normal {@link RequestHandler} with no successor, which is why a chain always ends
 * here. The invocation counter exists so that the demo and the self-tests can prove that a
 * rejected request never reached this class - the strongest evidence that the chain actually
 * short-circuited rather than merely returning a 401 on the way out.
 */
public final class BackendHandler extends RequestHandler {

    private final AtomicInteger invocations = new AtomicInteger();

    @Override
    public String name() {
        return "backend";
    }

    /** How many requests have reached this terminal handler. */
    public int invocations() {
        return invocations.get();
    }

    @Override
    public HttpResponse handle(HttpRequest request) {
        int call = invocations.incrementAndGet();
        Trace.log(name(), "OK", "invocation #" + call + " produced the payload for " + request);
        return HttpResponse.of(200,
                        "{\"entity\":\"Qiang embroidery\",\"records\":3,"
                                + "\"requestedBy\":\"backend\"}")
                .header("Content-Type", "application/json");
    }
}
