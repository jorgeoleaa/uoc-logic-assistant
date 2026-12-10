package dev.jorgeolea.logic.semantics;

import static dev.jorgeolea.logic.syntax.Formulas.*;
import static org.assertj.core.api.Assertions.assertThat;

import dev.jorgeolea.logic.syntax.Atom;
import dev.jorgeolea.logic.syntax.Formula;
import dev.jorgeolea.logic.syntax.Parser;
import dev.jorgeolea.logic.syntax.Printer;
import dev.jorgeolea.logic.trace.ErrorCode;
import java.util.List;
import org.junit.jupiter.api.Test;

class TruthTableTest {

  private static Formula f(String text) {
    return Parser.parseFormula(text).toOptional().orElseThrow();
  }

  private static FormulaTable table(String text) {
    return Semantics.standard().truthTable(f(text)).toOptional().orElseThrow();
  }

  @Test
  void atomsInOrderOfFirstAppearanceNotAlphabetical() {
    assertThat(table("S ∧ B → D").table().atoms()).containsExactly(atom('S'), atom('B'), atom('D'));
  }

  @Test
  void rowsStartAllTrueAndTheFirstAtomChangesSlowest() {
    TruthTable t = table("P ∧ Q").table();

    assertThat(t.rows()).hasSize(4);
    assertThat(t.rows())
        .extracting(r -> r.interpretation().toString())
        .containsExactly("P=V, Q=V", "P=V, Q=F", "P=F, Q=V", "P=F, Q=F");
  }

  @Test
  void valuesOfTheConnectives() {
    assertThat(table("P ∧ Q").values()).containsExactly(true, false, false, false);
    assertThat(table("P ∨ Q").values()).containsExactly(true, true, true, false);
    assertThat(table("P → Q").values()).containsExactly(true, false, true, true);
    assertThat(table("¬P").values()).containsExactly(false, true);
  }

  @Test
  void uocPrecedenceChangesTheTable() {
    // P ∨ Q ∧ R is (P ∨ Q) ∧ R: with P=V, Q=V, R=F it is F (a standard reading would give V).
    assertThat(table("P ∨ Q ∧ R").values().get(1)).isFalse();
  }

  @Test
  void intermediateColumnsNegatedAtomsFirstThenByComplexityWholeFormulaLast() {
    List<String> columns =
        table("¬P ∧ Q → ¬(P ∨ ¬Q)").table().columns().stream().map(Printer::canonical).toList();

    assertThat(columns)
        .containsExactly("¬P", "¬Q", "¬P ∧ Q", "P ∨ ¬Q", "¬(P ∨ ¬Q)", "¬P ∧ Q → ¬(P ∨ ¬Q)");
  }

  @Test
  void classification() {
    assertThat(table("P ∨ ¬P").classification()).isEqualTo(Classification.TAUTOLOGY);
    assertThat(table("P ∧ ¬P").classification()).isEqualTo(Classification.ANTINOMY);
    assertThat(table("P → Q").classification()).isEqualTo(Classification.CONTINGENT);
  }

  @Test
  void constantsHaveFixedValues() {
    assertThat(table("P ∨ ■").classification()).isEqualTo(Classification.TAUTOLOGY);
    assertThat(table("P ∧ □").classification()).isEqualTo(Classification.ANTINOMY);
    assertThat(table("■").table().rows()).hasSize(1);
  }

  @Test
  void tooManyAtomsIsAUserError() {
    var result = new Semantics(3).truthTable(f("P ∧ Q ∧ R ∧ S"));

    assertThat(result.isOk()).isFalse();
    assertThat(result.errors().getFirst().code()).isEqualTo(ErrorCode.TOO_MANY_ATOMS);
    assertThat(result.errors().getFirst().message()).contains("4").contains("3");
  }

  @Test
  void theDefaultLimitIsTenAtoms() {
    assertThat(Semantics.DEFAULT_MAX_ATOMS).isEqualTo(10);
  }

  @Test
  void traceStatesTheClassification() {
    var result = Semantics.standard().truthTable(f("P ∨ ¬P"));

    assertThat(result.steps())
        .last()
        .satisfies(s -> {
          assertThat(s.rule()).isEqualTo("Clasificación");
          assertThat(s.description()).contains("tautología");
        });
  }

  @Test
  void interpretationLooksUpAtoms() {
    Interpretation i = new Interpretation(List.of(P, Q), List.of(true, false));

    assertThat(i.value(P)).isTrue();
    assertThat(i.value(Q)).isFalse();
    assertThat(Evaluator.evaluate(implies(P, Q), i)).isFalse();
    assertThat(i.atoms()).containsExactly(P, Q);
    assertThat(i.toString()).isEqualTo("P=V, Q=F");
    assertThat(new Atom('P')).isEqualTo(P);
  }

  @Test
  void exactlyTheDefaultLimitOfAtomsIsAllowedAndOneMoreIsNot() {
    assertThat(Semantics.standard().truthTable(f("P ∧ Q ∧ R ∧ S ∧ T ∧ U ∧ W ∧ X ∧ Y ∧ Z")).isOk())
        .isTrue();
    var result = Semantics.standard().truthTable(f("P ∧ Q ∧ R ∧ S ∧ T ∧ U ∧ W ∧ X ∧ Y ∧ Z ∧ A"));
    assertThat(result.isOk()).isFalse();
    assertThat(result.errors().getFirst().code()).isEqualTo(ErrorCode.TOO_MANY_ATOMS);
  }

  @Test
  void repeatedSubformulasGetOneColumn() {
    List<String> columns =
        table("P ∧ P → P").table().columns().stream().map(Printer::canonical).toList();

    assertThat(columns).containsExactly("P ∧ P", "P ∧ P → P");
  }
}
