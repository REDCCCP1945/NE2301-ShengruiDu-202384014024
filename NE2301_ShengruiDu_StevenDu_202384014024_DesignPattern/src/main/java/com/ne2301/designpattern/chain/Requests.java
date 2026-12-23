package com.ne2301.designpattern.chain;

import com.ne2301.designpattern.chain.http.HttpRequest;

/**
 * Demo request factory.
 *
 * <p>Keeping construction out of {@code App} and {@code SelfTest} lets both of them read as a
 * list of scenarios instead of a list of builder calls. Nothing here is part of the pattern.
 */
public final class Requests {

    /** The bearer token accepted by every demo pipeline. */
    public static final String VALID_TOKEN = "ne2301-token-202384014024";

    /** One client address per scenario, so that rate-limit counters never mix. */
    public static final String CLIENT_A = "10.20.30.40";
    public static final String CLIENT_B = "10.20.30.41";
    public static final String CLIENT_C = "10.20.30.42";
    public static final String CLIENT_D = "10.20.30.43";

    private Requests() {
    }

    /** An anonymous read, used to show what authentication is protecting. */
    public static HttpRequest get(String path, String clientIp) {
        return HttpRequest.builder("GET", path)
                .clientIp(clientIp)
                .build();
    }

    /** An authenticated read. */
    public static HttpRequest authedGet(String path, String clientIp) {
        return HttpRequest.builder("GET", path)
                .clientIp(clientIp)
                .header("Authorization", "Bearer " + VALID_TOKEN)
                .build();
    }

    /** An authenticated JSON write. */
    public static HttpRequest authedPost(String path, String body, String clientIp) {
        return authedPost(path, body, "application/json", clientIp);
    }

    /** An authenticated write with an explicit content type, used for the invalid-payload case. */
    public static HttpRequest authedPost(String path, String body, String contentType,
                                         String clientIp) {
        return HttpRequest.builder("POST", path)
                .clientIp(clientIp)
                .header("Authorization", "Bearer " + VALID_TOKEN)
                .header("Content-Type", contentType)
                .body(body)
                .build();
    }
}
