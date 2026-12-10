package dev.jorgeolea.logic.resolution;

import static dev.jorgeolea.logic.resolution.ResolutionTestSupport.clause;
import static org.assertj.core.api.Assertions.assertThat;

import dev.jorgeolea.logic.normalform.Clause;
import org.junit.jupiter.api.Test;

class ResolutionRuleTest {

  @Test
  void resolventKeepsTheRestOfTheFirstThenTheSecond() {
    assertThat(Resolver.resolvents(clause("A ∨ B"), clause("¬A ∨ C")))
        .extracting(Clause::toString)
        .containsExactly("B ∨ C");
  }

  @Test
  void repeatedLiteralsAppearOnce() {
    assertThat(Resolver.resolvents(clause("P ∨ ¬Q"), clause("P ∨ Q")))
        .extracting(Clause::toString)
        .containsExactly("P");
  }

  @Test
  void complementaryUnitsGiveTheEmptyClause() {
    assertThat(Resolver.resolvents(clause("A"), clause("¬A"))).containsExactly(Clause.EMPTY);
  }

  @Test
  void twoComplementaryPairsGiveOnlyTautologiesWhichAreDiscarded() {
    // Eliminating one pair leaves the other: A ∨ ¬A is a theorem and is discarded.
    assertThat(Resolver.resolvents(clause("A ∨ B"), clause("¬A ∨ ¬B"))).isEmpty();
  }

  @Test
  void noComplementaryPairNoResolvent() {
    assertThat(Resolver.resolvents(clause("A ∨ B"), clause("A ∨ C"))).isEmpty();
  }
}
