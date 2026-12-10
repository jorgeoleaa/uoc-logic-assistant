package dev.jorgeolea.logic.deduction;

import dev.jorgeolea.logic.trace.EngineError;
import java.util.List;

/**
 * The verdict on a proof.
 *
 * @param lines one verdict per line, in order
 * @param errors global errors (the conclusion is not reached)
 * @param valid every line is correct and the conclusion appears in the main scope
 */
public record ProofVerdict(List<ProofLineVerdict> lines, List<EngineError> errors, boolean valid) {

  public ProofVerdict {
    lines = List.copyOf(lines);
    errors = List.copyOf(errors);
  }
}
