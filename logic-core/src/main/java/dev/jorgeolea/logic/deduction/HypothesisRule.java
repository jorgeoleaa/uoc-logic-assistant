package dev.jorgeolea.logic.deduction;

import dev.jorgeolea.logic.syntax.*;
import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.ErrorCode;
import java.util.List;

/** H: opens a subproof; any formula may be assumed. Placement is checked by the verifier. */
final class HypothesisRule implements RuleValidator {
  @Override
  public List<EngineError> validate(ProofContext c, int i) {
    return c.lines.get(i).level() == 0
        ? List.of(
            EngineError.of(
                ErrorCode.BAD_SUBPROOF_CLOSE,
                "Una hipótesis abre una subdeducción: escríbela con un nivel más de sangría (|)"))
        : List.of();
  }
}
