package dev.jorgeolea.logic.hint;

import static org.assertj.core.api.Assertions.assertThat;

import dev.jorgeolea.logic.normalform.Form;
import dev.jorgeolea.logic.semantics.Semantics;
import dev.jorgeolea.logic.syntax.Formula;
import dev.jorgeolea.logic.syntax.FormulaArbitraries;
import dev.jorgeolea.logic.syntax.Parser;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import org.junit.jupiter.api.Test;

class NormalFormHintsTest {

  static Formula f(String s) {
    return Parser.parseFormula(s).toOptional().orElseThrow();
  }

  @Test
  void firstEliminateTheImplications() {
    Hint h = NormalFormHints.next(f("P → Q ∧ R"), Form.CNF);
    assertThat(h.level(1)).contains("Paso 1");
    assertThat(h.level(2)).contains("Implicación");
    assertThat(h.level(3)).contains("¬P ∨ Q ∧ R");
  }

  @Test
  void distributeForCnf() {
    Hint h = NormalFormHints.next(f("P ∨ (Q ∧ R)"), Form.CNF);
    assertThat(h.level(2)).contains("Distributividad 5b");
  }

  @Test
  void alreadyInNormalForm() {
    Hint h = NormalFormHints.next(f("(P ∨ Q) ∧ ¬R"), Form.CNF);
    assertThat(h.level(1)).contains("ya está en FNC");
    assertThat(NormalFormHints.nextLaw(f("(P ∨ Q) ∧ ¬R"), Form.CNF)).isEmpty();
  }

  @Property(tries = 200)
  void theSuggestedStepIsAnEquivalence(@ForAll("formulas") Formula formula) {
    for (Form form : Form.values()) {
      NormalFormHints.nextLaw(formula, form)
          .ifPresent(
              step ->
                  assertThat(
                          Semantics.standard()
                              .equivalence(step.before(), step.after())
                              .toOptional()
                              .orElseThrow()
                              .equivalent())
                      .as(step.toString())
                      .isTrue());
    }
  }

  @Provide
  Arbitrary<Formula> formulas() {
    return FormulaArbitraries.formulas(3, 4);
  }
}
