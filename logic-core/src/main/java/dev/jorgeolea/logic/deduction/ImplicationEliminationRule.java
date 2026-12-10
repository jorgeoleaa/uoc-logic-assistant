package dev.jorgeolea.logic.deduction;

import static dev.jorgeolea.logic.syntax.Printer.canonical;

import dev.jorgeolea.logic.syntax.*;
import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.ErrorCode;
import java.util.ArrayList;
import java.util.List;

/** E→ (modus ponens): from A → B and A, in any order, B. */
final class ImplicationEliminationRule implements RuleValidator {
  @Override
  public List<EngineError> validate(ProofContext c, int i) {
    List<EngineError> errors = new ArrayList<>();
    var refs = c.accessible(i, errors);
    if (refs.isEmpty()) {
      return errors;
    }
    Formula f = c.lines.get(i).formula();
    Formula a = refs.get().get(0);
    Formula b = refs.get().get(1);
    if (ponens(a, b, f) || ponens(b, a, f)) {
      return List.of();
    }
    if (backwards(a, b, f) || backwards(b, a, f)) {
      return List.of(
          EngineError.of(
              ErrorCode.RULE_NOT_APPLICABLE,
              "E→ aplicada al revés: del consecuente y la implicación no se obtiene el antecedente"));
    }
    for (Formula x : refs.get()) {
      if (x instanceof Implies imp && imp.right().equals(f)) {
        return List.of(
            ProofContext.notFreeOr(
                imp.left(),
                refs.get(),
                EngineError.of(
                    ErrorCode.RULE_NOT_APPLICABLE,
                    "Falta el antecedente "
                        + canonical(imp.left())
                        + " entre las líneas indicadas")));
      }
    }
    return List.of(
        EngineError.of(
            ErrorCode.RULE_NOT_APPLICABLE,
            "E→ necesita A → B y A para dar B, y las líneas indicadas no encajan"));
  }

  private static boolean ponens(Formula imp, Formula antecedent, Formula result) {
    return imp instanceof Implies i && i.left().equals(antecedent) && i.right().equals(result);
  }

  private static boolean backwards(Formula imp, Formula consequent, Formula result) {
    return imp instanceof Implies i && i.right().equals(consequent) && i.left().equals(result);
  }
}
