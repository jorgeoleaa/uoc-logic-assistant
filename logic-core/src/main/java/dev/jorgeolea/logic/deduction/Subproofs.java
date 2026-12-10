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

  static boolean directlyIn(ProofContext c, Scope s, int number, List<EngineError> errors) {
    int index = c.index(number).orElse(-1);
    if (index < 0 || c.scope(index) != s) {
      errors.add(
          EngineError.of(
              ErrorCode.INACCESSIBLE_REFERENCE,
              "La línea "
                  + number
                  + " tiene que estar dentro de la subdeducción que empieza en la "
                  + c.lines.get(s.hypothesis).number()));
      return false;
    }
    return true;
  }
}
