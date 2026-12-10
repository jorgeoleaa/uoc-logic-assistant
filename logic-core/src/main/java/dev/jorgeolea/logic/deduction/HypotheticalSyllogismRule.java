package dev.jorgeolea.logic.deduction;

import dev.jorgeolea.logic.syntax.*;
import dev.jorgeolea.logic.trace.EngineError;
import java.util.List;

/** SH: A → B, B → C ⊢ A → C. */
final class HypotheticalSyllogismRule implements RuleValidator {
  @Override
  public List<EngineError> validate(ProofContext c, int i) {
    return Complements.check(
        c,
        i,
        (x, y, f) ->
            x instanceof Implies ab
                && y instanceof Implies bc
                && ab.right().equals(bc.left())
                && f.equals(new Implies(ab.left(), bc.right())),
        "A → B, B → C ⊢ A → C");
  }
}
