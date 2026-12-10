package dev.jorgeolea.logic.deduction;

import static dev.jorgeolea.logic.syntax.Printer.canonical;

import dev.jorgeolea.logic.syntax.*;
import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.ErrorCode;
import java.util.List;

/** P: a premise of the argument, in the main scope. */
final class PremiseRule implements RuleValidator {
  @Override
  public List<EngineError> validate(ProofContext c, int i) {
    ProofLine line = c.lines.get(i);
    if (line.level() != 0) {
      return List.of(
          EngineError.of(
              ErrorCode.RULE_NOT_APPLICABLE,
              "Las premisas van en el ámbito principal, fuera de las subdeducciones"));
    }
    if (!c.argument.premises().contains(line.formula())) {
      return List.of(
          EngineError.of(
              ErrorCode.RULE_NOT_APPLICABLE,
              canonical(line.formula()) + " no es una premisa del razonamiento"));
    }
    return List.of();
  }
}
