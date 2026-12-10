package dev.jorgeolea.logic.deduction;

import static dev.jorgeolea.logic.syntax.Printer.canonical;

import dev.jorgeolea.logic.syntax.*;
import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.ErrorCode;
import java.util.ArrayList;
import java.util.List;

/** I¬: closes a subproof with hypothesis A containing B and ¬B, giving ¬A. */
final class NegationIntroductionRule implements RuleValidator {
  @Override
  public List<EngineError> validate(ProofContext c, int i) {
    var closed = c.closedBy(i);
    if (closed.isEmpty()) {
      return List.of(
          EngineError.of(
              ErrorCode.RULE_NOT_APPLICABLE,
              "I¬ cierra una subdeducción: la línea va un nivel por fuera de la hipótesis"));
    }
    Scope s = closed.get();
    List<EngineError> errors = new ArrayList<>();
    var refs = c.references(i, s, errors);
    if (refs.isEmpty()) {
      return errors;
    }
    List<Integer> numbers = c.lines.get(i).refs();
    if (!Subproofs.isHypothesis(c, s, numbers.get(0), errors)
        || !Subproofs.accessibleFrom(c, s, numbers.get(1), errors)
        || !Subproofs.accessibleFrom(c, s, numbers.get(2), errors)) {
      return errors;
    }
    Formula b = refs.get().get(1);
    Formula nb = refs.get().get(2);
    if (!nb.equals(new Not(b)) && !b.equals(new Not(nb))) {
      return List.of(
          EngineError.of(
              ErrorCode.RULE_NOT_APPLICABLE,
              "I¬ necesita una contradicción, B y ¬B, y "
                  + canonical(b)
                  + " y "
                  + canonical(nb)
                  + " no lo son"));
    }
    Formula expected = new Not(refs.get().get(0));
    Formula f = c.lines.get(i).formula();
    return f.equals(expected)
        ? List.of()
        : List.of(
            EngineError.of(
                ErrorCode.RULE_NOT_APPLICABLE,
                "Con esa hipótesis, I¬ da " + canonical(expected) + ", no " + canonical(f)));
  }
}
