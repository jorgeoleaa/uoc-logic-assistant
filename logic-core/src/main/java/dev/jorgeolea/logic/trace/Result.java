package dev.jorgeolea.logic.trace;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/**
 * The outcome of an engine operation and the trace of steps that produced it (ADR 0002, ADR 0004).
 *
 * <p>{@link Ok} means the engine could process the input; the value itself may still report
 * problems (an invalid proof is an {@code Ok} whose verdict lists the wrong lines). {@link Failed}
 * means the input could not be processed at all (for example a syntax error); it keeps the steps
 * done before the failure.
 *
 * @param <T> the type of the value
 */
public sealed interface Result<T> permits Result.Ok, Result.Failed {

  /** The ordered steps, never null; unmodifiable. */
  List<Step> steps();

  /** The user errors; empty for {@link Ok}. */
  List<EngineError> errors();

  /** A value with no steps. */
  static <T> Result<T> ok(T value) {
    return new Ok<>(value, List.of());
  }

  /** A value and the steps that produced it. */
  static <T> Result<T> ok(T value, List<Step> steps) {
    return new Ok<>(value, steps);
  }

  /** A failure with one error and no steps. */
  static <T> Result<T> failed(EngineError error) {
    return new Failed<>(List.of(Objects.requireNonNull(error, "error")), List.of());
  }

  /** A failure with its errors (at least one) and the steps done before it. */
  static <T> Result<T> failed(List<EngineError> errors, List<Step> steps) {
    return new Failed<>(errors, steps);
  }

  /** Whether the input could be processed. */
  default boolean isOk() {
    return this instanceof Ok<T>;
  }

  /** The value, if any. */
  default Optional<T> toOptional() {
    return this instanceof Ok<T> ok ? Optional.of(ok.value()) : Optional.empty();
  }

  /** Transforms the value and keeps the steps. A failure is returned unchanged. */
  default <U> Result<U> map(Function<? super T, ? extends U> f) {
    Objects.requireNonNull(f, "f");
    return switch (this) {
      case Ok<T> ok -> new Ok<>(f.apply(ok.value()), ok.steps());
      case Failed<T> failed -> failed.retype();
    };
  }

  /**
   * Chains another operation. The steps of this result come first, then the steps of the next one,
   * whether it succeeds or fails. A failure is returned unchanged and {@code f} is not called.
   */
  default <U> Result<U> flatMap(Function<? super T, ? extends Result<U>> f) {
    Objects.requireNonNull(f, "f");
    return switch (this) {
      case Ok<T> ok -> {
        Result<U> next = Objects.requireNonNull(f.apply(ok.value()), "f returned null");
        List<Step> steps = new ArrayList<>(ok.steps());
        steps.addAll(next.steps());
        yield switch (next) {
          case Ok<U> nextOk -> new Ok<>(nextOk.value(), steps);
          case Failed<U> nextFailed -> new Failed<>(nextFailed.errors(), steps);
        };
      }
      case Failed<T> failed -> failed.retype();
    };
  }

  /**
   * The input was processed.
   *
   * @param value the value, never null
   * @param steps the trace, copied and unmodifiable
   */
  record Ok<T>(T value, List<Step> steps) implements Result<T> {

    public Ok {
      Objects.requireNonNull(value, "value");
      steps = List.copyOf(steps);
    }

    @Override
    public List<EngineError> errors() {
      return List.of();
    }
  }

  /**
   * The input could not be processed.
   *
   * @param errors the user errors, at least one, copied and unmodifiable
   * @param steps the steps done before the failure, copied and unmodifiable
   */
  record Failed<T>(List<EngineError> errors, List<Step> steps) implements Result<T> {

    public Failed {
      errors = List.copyOf(errors);
      steps = List.copyOf(steps);
      if (errors.isEmpty()) {
        throw new IllegalArgumentException("a failure needs at least one error");
      }
    }

    private <U> Failed<U> retype() {
      return new Failed<>(errors, steps);
    }
  }
}
