package dev.jorgeolea.logic.deduction;

import dev.jorgeolea.logic.syntax.*;
import dev.jorgeolea.logic.trace.EngineError;
import java.util.List;

/** SD: A ∨ B, ¬A ⊢ B (and A ∨ B, ¬B ⊢ A). */
final class DisjunctiveSyllogismRule implements RuleValidator {
  @Override
  public List<EngineError> validate(ProofContext c, int i) {
    return Complements.check(
        c,
        i,
        (x, y, f) ->
            x instanceof Or or
                && ((Complements.complementary(y, or.left()) && f.equals(or.right()))
                    || (Complements.complementary(y, or.right()) && f.equals(or.left()))),
        "A ∨ B, ¬A ⊢ B");
  }
}
