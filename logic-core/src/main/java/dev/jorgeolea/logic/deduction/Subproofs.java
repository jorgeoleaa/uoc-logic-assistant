package dev.jorgeolea.logic.deduction;

import dev.jorgeolea.logic.syntax.*;
import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.ErrorCode;
import java.util.List;

/** Checks shared by the rules that close subproofs. */
final class Subproofs {
  private Subproofs() {}

  static boolean isHypothesis(ProofContext c, Scope s, int number, List<EngineError> errors) {
    if (c.index(number).orElse(-1) != s.hypothesis) {
      errors.add(
          EngineError.of(
              ErrorCode.RULE_NOT_APPLICABLE,
              "La primera referencia tiene que ser la hipótesis de la subdeducción que se cierra, "
                  + c.lines.get(s.hypothesis).number()));
      return false;
    }
    return true;
  }

  /**
   * The line is accessible from inside the subproof: in it or in an enclosing scope, never in a
   * closed or sibling subproof. The solucionario uses outer lines directly (uoc-14f, I¬ with ¬B
   * from the enclosing scope).
   */
  static boolean accessibleFrom(ProofContext c, Scope s, int number, List<EngineError> errors) {
    int index = c.index(number).orElse(-1);
    if (index < 0 || index > s.last || !c.scope(index).isAncestorOrSelfOf(s)) {
      errors.add(
          EngineError.of(
              ErrorCode.INACCESSIBLE_REFERENCE,
              "La línea "
                  + number
                  + " no es accesible desde la subdeducción que empieza en la "
                  + c.lines.get(s.hypothesis).number()));
      return false;
    }
    return true;
  }

  /** The line is in the subproof itself (B of I→ must be reached inside it). */
  static boolean inside(ProofContext c, Scope s, int number, List<EngineError> errors) {
    int index = c.index(number).orElse(-1);
    if (index < 0 || c.scope(index) != s) {
      errors.add(
          EngineError.of(
              ErrorCode.RULE_NOT_APPLICABLE,
              "La línea "
                  + number
                  + " tiene que estar dentro de la subdeducción que empieza en la "
                  + c.lines.get(s.hypothesis).number()
                  + " (usa it para traer una línea de fuera)"));
      return false;
    }
    return true;
  }

  /** The line is the last one of the subproof (the end of each case of E∨). */
  static boolean last(ProofContext c, Scope s, int number, List<EngineError> errors) {
    if (c.index(number).orElse(-1) != s.last) {
      errors.add(
          EngineError.of(
              ErrorCode.RULE_NOT_APPLICABLE,
              "E∨ cita el final de cada subdeducción: la de la línea "
                  + c.lines.get(s.hypothesis).number()
                  + " acaba en la "
                  + c.lines.get(s.last).number()));
      return false;
    }
    return true;
  }
}
