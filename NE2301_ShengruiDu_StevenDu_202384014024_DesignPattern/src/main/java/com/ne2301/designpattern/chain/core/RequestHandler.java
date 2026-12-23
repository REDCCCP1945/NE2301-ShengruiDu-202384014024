package com.ne2301.designpattern.chain.core;

import com.ne2301.designpattern.chain.http.HttpRequest;
import com.ne2301.designpattern.chain.http.HttpResponse;
import java.util.Objects;

/**
 * One link of the chain, in the classic Gang of Four shape.
 *
 * <p>The abstract handler owns a reference to its successor but knows nothing about how the
 * chain was assembled, how long it is, or which handler precedes it. The two decisions a
 * subclass has to make are:
 *
 * <ul>
 *   <li>answer the request itself (short-circuit), or</li>
 *   <li>forward it with {@link #handleNext(HttpRequest)}.</li>
 * </ul>
 *
 * <p>Because the successor is a field of type {@code RequestHandler} and not a concrete class,
 * handlers can be reordered, inserted, or omitted at runtime.
 */
public abstract class RequestHandler {

    private RequestHandler next;

    /**
     * Attaches the successor and returns it, so that a chain reads left to right:
     * {@code first.setNext(second).setNext(third)}.
     *
     * @param next the handler that will be asked if this one forwards
     * @return the handler that was just attached, to keep the fluent form working
     */
    public RequestHandler setNext(RequestHandler next) {
        this.next = Objects.requireNonNull(next, "next handler");
        return next;
    }

    /** Short stable identifier, used by the trace output and by {@link Pipeline#describe()}. */
    public abstract String name();

    /**
     * Handles one request.
     *
     * <p>An implementation returns a response to stop the chain, or returns the result of
     * {@link #handleNext(HttpRequest)} to continue. Wrapping the call is allowed and is how
     * the cache link inspects the response produced further down the chain.
     */
    public abstract HttpResponse handle(HttpRequest request);

    /** True when this handler has a successor. */
    public final boolean hasNext() {
        return next != null;
    }

    /** Successor accessor, package-private so that {@link Pipeline} can walk the chain. */
    RequestHandler successor() {
        return next;
    }

    /**
     * Forwards the request to the successor.
     *
     * @throws IllegalStateException when this handler is terminal, which means a handler asked
     *                               for a successor that was never configured
     */
    protected final HttpResponse handleNext(HttpRequest request) {
        if (next == null) {
            throw new IllegalStateException(name() + " is terminal and cannot delegate");
        }
        return next.handle(request);
    }
}
