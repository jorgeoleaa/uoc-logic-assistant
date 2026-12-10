/**
 * Types shared by every engine block (ADR 0002, ADR 0004).
 *
 * <p>Every public engine operation returns a {@link dev.jorgeolea.logic.trace.Result}: the value or
 * the user errors, plus the ordered {@link dev.jorgeolea.logic.trace.Step}s that produced it. User
 * errors are values ({@link dev.jorgeolea.logic.trace.EngineError}), never exceptions.
 */
package dev.jorgeolea.logic.trace;
