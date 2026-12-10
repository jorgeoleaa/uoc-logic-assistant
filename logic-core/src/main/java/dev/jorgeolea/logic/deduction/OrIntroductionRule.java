package dev.jorgeolea.logic.deduction;

import static dev.jorgeolea.logic.syntax.Printer.canonical;

import dev.jorgeolea.logic.syntax.*;
import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.ErrorCode;
import java.util.ArrayList;
import java.util.List;

/** I∨: from A, A ∨ B or B ∨ A, with B any formula. */
final class OrIntroductionRule implements RuleValidator {
  @Override
  public List<EngineError> validate(ProofContext c, int i) {
    List<EngineError> errors = new ArrayList<>();
    var refs = c.accessible(i, errors);
    if (refs.isEmpty()) {
      return errors;
    }
    Formula ref = refs.get().getFirst();
    Formula f = c.lines.get(i).formula();
    if (!(f instanceof Or or)) {
      return List.of(
          EngineError.of(
              ErrorCode.RULE_NOT_APPLICABLE,
              "I∨ produce una disyunción y " + canonical(f) + " no lo es"));
    }
    if (or.left().equals(ref) || or.right().equals(ref)) {
      return List.of();
    }
    return List.of(
        EngineError.of(
            ErrorCode.RULE_NOT_APPLICABLE,
            canonical(ref) + " no es ninguno de los disyuntandos de " + canonical(f)));
  }
}
