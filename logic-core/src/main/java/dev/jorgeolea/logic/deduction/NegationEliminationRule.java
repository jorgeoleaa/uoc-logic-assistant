package dev.jorgeolea.logic.deduction;

import static dev.jorgeolea.logic.syntax.Printer.canonical;

import dev.jorgeolea.logic.syntax.*;
import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.ErrorCode;
import java.util.ArrayList;
import java.util.List;

/** E¬: from ¬¬A, A. */
final class NegationEliminationRule implements RuleValidator {
  @Override
  public List<EngineError> validate(ProofContext c, int i) {
    List<EngineError> errors = new ArrayList<>();
    var refs = c.accessible(i, errors);
    if (refs.isEmpty()) {
      return errors;
    }
    Formula ref = refs.get().getFirst();
    if (ref instanceof Not n1
        && n1.operand() instanceof Not n2
        && n2.operand().equals(c.lines.get(i).formula())) {
      return List.of();
    }
    return List.of(
        EngineError.of(
            ErrorCode.RULE_NOT_APPLICABLE,
            "E¬ quita una doble negación: de ¬¬A se obtiene A, y "
                + canonical(ref)
                + " no es ¬¬"
                + canonical(c.lines.get(i).formula())));
  }
}
