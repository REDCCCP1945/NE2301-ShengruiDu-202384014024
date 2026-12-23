package com.ne2301.designpattern.chain.core;

import com.ne2301.designpattern.chain.http.HttpRequest;
import com.ne2301.designpattern.chain.http.HttpResponse;
import java.util.Objects;

/**
 * Assembles handlers into a chain and hides the assembly from the caller.
 *
 * <p>The client only ever touches {@link #handle(HttpRequest)}. It cannot tell whether one
 * handler, four handlers, or none of the optional ones answered. Swapping the policy in
 * {@code App} is therefore a one-line change, which is the flexibility the pattern promises.
 */
public final class Pipeline {

    private final RequestHandler head;

    private Pipeline(RequestHandler head) {
        this.head = head;
    }

    /**
     * Links the given handlers in argument order and returns the ready-to-use chain.
     *
     * @param first the first handler to see a request
     * @param rest  the remaining handlers, in order
     * @return a pipeline whose entry point is {@code first}
     */
    public static Pipeline of(RequestHandler first, RequestHandler... rest) {
        Objects.requireNonNull(first, "first handler");
        RequestHandler tail = first;
        for (RequestHandler handler : rest) {
            tail = tail.setNext(handler);
        }
        return new Pipeline(first);
    }

    /** Runs one request through the chain. */
    public HttpResponse handle(HttpRequest request) {
        return head.handle(request);
    }

    /**
     * Human readable chain order, for example {@code auth -> validate -> cache -> backend}.
     * Handy in a demo and in log lines, because the chain is real configuration rather than
     * code structure and therefore worth printing.
     */
    public String describe() {
        StringBuilder text = new StringBuilder();
        RequestHandler cursor = head;
        while (cursor != null) {
            if (text.length() > 0) {
                text.append(" -> ");
            }
            text.append(cursor.name());
            cursor = cursor.successor();
        }
        return text.toString();
    }
}
