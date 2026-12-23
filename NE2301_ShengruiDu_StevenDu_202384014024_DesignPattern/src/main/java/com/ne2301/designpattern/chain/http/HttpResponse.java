package com.ne2301.designpattern.chain.http;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * An HTTP response. Handlers build it and may add headers to it on the way back up the chain,
 * which is how the cache link marks a response without owning it.
 */
public final class HttpResponse {

    private int status;
    private String body;
    private final Map<String, String> headers = new LinkedHashMap<>();

    private HttpResponse(int status, String body) {
        this.status = status;
        this.body = body;
    }

    /** Creates a response with a status code and a body. */
    public static HttpResponse of(int status, String body) {
        return new HttpResponse(status, body);
    }

    public int status() {
        return status;
    }

    public HttpResponse status(int status) {
        this.status = status;
        return this;
    }

    public String body() {
        return body;
    }

    public HttpResponse body(String body) {
        this.body = body;
        return this;
    }

    /** Adds or replaces a response header. Returns this, so calls can be chained. */
    public HttpResponse header(String name, String value) {
        headers.put(name, value);
        return this;
    }

    /** Returns the header value, or {@code null} when absent. */
    public String header(String name) {
        return headers.get(name);
    }

    public Map<String, String> headers() {
        return Collections.unmodifiableMap(headers);
    }

    /** True for the 2xx range. */
    public boolean successful() {
        return status >= 200 && status < 300;
    }

    /**
     * Returns an independent copy.
     *
     * <p>The cache needs this: it must store the response exactly as the backend produced it,
     * without the {@code X-Cache} marker that is added to the copy handed to the caller.
     */
    public HttpResponse copy() {
        HttpResponse clone = new HttpResponse(status, body);
        clone.headers.putAll(headers);
        return clone;
    }

    @Override
    public String toString() {
        return status + " " + body;
    }
}
