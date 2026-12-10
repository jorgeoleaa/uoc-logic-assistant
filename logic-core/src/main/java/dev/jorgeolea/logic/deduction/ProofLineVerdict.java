package dev.jorgeolea.logic.deduction;

import dev.jorgeolea.logic.trace.EngineError;
import java.util.List;

/**
 * The verdict on one line.
 *
 * @param number the line number
 * @param errors its errors; empty when it is correct
 */
public record ProofLineVerdict(int number, List<EngineError> errors) {

  public ProofLineVerdict {
    errors = List.copyOf(errors);
  }

  public boolean correct() {
    return errors.isEmpty();
  }
}
