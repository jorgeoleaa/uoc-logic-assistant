package dev.jorgeolea.logic.deduction;

import static dev.jorgeolea.logic.syntax.Printer.canonical;

import dev.jorgeolea.logic.syntax.*;
import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.ErrorCode;
import java.util.ArrayList;
import java.util.List;

/** E∧: from A ∧ B, A or B. */
final class AndEliminationRule implements RuleValidator {
  @Override
  public List<EngineError> validate(ProofContext c, int i) {
    List<EngineError> errors = new ArrayList<>();
    var refs = c.accessible(i, errors);
    if (refs.isEmpty()) {
      return errors;
    }
    Formula ref = refs.get().getFirst();
    Formula f = c.lines.get(i).formula();
    if (!(ref instanceof And and)) {
      return List.of(
          EngineError.of(
              ErrorCode.RULE_NOT_APPLICABLE,
              "E∧ se aplica a una conjunción y "
                  + canonical(ref)
                  + " no lo es"
                  + (ref instanceof Implies
                      ? " (es una implicación: → tiene menos prioridad que ∧)"
                      : ref instanceof Not ? " (es una negación)" : "")));
    }
    if (and.left().equals(f) || and.right().equals(f)) {
      return List.of();
    }
    return List.of(
        EngineError.of(
            ErrorCode.RULE_NOT_APPLICABLE,
            "E∧ solo da uno de los conjuntandos de "
                + canonical(ref)
                + ": "
                + canonical(and.left())
                + " o "
                + canonical(and.right())));
  }
}
