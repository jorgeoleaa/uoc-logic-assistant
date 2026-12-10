package dev.jorgeolea.logic.semantics;

import static org.assertj.core.api.Assertions.assertThat;

import dev.jorgeolea.logic.syntax.Formula;
import dev.jorgeolea.logic.syntax.Parser;
import org.junit.jupiter.api.Test;

class EquivalenceTest {

  private static Formula f(String text) {
    return Parser.parseFormula(text).toOptional().orElseThrow();
  }

  private static EquivalenceVerdict check(String a, String b) {
    return Semantics.standard().equivalence(f(a), f(b)).toOptional().orElseThrow();
  }

  @Test
  void exportation() {
    EquivalenceVerdict v = check("P → (Q → R)", "P ∧ Q → R");

    assertThat(v.equivalent()).isTrue();
    assertThat(v.distinguishing()).isEmpty();
  }

  @Test
  void notEquivalentGivesTheFirstDistinguishingInterpretation() {
    EquivalenceVerdict v = check("P → Q", "Q → P");

    assertThat(v.equivalent()).isFalse();
    assertThat(v.distinguishing().orElseThrow().toString()).isEqualTo("P=V, Q=F");
  }

  @Test
  void atomsOfBothSidesLeftFirst() {
    EquivalenceVerdict v = check("Q ∨ ¬Q", "P ∨ ¬P");

    assertThat(v.equivalent()).isTrue();
    assertThat(v.table().atoms()).extracting(a -> a.name()).containsExactly('Q', 'P');
    assertThat(v.leftValues()).hasSize(4).containsOnly(true);
  }
}
