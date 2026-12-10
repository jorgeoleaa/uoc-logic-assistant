package dev.jorgeolea.logic.deduction;

import dev.jorgeolea.logic.trace.EngineError;
import java.util.List;

/** Checks one rule. Each rule has its own class. */
interface RuleValidator {

  /** The errors of the line at {@code index}; empty when the rule is well applied. */
  List<EngineError> validate(ProofContext context, int index);
}
