package dev.jorgeolea.logic.deduction;

import dev.jorgeolea.logic.syntax.*;
import dev.jorgeolea.logic.trace.EngineError;
import java.util.List;

/** MT: A → B, ¬B ⊢ ¬A. */
final class ModusTollensRule implements RuleValidator {
  @Override
  public List<EngineError> validate(ProofContext c, int i) {
    return Complements.check(
        c,
        i,
        (x, y, f) ->
            x instanceof Implies imp
                && Complements.complementary(y, imp.right())
                && Complements.complementary(f, imp.left()),
        "A → B, ¬B ⊢ ¬A");
  }
}
