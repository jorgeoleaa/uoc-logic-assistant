package dev.jorgeolea.logic.deduction;

import static dev.jorgeolea.logic.deduction.ProofTestSupport.basic;
import static dev.jorgeolea.logic.deduction.ProofTestSupport.codes;
import static org.assertj.core.api.Assertions.assertThat;

import dev.jorgeolea.logic.trace.ErrorCode;
import org.junit.jupiter.api.Test;

class ProofVerifierTest {

  @Test
  void premisesMustBeThoseOfTheArgument() {
    var v = basic("P ∴ P", "1 Q P\n2 P it 1");
    assertThat(codes(v, 1)).containsExactly(ErrorCode.RULE_NOT_APPLICABLE);
  }

  @Test
  void conclusionMustAppearInTheMainScope() {
    var v = basic("P → Q ∴ Q", "1 P → Q P\n2 | P H\n3 | Q E→ 2, 1");
    assertThat(v.valid()).isFalse();
    assertThat(v.errors())
        .extracting(e -> e.code())
        .containsExactly(ErrorCode.CONCLUSION_NOT_REACHED);
    assertThat(v.lines()).allMatch(ProofLineVerdict::correct);
  }

  @Test
  void aSubproofClosesOnlyWithIImpliesINotOrEOr() {
    var v = basic("Q ∴ Q", "1 Q P\n2 | P H\n3 Q it 1");
    assertThat(codes(v, 3)).containsExactly(ErrorCode.BAD_SUBPROOF_CLOSE);
  }

  @Test
  void usingAClosedSubproofAfterAnImplicitClose() {
    var v =
        basic(
            "A → B, A ∴ A ∧ B",
            """
            1 A → B P
            2 A P
            3 | A H
            4 | B E→ 1, 3
            5 A ∧ B I∧ 3, 4
            """);
    assertThat(codes(v, 5))
        .contains(ErrorCode.INACCESSIBLE_REFERENCE, ErrorCode.BAD_SUBPROOF_CLOSE);
  }

  @Test
  void referencesToMissingOrLaterLines() {
    var v = basic("P ∴ P", "1 P P\n2 P it 3");
    assertThat(codes(v, 2)).containsExactly(ErrorCode.WRONG_REFERENCES);
  }

  @Test
  void derivedRulesAreNotAllowedInBasicMode() {
    var v = basic("P → Q, ¬Q ∴ ¬P", "1 P → Q P\n2 ¬Q P\n3 ¬P MT 1, 2");
    assertThat(codes(v, 3)).containsExactly(ErrorCode.RULE_NOT_ALLOWED);
  }

  @Test
  void traceHasOneStepPerLine() {
    var result =
        dev.jorgeolea.logic.deduction.ProofVerifier.verify(
            dev.jorgeolea.logic.syntax.Parser.parseArgument("P, Q ∴ P ∧ Q")
                .toOptional()
                .orElseThrow(),
            "1 P P\n2 Q P\n3 P ∧ Q I∧ 1, 2",
            Mode.BASIC);
    assertThat(result.steps()).hasSize(3);
    assertThat(result.steps().getLast().rule()).isEqualTo("I∧ 1, 2");
  }

  @Test
  void aSiblingHypothesisOnlyServesEOr() {
    var v = ProofTestSupport.full("∴ Q → Q", "1 | P H\n2 | Q H\n3 Q → Q I→ 2, 2");
    assertThat(codes(v, 3)).contains(ErrorCode.BAD_SUBPROOF_CLOSE);
  }

  @Test
  void eOrReferencesTheEndOfEachCase() {
    var v =
        ProofTestSupport.full(
            "P ∨ Q, R ∴ R",
            """
            1 P ∨ Q P
            2 R P
            3 | P H
            4 | R it 2
            5 | Q H
            6 | R it 2
            7 R E∨ 1, 2, 2
            """);
    assertThat(codes(v, 7)).isNotEmpty();
  }

  @Test
  void iImpliesNeedsBInsideTheSubproof() {
    var v = ProofTestSupport.full("Q ∴ P → Q", "1 Q P\n2 | P H\n3 P → Q I→ 2, 1");
    assertThat(codes(v, 3)).isNotEmpty();
  }
}
