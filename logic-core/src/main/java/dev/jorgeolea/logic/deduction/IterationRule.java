package dev.jorgeolea.logic.deduction;

import static dev.jorgeolea.logic.syntax.Printer.canonical;

import dev.jorgeolea.logic.syntax.*;
import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.ErrorCode;
import java.util.ArrayList;
import java.util.List;

/** it: repeats an accessible line, never moving it outwards. */
final class IterationRule implements RuleValidator {
  @Override
  public List<EngineError> validate(ProofContext c, int i) {
    List<EngineError> errors = new ArrayList<>();
    var refs = c.accessible(i, errors);
    if (refs.isEmpty()) {
      return errors;
    }
    Formula ref = refs.get().getFirst();
    Formula f = c.lines.get(i).formula();
    if (ref.equals(f)) {
      return List.of();
    }
    return List.of(
        ProofContext.notFreeOr(
            f,
            refs.get(),
            EngineError.of(
                ErrorCode.RULE_NOT_APPLICABLE, "it copia la línea entera: " + canonical(ref))));
  }
}
