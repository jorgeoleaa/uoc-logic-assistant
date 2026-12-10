package dev.jorgeolea.logic.deduction;

import static dev.jorgeolea.logic.syntax.Formulas.*;
import static org.assertj.core.api.Assertions.assertThat;

import dev.jorgeolea.logic.trace.ErrorCode;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProofParserTest {

  @Test
  void readsNumberLevelFormulaRuleAndReferences() {
    List<ProofLine> lines =
        ProofParser.parse(
                """
                1  P → Q      P
                2  ¬Q         P
                3  | P        H
                4  | Q        E→ 3, 1
                5  | ¬Q       it 2
                6  ¬P         I¬ 3, 4, 5
                """)
            .toOptional()
            .orElseThrow();

    assertThat(lines).hasSize(6);
    assertThat(lines.get(0)).isEqualTo(new ProofLine(1, 0, implies(P, Q), Rule.PREMISE, List.of()));
    assertThat(lines.get(3)).isEqualTo(new ProofLine(4, 1, Q, Rule.IMPLIES_ELIM, List.of(3, 1)));
    assertThat(lines.get(5).refs()).containsExactly(3, 4, 5);
  }

  @Test
  void nestedLevelsAndAsciiRuleNames() {
    List<ProofLine> lines =
        ProofParser.parse(
                """
                1  | | P & Q   H
                2  | | P       E& 1
                3  | | P | Q   I| 2
                """)
            .toOptional()
            .orElseThrow();

    assertThat(lines).extracting(ProofLine::level).containsExactly(2, 2, 2);
    assertThat(lines)
        .extracting(ProofLine::rule)
        .containsExactly(Rule.HYPOTHESIS, Rule.AND_ELIM, Rule.OR_INTRO);
    assertThat(lines.get(2).formula()).isEqualTo(or(P, Q));
  }

  @Test
  void anAtomNamedLikeARuleIsStillAFormula() {
    List<ProofLine> lines = ProofParser.parse("1  P  P\n2  H  H").toOptional().orElseThrow();

    assertThat(lines.get(0).formula()).isEqualTo(P);
    assertThat(lines.get(1).formula()).isEqualTo(atom('H'));
  }

  @Test
  void malformedLineIsAUserError() {
    var result = ProofParser.parse("1  P → Q");

    assertThat(result.isOk()).isFalse();
    assertThat(result.errors().getFirst().code()).isEqualTo(ErrorCode.MALFORMED_LINE);
  }

  @Test
  void badFormulaReportsTheLine() {
    var result = ProofParser.parse("1  P ∧ ∧ Q  P");

    assertThat(result.isOk()).isFalse();
    assertThat(result.errors().getFirst().message()).startsWith("Línea 1");
  }
}
