package dev.jorgeolea.logic.api.web;

import dev.jorgeolea.logic.api.config.LogicProperties;
import dev.jorgeolea.logic.api.error.ApiException;
import dev.jorgeolea.logic.resolution.Resolution;
import dev.jorgeolea.logic.semantics.Semantics;
import dev.jorgeolea.logic.syntax.Argument;
import dev.jorgeolea.logic.syntax.Formula;
import dev.jorgeolea.logic.syntax.Parser;
import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.ErrorCode;
import dev.jorgeolea.logic.trace.Result;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * The engine with the configured limits: input length, atoms, resolution size and time. Turns a
 * failed {@link Result} into an {@link ApiException}.
 */
@Component
public class Engine {

  private static final Set<ErrorCode> LIMITS =
      Set.of(ErrorCode.TOO_MANY_ATOMS, ErrorCode.RESOLUTION_LIMIT);

  private final LogicProperties.Limits limits;
  private final Semantics semantics;
  private final Resolution resolution;
  private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

  public Engine(LogicProperties properties) {
    this.limits = properties.limits();
    this.semantics = new Semantics(limits.maxAtoms());
    this.resolution = new Resolution(limits.resolutionLimit());
  }

  public Semantics semantics() {
    return semantics;
  }

  public Resolution resolution() {
    return resolution;
  }

  public int maxAtoms() {
    return limits.maxAtoms();
  }

  /** Rejects texts over the configured length. */
  public void checkLength(String... texts) {
    for (String t : texts) {
      if (t != null && t.length() > limits.maxInputLength()) {
        throw new ApiException(
            HttpStatus.UNPROCESSABLE_CONTENT,
            "INPUT_TOO_LONG",
            "La entrada tiene "
                + t.length()
                + " caracteres y el límite es "
                + limits.maxInputLength(),
            null);
      }
    }
  }

  public Formula formula(String text) {
    checkLength(text);
    return unwrap(Parser.parseFormula(text));
  }

  public Argument argument(String text) {
    checkLength(text);
    return unwrap(Parser.parseArgument(text));
  }

  /** Whether the text is an argument (has ∴ or {@code :.}). */
  public static boolean isArgument(String text) {
    return text.contains("∴") || text.contains(":.");
  }

  /** Runs a computation within the time limit and unwraps its result. */
  public <T> Result.Ok<T> run(Supplier<Result<T>> computation) {
    Future<Result<T>> future = executor.submit(computation::get);
    try {
      Result<T> result = future.get(limits.timeout().toMillis(), TimeUnit.MILLISECONDS);
      unwrap(result);
      return (Result.Ok<T>) result;
    } catch (TimeoutException e) {
      future.cancel(true);
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          "COMPUTATION_TIMEOUT",
          "El cálculo supera el límite de " + limits.timeout().toSeconds() + " s",
          null);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException(e);
    } catch (ExecutionException e) {
      if (e.getCause() instanceof RuntimeException re) {
        throw re;
      }
      throw new IllegalStateException(e.getCause());
    }
  }

  /** The value of an ok result; a failed one becomes an ApiException (400 or 422). */
  public static <T> T unwrap(Result<T> result) {
    if (result.isOk()) {
      return result.toOptional().orElseThrow();
    }
    throw error(result.errors().getFirst());
  }

  public static ApiException error(EngineError e) {
    HttpStatus status =
        LIMITS.contains(e.code()) ? HttpStatus.UNPROCESSABLE_CONTENT : HttpStatus.BAD_REQUEST;
    return new ApiException(
        status, e.code().name(), e.message(), e.span().map(s -> s.start()).orElse(null));
  }
}
