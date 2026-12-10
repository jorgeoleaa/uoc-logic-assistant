package dev.jorgeolea.logic.deduction;

import dev.jorgeolea.logic.syntax.Parser;
import dev.jorgeolea.logic.trace.ErrorCode;
import java.util.List;

final class ProofTestSupport {

  private ProofTestSupport() {}

  static ProofVerdict verify(String argument, String proof, Mode mode) {
    return ProofVerifier.verify(
            Parser.parseArgument(argument).toOptional().orElseThrow(), proof, mode)
        .toOptional()
        .orElseThrow();
  }

  static ProofVerdict basic(String argument, String proof) {
    return verify(argument, proof, Mode.BASIC);
  }

  static ProofVerdict full(String argument, String proof) {
    return verify(argument, proof, Mode.FULL);
  }

  /** Error codes of one line. */
  static List<ErrorCode> codes(ProofVerdict v, int line) {
    return v.lines().stream()
        .filter(l -> l.number() == line)
        .flatMap(l -> l.errors().stream())
        .map(e -> e.code())
        .toList();
  }
}
