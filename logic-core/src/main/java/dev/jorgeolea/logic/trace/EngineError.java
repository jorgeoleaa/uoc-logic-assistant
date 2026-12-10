package dev.jorgeolea.logic.trace;

import java.util.Objects;
import java.util.Optional;

/**
 * A user error found by the engine: what is wrong, why (in Spanish) and, when it points to the
 * typed text, where.
 *
 * @param code the error code
 * @param message the reason shown to the student, in Spanish; never blank
 * @param span the columns the error refers to, if any
 */
public record EngineError(ErrorCode code, String message, Optional<Span> span) {

  public EngineError {
    Objects.requireNonNull(code, "code");
    Objects.requireNonNull(message, "message");
    Objects.requireNonNull(span, "span");
    if (message.isBlank()) {
      throw new IllegalArgumentException("message must not be blank");
    }
  }

  /** An error with the code's default message and no position. */
  public static EngineError of(ErrorCode code) {
    return of(Objects.requireNonNull(code, "code"), code.defaultMessage());
  }

  /** An error with a specific reason and no position. */
  public static EngineError of(ErrorCode code, String message) {
    return new EngineError(code, message, Optional.empty());
  }

  /** An error with a specific reason at a position of the input. */
  public static EngineError at(ErrorCode code, String message, Span span) {
    return new EngineError(code, message, Optional.of(span));
  }
}
