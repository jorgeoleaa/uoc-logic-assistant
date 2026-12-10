package dev.jorgeolea.logic.trace;

/** Minimal {@link Step} for the trace tests; real steps belong to each engine block. */
record TestStep(String rule, String description) implements Step {}
