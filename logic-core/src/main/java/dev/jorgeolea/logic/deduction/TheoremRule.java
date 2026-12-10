package dev.jorgeolea.logic.deduction;

import dev.jorgeolea.logic.syntax.*;
import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.ErrorCode;
import java.util.ArrayList;
import java.util.List;

/** TE: a theorem, accepted when it is a tautology (tautology ⇔ theorem). No references. */
final class TheoremRule implements RuleValidator {
  @Override
  public List<EngineError> validate(ProofContext c, int i) {
    List<EngineError> errors = new ArrayList<>();
    if (c.accessible(i, errors).isEmpty()) {
      return errors;
    }
    Formula f = c.lines.get(i).formula();
    var table = dev.jorgeolea.logic.semantics.Semantics.standard().truthTable(f);
    if (!table.isOk()) {
      return table.errors();
    }
    return table.toOptional().orElseThrow().classification()
            == dev.jorgeolea.logic.semantics.Classification.TAUTOLOGY
        ? List.of()
        : List.of(
            EngineError.of(
                ErrorCode.RULE_NOT_APPLICABLE,
                Printer.canonical(f) + " no es una tautología, así que no es un teorema"));
  }
}
