package dev.jorgeolea.logic.semantics;

import dev.jorgeolea.logic.syntax.And;
import dev.jorgeolea.logic.syntax.Atom;
import dev.jorgeolea.logic.syntax.Bottom;
import dev.jorgeolea.logic.syntax.Formula;
import dev.jorgeolea.logic.syntax.Implies;
import dev.jorgeolea.logic.syntax.Not;
import dev.jorgeolea.logic.syntax.Or;
import dev.jorgeolea.logic.syntax.Top;

/** Truth value of a formula under an interpretation. */
public final class Evaluator {

  private Evaluator() {}

  public static boolean evaluate(Formula f, Interpretation i) {
    return switch (f) {
      case Atom a -> i.value(a);
      case Top t -> true;
      case Bottom b -> false;
      case Not n -> !evaluate(n.operand(), i);
      case And a -> evaluate(a.left(), i) && evaluate(a.right(), i);
      case Or o -> evaluate(o.left(), i) || evaluate(o.right(), i);
      case Implies m -> !evaluate(m.left(), i) || evaluate(m.right(), i);
    };
  }
}
