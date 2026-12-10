package dev.jorgeolea.logic.deduction;

import static dev.jorgeolea.logic.syntax.Printer.canonical;

import dev.jorgeolea.logic.syntax.*;
import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.ErrorCode;
import java.util.ArrayList;
import java.util.List;

/** I→: closes a subproof with hypothesis A that reaches B, giving A → B. */
final class ImplicationIntroductionRule implements RuleValidator {
  @Override
  public List<EngineError> validate(ProofContext c, int i) {
    var closed = c.closedBy(i);
    if (closed.isEmpty()) {
      return List.of(
          EngineError.of(
              ErrorCode.RULE_NOT_APPLICABLE,
              "I→ cierra una subdeducción: la línea va un nivel por fuera de la hipótesis"));
    }
    Scope s = closed.get();
    List<EngineError> errors = new ArrayList<>();
    var refs = c.references(i, s, errors);
    if (refs.isEmpty()) {
      return errors;
    }
    if (!Subproofs.isHypothesis(c, s, c.lines.get(i).refs().get(0), errors)
        || !Subproofs.accessibleFrom(c, s, c.lines.get(i).refs().get(1), errors)) {
      return errors;
    }
    Formula expected = new Implies(refs.get().get(0), refs.get().get(1));
    Formula f = c.lines.get(i).formula();
    return f.equals(expected)
        ? List.of()
        : List.of(
            EngineError.of(
                ErrorCode.RULE_NOT_APPLICABLE,
                "Con esa hipótesis y esa línea, I→ da "
                    + canonical(expected)
                    + ", no "
                    + canonical(f)));
  }
}
