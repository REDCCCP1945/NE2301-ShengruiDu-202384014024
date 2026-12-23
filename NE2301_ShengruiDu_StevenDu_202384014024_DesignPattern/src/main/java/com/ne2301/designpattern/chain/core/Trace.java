package com.ne2301.designpattern.chain.core;

/**
 * Minimal aligned console writer used by every handler on the chain.
 *
 * <p>The trace is the visible evidence that a request really walks the chain in order, and
 * that a blocked request never reaches the handlers behind the blocking link. It is switched
 * off during the self-test run so that assertions are readable.
 */
public final class Trace {

    private static boolean enabled = true;

    private Trace() {
    }

    /** Enables or disables trace output. Used by the self-test entry point only. */
    public static void setEnabled(boolean value) {
        enabled = value;
    }

    /**
     * Writes one trace line.
     *
     * @param handler the handler that is speaking, e.g. {@code cache}
     * @param outcome the short verdict, e.g. {@code PASS}, {@code BLOCK}, {@code HIT}
     * @param detail  human readable context
     */
    public static void log(String handler, String outcome, String detail) {
        if (!enabled) {
            return;
        }
        System.out.printf("    %-11s %-6s %s%n", handler, outcome, detail);
    }
}
