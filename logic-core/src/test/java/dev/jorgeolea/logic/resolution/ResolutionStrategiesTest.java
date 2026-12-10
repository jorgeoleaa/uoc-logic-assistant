package dev.jorgeolea.logic.resolution;

import static dev.jorgeolea.logic.resolution.ResolutionTestSupport.argument;
import static dev.jorgeolea.logic.resolution.ResolutionTestSupport.asSets;
import static dev.jorgeolea.logic.resolution.ResolutionTestSupport.clauses;
import static org.assertj.core.api.Assertions.assertThat;

import dev.jorgeolea.logic.normalform.Clause;
import dev.jorgeolea.logic.trace.Step;
import java.util.List;
import org.junit.jupiter.api.Test;

class ResolutionStrategiesTest {

  private static ResolutionResult run(String text, Strategy strategy, boolean simplify) {
    return Resolution.standard()
        .prove(argument(text), strategy, simplify)
        .toOptional()
        .orElseThrow();
  }

  @Test
  void clauseSetIsPremisesThenNegatedConclusion() {
    ResolutionResult r = run("K → L, L → M ∴ K → M", Strategy.GENERAL, false);

    assertThat(r.clauses())
        .extracting(Clause::toString)
        .containsExactly("¬K ∨ L", "¬L ∨ M", "K", "¬M");
    assertThat(r.supportSet()).extracting(Clause::toString).containsExactly("K", "¬M");
  }

  @Test
  void generalMethodFindsTheEmptyClause() {
    ResolutionResult r = run("K → L, L → M ∴ K → M", Strategy.GENERAL, false);

    assertThat(r.valid()).isTrue();
    assertThat(r.derivation().getLast().clause()).isEqualTo(Clause.EMPTY);
    assertThat(r.inconsistentPremises()).isFalse();
  }

  @Test
  void generalMethodWithoutEmptyClauseIsNotValid() {
    ResolutionResult r = run("K → L ∴ L → K", Strategy.GENERAL, false);

    assertThat(r.valid()).isFalse();
    assertThat(r.derivation()).noneMatch(l -> l.clause().isEmpty());
  }

  @Test
  void derivationListsTheInitialClausesFirstThenResolventsWithTheirParents() {
    ResolutionResult r = run("P → Q, P ∴ Q", Strategy.GENERAL, false);

    assertThat(r.derivation())
        .extracting(DerivationLine::toString)
        .containsExactly("1  ¬P ∨ Q  S", "2  P  S", "3  ¬Q  S", "4  Q  R 1, 2", "5  □  R 3, 4");
  }

  @Test
  void linearResolutionEliminatesTheRightmostLiteralOfEachTrunkClause() {
    ResolutionResult r = run("¬P → Q, (¬P ∧ ¬Q) ∨ R, Q → ¬R ∴ P ∧ R", Strategy.LINEAR, false);

    assertThat(r.valid()).isTrue();
    List<DerivationLine> resolvents =
        r.derivation().stream()
            .filter(l -> l.origin() instanceof DerivationLine.Origin.Resolvent)
            .toList();
    for (int i = 1; i < resolvents.size(); i++) {
      var origin = (DerivationLine.Origin.Resolvent) resolvents.get(i).origin();
      assertThat(origin.trunk()).isEqualTo(resolvents.get(i - 1).number());
    }
  }

  @Test
  void linearResolutionBacktracksAndRecordsRevokedDecisions() {
    // Starting from A, the first lateral leads to a dead end; the search must revoke that choice.
    ResolutionResult r =
        Resolution.standard()
            .refute(clauses("A", "¬A ∨ B", "¬A ∨ C", "¬B ∨ D", "¬C"), List.of(), Strategy.LINEAR)
            .toOptional()
            .orElseThrow();

    assertThat(r.valid()).isTrue();
    assertThat(r.revokedDecisions()).isNotEmpty();
    assertThat(r.revokedDecisions().getFirst().description()).contains("¬A ∨ B");
  }

  @Test
  void supportSetStartsFromTheNegatedConclusion() {
    ResolutionResult r = run("M ∨ V → F, F → M ∴ ¬M → ¬V", Strategy.SUPPORT_SET, false);

    assertThat(r.valid()).isTrue();
    var first =
        r.derivation().stream()
            .filter(l -> l.origin() instanceof DerivationLine.Origin.Resolvent)
            .findFirst()
            .orElseThrow();
    var trunk = r.derivation().get(((DerivationLine.Origin.Resolvent) first.origin()).trunk() - 1);
    assertThat(asSets(r.supportSet())).contains(new java.util.HashSet<>(trunk.clause().literals()));
  }

  @Test
  void supportSetDetectsInconsistentPremises() {
    ResolutionResult r = run("P, ¬P ∴ Q", Strategy.SUPPORT_SET, false);

    assertThat(r.valid()).isTrue();
    assertThat(r.inconsistentPremises()).isTrue();
  }

  @Test
  void generalDetectsInconsistentPremises() {
    assertThat(run("P ∧ ¬P ∴ Q", Strategy.GENERAL, false).inconsistentPremises()).isTrue();
  }

  @Test
  void pureLiteralRemovesClauses() {
    ResolutionResult r = run("P → Q, R ∨ S ∴ ¬P ∨ Q", Strategy.GENERAL, true);

    assertThat(r.clauses()).extracting(Clause::toString).doesNotContain("R ∨ S");
    assertThat(r.steps()).anySatisfy(s -> assertThat(s.rule()).isEqualTo("Literal puro"));
  }

  @Test
  void subsumptionRemovesTheLargerClause() {
    ResolutionResult r =
        Resolution.standard()
            .refute(clauses("P", "P ∨ Q", "¬P"), List.of(), Strategy.GENERAL, true)
            .toOptional()
            .orElseThrow();

    assertThat(r.clauses()).extracting(Clause::toString).containsExactly("P", "¬P");
    assertThat(r.steps()).extracting(Step::rule).contains("Subsunción");
  }

  @Test
  void tautologiesAndRepeatedClausesAreIgnored() {
    ResolutionResult r =
        Resolution.standard()
            .refute(clauses("P ∨ ¬P", "Q", "Q", "¬Q"), List.of(), Strategy.GENERAL)
            .toOptional()
            .orElseThrow();

    assertThat(r.clauses()).extracting(Clause::toString).containsExactly("Q", "¬Q");
    assertThat(r.valid()).isTrue();
  }

  @Test
  void eachLinearStepResolvesOnTheRightmostLiteralOfTheTrunk() {
    ResolutionResult r = run("¬P → Q, (¬P ∧ ¬Q) ∨ R, Q → ¬R ∴ P ∧ R", Strategy.LINEAR, false);
    var byNumber = new java.util.HashMap<Integer, Clause>();
    r.derivation().forEach(l -> byNumber.put(l.number(), l.clause()));

    for (DerivationLine line : r.derivation()) {
      if (line.origin() instanceof DerivationLine.Origin.Resolvent(int trunk, int lateral)) {
        var rightmost = byNumber.get(trunk).literals().getLast();
        assertThat(byNumber.get(lateral).contains(rightmost.complement()))
            .as("line %d resolves on %s", line.number(), rightmost)
            .isTrue();
      }
    }
  }

  @Test
  void linearSearchThatExhaustsEveryAlternativeIsNotValid() {
    ResolutionResult r = run("P ∨ Q, ¬P ∨ Q ∴ P", Strategy.LINEAR, false);

    assertThat(r.valid()).isFalse();
    assertThat(r.derivation()).noneMatch(l -> l.clause().isEmpty());
  }

  @Test
  void pureLiteralRemovalIsRepeatedUntilNothingChanges() {
    // ¬R ∨ S is removed for the pure S; then R in P ∨ R becomes pure too.
    ResolutionResult r = run("P ∨ R, ¬R ∨ S, ¬P ∴ Q", Strategy.GENERAL, true);

    assertThat(
            r.steps().stream()
                .filter(s -> s instanceof ResolutionStep.Removed)
                .map(s -> ((ResolutionStep.Removed) s).clause().toString()))
        .contains("¬R ∨ S", "P ∨ R");
  }
}
