package com.ne2301.designpattern.chain.http;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * An immutable HTTP request, used as the message that travels along the chain.
 *
 * <p>The pattern does not require the request to be immutable, but it helps: every link reads
 * the same object, so a bug in one handler cannot silently change what the next handler sees.
 * Header lookup is case-insensitive because real HTTP header names are.
 */
public final class HttpRequest {

    private final String method;
    private final String path;
    private final Map<String, String> headers;
    private final String body;
    private final String clientIp;

    private HttpRequest(Builder builder) {
        this.method = builder.method;
        this.path = builder.path;
        this.body = builder.body;
        this.clientIp = builder.clientIp;
        Map<String, String> copy = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        copy.putAll(builder.headers);
        this.headers = Collections.unmodifiableMap(copy);
    }

    /** Starts building a request for the given method and path. */
    public static Builder builder(String method, String path) {
        return new Builder(method, path);
    }

    public String method() {
        return method;
    }

    public String path() {
        return path;
    }

    public String body() {
        return body;
    }

    public String clientIp() {
        return clientIp;
    }

    /** Returns the header value, or {@code null} when the header is absent. */
    public String header(String name) {
        return headers.get(name);
    }

    public Map<String, String> headers() {
        return headers;
    }

    @Override
    public String toString() {
        return method + " " + path;
    }

    /** Mutable builder; the request itself is immutable once {@link #build()} returns. */
    public static final class Builder {

        private final String method;
        private final String path;
        private final Map<String, String> headers = new LinkedHashMap<>();
        private String body = "";
        private String clientIp = "127.0.0.1";

        private Builder(String method, String path) {
            this.method = Objects.requireNonNull(method, "method");
            this.path = Objects.requireNonNull(path, "path");
        }

        public Builder header(String name, String value) {
            headers.put(Objects.requireNonNull(name, "header name"), value);
            return this;
        }

        public Builder body(String body) {
            this.body = body == null ? "" : body;
            return this;
        }

        public Builder clientIp(String clientIp) {
            this.clientIp = Objects.requireNonNull(clientIp, "clientIp");
            return this;
        }

        public HttpRequest build() {
            return new HttpRequest(this);
        }
    }
}
