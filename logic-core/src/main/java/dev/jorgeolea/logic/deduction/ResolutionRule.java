package dev.jorgeolea.logic.deduction;

import dev.jorgeolea.logic.syntax.*;
import dev.jorgeolea.logic.trace.EngineError;
import java.util.List;

/** Res: A ∨ B, ¬A ∨ C ⊢ B ∨ C, eliminating one complementary pair. */
final class ResolutionRule implements RuleValidator {
  @Override
  public List<EngineError> validate(ProofContext c, int i) {
    return Complements.check(c, i, ResolutionRule::resolves, "A ∨ B, ¬A ∨ C ⊢ B ∨ C");
  }

  private static boolean resolves(Formula x, Formula y, Formula f) {
    if (!(x instanceof Or a) || !(y instanceof Or b)) {
      return false;
    }
    Formula[][] pairs = {{a.left(), a.right()}, {a.right(), a.left()}};
    Formula[][] others = {{b.left(), b.right()}, {b.right(), b.left()}};
    for (Formula[] p : pairs) {
      for (Formula[] q : others) {
        if (Complements.complementary(p[0], q[0])
            && (f.equals(new Or(p[1], q[1])) || f.equals(new Or(q[1], p[1])))) {
          return true;
        }
      }
    }
    return false;
  }
}
