package dev.jorgeolea.logic.resolution;

import dev.jorgeolea.logic.trace.EngineError;
import java.util.List;

/**
 * Verdict on one line of a written resolution.
 *
 * @param number the line number as written
 * @param errors the errors of the line; empty when it is correct
 */
public record LineVerdict(int number, List<EngineError> errors) {

  public LineVerdict {
    errors = List.copyOf(errors);
  }

  public boolean correct() {
    return errors.isEmpty();
  }
}
