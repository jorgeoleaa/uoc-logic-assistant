package dev.jorgeolea.logic.deduction;

import dev.jorgeolea.logic.syntax.*;
import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.ErrorCode;
import java.util.ArrayList;
import java.util.List;

/** Shared checks of the derived rules. */
final class Complements {
  private Complements() {}

  /** A scheme with two premises and a result. */
  @FunctionalInterface
  interface Scheme {
    boolean matches(Formula first, Formula second, Formula result);
  }

  /**
   * A and ¬A are complementary in either direction: the solucionario applies MT and SD with the
   * double negation left implicit (from ¬C → ¬S and S it writes C, not ¬¬C).
   */
  static boolean complementary(Formula a, Formula b) {
    return a.equals(new Not(b)) || b.equals(new Not(a));
  }

  /** Checks a two-reference rule against its scheme, with the references in either order. */
  static List<EngineError> check(ProofContext c, int i, Scheme scheme, String text) {
    List<EngineError> errors = new ArrayList<>();
    var refs = c.accessible(i, errors);
    if (refs.isEmpty()) {
      return errors;
    }
    Formula a = refs.get().get(0);
    Formula b = refs.get().get(1);
    Formula f = c.lines.get(i).formula();
    if (scheme.matches(a, b, f) || scheme.matches(b, a, f)) {
      return List.of();
    }
    return List.of(
        EngineError.of(
            ErrorCode.RULE_NOT_APPLICABLE,
            c.lines.get(i).rule().symbol() + " no encaja con las líneas indicadas: " + text));
  }
}
