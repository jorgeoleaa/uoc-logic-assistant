package dev.jorgeolea.logic.deduction;

import dev.jorgeolea.logic.syntax.*;
import dev.jorgeolea.logic.trace.EngineError;
import java.util.List;

/** QS: A, ¬A ⊢ B, with B any formula. */
final class QuodlibetRule implements RuleValidator {
  @Override
  public List<EngineError> validate(ProofContext c, int i) {
    return Complements.check(c, i, (x, y, f) -> Complements.complementary(x, y), "A, ¬A ⊢ B");
  }
}
