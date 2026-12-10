package dev.jorgeolea.logic.deduction;

import static dev.jorgeolea.logic.deduction.ProofTestSupport.basic;
import static dev.jorgeolea.logic.deduction.ProofTestSupport.codes;
import static dev.jorgeolea.logic.deduction.ProofTestSupport.full;
import static org.assertj.core.api.Assertions.assertThat;

import dev.jorgeolea.logic.trace.ErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Derived rules, deductive equivalences (ED) and theorems (TE): only in full mode. */
class DerivedRulesTest {

  @ParameterizedTest(name = "{0}")
  @CsvSource(
      delimiter = ';',
      value = {
        "SH;  P → Q, Q → R ∴ P → R;  1 P → Q P\\n2 Q → R P\\n3 P → R SH 1, 2",
        "QS;  P, ¬P ∴ R;             1 P P\\n2 ¬P P\\n3 R QS 1, 2",
        "SD;  P ∨ Q, ¬P ∴ Q;         1 P ∨ Q P\\n2 ¬P P\\n3 Q SD 1, 2",
        "SD;  P ∨ Q, ¬Q ∴ P;         1 P ∨ Q P\\n2 ¬Q P\\n3 P SD 2, 1",
        "MT;  P → Q, ¬Q ∴ ¬P;        1 P → Q P\\n2 ¬Q P\\n3 ¬P MT 1, 2",
        "Res; P ∨ Q, ¬P ∨ R ∴ Q ∨ R; 1 P ∨ Q P\\n2 ¬P ∨ R P\\n3 Q ∨ R Res 1, 2",
      })
  void acceptedInFullMode(String rule, String argument, String proof) {
    String text = proof.replace("\\n", "\n");
    assertThat(full(argument, text).valid()).as(rule).isTrue();
    assertThat(codes(basic(argument, text), 3))
        .as(rule)
        .containsExactly(ErrorCode.RULE_NOT_ALLOWED);
  }

  @Test
  void doubleNegationIsImplicitAsInTheSolucionario() {
    assertThat(full("¬C → ¬S, S ∴ C", "1 ¬C → ¬S P\n2 S P\n3 C MT 1, 2").valid()).isTrue();
    assertThat(full("¬A ∨ ¬C, A ∴ ¬C", "1 ¬A ∨ ¬C P\n2 A P\n3 ¬C SD 1, 2").valid()).isTrue();
  }

  @Test
  void modusTollensMisapplied() {
    var v = full("P → Q, ¬P ∴ ¬Q", "1 P → Q P\n2 ¬P P\n3 ¬Q MT 1, 2");
    assertThat(codes(v, 3)).containsExactly(ErrorCode.RULE_NOT_APPLICABLE);
  }

  @Test
  void disjunctiveSyllogismNeedsTheNegatedDisjunct() {
    var v = full("P ∨ Q, R ∴ Q", "1 P ∨ Q P\n2 R P\n3 Q SD 1, 2");
    assertThat(codes(v, 3)).containsExactly(ErrorCode.RULE_NOT_APPLICABLE);
  }

  @ParameterizedTest(name = "ED {0}")
  @CsvSource(
      delimiter = ';',
      value = {
        "¬¬P ∴ P",
        "P → Q ∴ ¬Q → ¬P",
        "P → Q ∴ ¬P ∨ Q",
        "¬(P → Q) ∴ P ∧ ¬Q",
        "¬(P ∨ Q) ∴ ¬P ∧ ¬Q",
        "¬(P ∧ Q) ∴ ¬P ∨ ¬Q",
        "P ∧ Q → R ∴ P → (Q → R)",
        "P → (Q → R) ∴ P ∧ Q → R",
        "¬P ∨ ¬Q ∴ ¬(P ∧ Q)",
      })
  void eachDeductiveEquivalence(String argument) {
    var parts = argument.split(" ∴ ");
    String proof = "1 " + parts[0] + " P\n2 " + parts[1] + " ED 1";
    assertThat(full(argument, proof).valid()).isTrue();
  }

  @Test
  void equivalenceOnASubformula() {
    assertThat(full("R ∧ ¬¬P ∴ R ∧ P", "1 R ∧ ¬¬P P\n2 R ∧ P ED 1").valid()).isTrue();
    assertThat(
            full("S ∨ ¬(P ∨ Q) ∴ S ∨ (¬P ∧ ¬Q)", "1 S ∨ ¬(P ∨ Q) P\n2 S ∨ (¬P ∧ ¬Q) ED 1").valid())
        .isTrue();
  }

  @Test
  void equivalenceThatIsNotOneOfTheSeven() {
    var v = full("P ∧ Q ∴ Q ∧ P", "1 P ∧ Q P\n2 Q ∧ P ED 1");
    assertThat(codes(v, 2)).containsExactly(ErrorCode.RULE_NOT_APPLICABLE);
  }

  @Test
  void theoremsAreTautologies() {
    assertThat(full("∴ P ∨ ¬P", "1 P ∨ ¬P TE").valid()).isTrue();
    assertThat(full("Q ∴ Q ∧ ¬(P ∧ ¬P)", "1 Q P\n2 ¬(P ∧ ¬P) TE\n3 Q ∧ ¬(P ∧ ¬P) I∧ 1, 2").valid())
        .isTrue();
    var v = full("∴ P → Q", "1 P → Q TE");
    assertThat(codes(v, 1)).containsExactly(ErrorCode.RULE_NOT_APPLICABLE);
    assertThat(codes(basic("∴ P ∨ ¬P", "1 P ∨ ¬P TE"), 1))
        .containsExactly(ErrorCode.RULE_NOT_ALLOWED);
  }

  @ParameterizedTest(name = "ED {0}")
  @CsvSource(
      delimiter = ';',
      value = {"¬Q → ¬P ∴ P → Q", "P ∧ ¬Q ∴ ¬(P → Q)", "¬P ∧ ¬Q ∴ ¬(P ∨ Q)", "¬P ∨ Q ∴ P → Q"})
  void deductiveEquivalencesRightToLeft(String argument) {
    var parts = argument.split(" ∴ ");
    String proof = "1 " + parts[0] + " P\n2 " + parts[1] + " ED 1";
    assertThat(full(argument, proof).valid()).isTrue();
  }
}
