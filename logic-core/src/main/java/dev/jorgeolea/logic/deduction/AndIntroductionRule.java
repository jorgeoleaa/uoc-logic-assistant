package dev.jorgeolea.logic.deduction;

import static dev.jorgeolea.logic.syntax.Printer.canonical;

import dev.jorgeolea.logic.syntax.*;
import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.ErrorCode;
import java.util.ArrayList;
import java.util.List;

/** I∧: from A and B, A ∧ B (or B ∧ A). */
final class AndIntroductionRule implements RuleValidator {
  @Override
  public List<EngineError> validate(ProofContext c, int i) {
    List<EngineError> errors = new ArrayList<>();
    var refs = c.accessible(i, errors);
    if (refs.isEmpty()) {
      return errors;
    }
    Formula f = c.lines.get(i).formula();
    if (!(f instanceof And and)) {
      return List.of(
          EngineError.of(
              ErrorCode.RULE_NOT_APPLICABLE,
              "I∧ produce una conjunción y " + canonical(f) + " no lo es"));
    }
    List<Formula> r = refs.get();
    if ((r.get(0).equals(and.left()) && r.get(1).equals(and.right()))
        || (r.get(1).equals(and.left()) && r.get(0).equals(and.right()))) {
      return List.of();
    }
    Formula missing = r.contains(and.left()) ? and.right() : and.left();
    return List.of(
        ProofContext.notFreeOr(
            missing,
            r,
            EngineError.of(
                ErrorCode.RULE_NOT_APPLICABLE,
                "Las líneas indicadas no son los conjuntandos "
                    + canonical(and.left())
                    + " y "
                    + canonical(and.right()))));
  }
}
