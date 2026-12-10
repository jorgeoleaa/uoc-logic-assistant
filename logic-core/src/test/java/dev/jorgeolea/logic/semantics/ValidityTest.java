package dev.jorgeolea.logic.semantics;

import static org.assertj.core.api.Assertions.assertThat;

import dev.jorgeolea.logic.syntax.Argument;
import dev.jorgeolea.logic.syntax.Parser;
import org.junit.jupiter.api.Test;

class ValidityTest {

  private static ValidityVerdict check(String text) {
    Argument argument = Parser.parseArgument(text).toOptional().orElseThrow();
    return Semantics.standard().validity(argument).toOptional().orElseThrow();
  }

  @Test
  void modusTollensIsValid() {
    ValidityVerdict v = check("P → Q, ¬Q ∴ ¬P");

    assertThat(v.valid()).isTrue();
    assertThat(v.counterexamples()).isEmpty();
    assertThat(v.inconsistentPremises()).isFalse();
  }

  @Test
  void affirmingTheConsequentHasOneCounterexample() {
    ValidityVerdict v = check("P → Q, Q ∴ P");

    assertThat(v.valid()).isFalse();
    assertThat(v.counterexamples())
        .extracting(Interpretation::toString)
        .containsExactly("P=F, Q=V");
  }

  @Test
  void allCounterexamplesInRowOrder() {
    assertThat(check("P ∨ Q ∴ P ∧ Q").counterexamples())
        .extracting(Interpretation::toString)
        .containsExactly("P=V, Q=F", "P=F, Q=V");
  }

  @Test
  void inconsistentPremisesMakeAnyConclusionValid() {
    ValidityVerdict v = check("P, ¬P ∴ Q");

    assertThat(v.valid()).isTrue();
    assertThat(v.inconsistentPremises()).isTrue();
  }

  @Test
  void atomsPremisesFirstThenConclusion() {
    assertThat(check("B → S, S → D ∴ B → D").table().atoms())
        .extracting(a -> String.valueOf(a.name()))
        .containsExactly("B", "S", "D");
  }

  @Test
  void withoutPremisesValidMeansTheorem() {
    assertThat(check("∴ P ∨ ¬P").valid()).isTrue();
    assertThat(check("∴ P").valid()).isFalse();
  }

  @Test
  void premiseAndConclusionColumnsAreMarked() {
    ValidityVerdict v = check("P → Q, ¬Q ∴ ¬P");

    assertThat(v.premiseColumns()).hasSize(2);
    assertThat(v.table().columns().get(v.conclusionColumn()).toString()).isEqualTo("¬P");
  }

  @Test
  void traceNamesInconsistency() {
    var result =
        Semantics.standard().validity(Parser.parseArgument("P, ¬P ∴ Q").toOptional().orElseThrow());

    assertThat(result.steps())
        .anySatisfy(s -> assertThat(s.description()).contains("inconsistentes"));
  }
}
