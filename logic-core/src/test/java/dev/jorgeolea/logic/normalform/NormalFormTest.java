package dev.jorgeolea.logic.normalform;

import static org.assertj.core.api.Assertions.assertThat;

import dev.jorgeolea.logic.syntax.Formula;
import dev.jorgeolea.logic.syntax.Parser;
import dev.jorgeolea.logic.trace.Step;
import java.util.List;
import org.junit.jupiter.api.Test;

class NormalFormTest {

  private static Formula f(String text) {
    return Parser.parseFormula(text).toOptional().orElseThrow();
  }

  private static NormalForm cnf(String text) {
    return NormalForms.cnf(f(text)).toOptional().orElseThrow();
  }

  private static NormalForm dnf(String text) {
    return NormalForms.dnf(f(text)).toOptional().orElseThrow();
  }

  @Test
  void cnfOfAnImplicationWithAConjunction() {
    assertThat(cnf("K → L ∧ M").toString()).isEqualTo("(¬K ∨ L) ∧ (¬K ∨ M)");
  }

  @Test
  void cnfOfANegatedImplication() {
    assertThat(cnf("¬(K ∧ L → M)").toString()).isEqualTo("K ∧ L ∧ ¬M");
  }

  @Test
  void cnfDistributesADisjunctionOverAConjunction() {
    assertThat(cnf("Q ∨ R → T").toString()).isEqualTo("(¬Q ∨ T) ∧ (¬R ∨ T)");
  }

  @Test
  void uocPrecedenceIsRespected() {
    // P ∨ Q ∧ R is (P ∨ Q) ∧ R, already in CNF.
    assertThat(cnf("P ∨ Q ∧ R").toString()).isEqualTo("(P ∨ Q) ∧ R");
  }

  @Test
  void dnfUsesDistributivity5a() {
    NormalForm n = dnf("(P ∨ Q) ∧ R");

    assertThat(n.toString()).isEqualTo("(P ∧ R) ∨ (Q ∧ R)");
  }

  @Test
  void someFormulasAreInBothForms() {
    assertThat(cnf("P ∧ Q").toString()).isEqualTo("P ∧ Q");
    assertThat(dnf("P ∧ Q").toString()).isEqualTo("P ∧ Q");
    assertThat(cnf("P ∨ Q").toString()).isEqualTo("P ∨ Q");
    assertThat(dnf("¬P").toString()).isEqualTo("¬P");
  }

  @Test
  void idempotenceRemovesRepeatedLiterals() {
    assertThat(cnf("P ∨ Q ∨ P").toString()).isEqualTo("P ∨ Q");
  }

  @Test
  void complementaryClauseIsATheoremAndDisappears() {
    assertThat(cnf("(P ∨ ¬P) ∧ Q").toString()).isEqualTo("Q");
    assertThat(cnf("P ∨ ¬P").toString()).isEqualTo("■");
    assertThat(cnf("P ∨ ¬P").clauses()).isEmpty();
  }

  @Test
  void dnfComplementaryTermIsAContradictionAndDisappears() {
    assertThat(dnf("(P ∧ ¬P) ∨ Q").toString()).isEqualTo("Q");
    assertThat(dnf("P ∧ ¬P").toString()).isEqualTo("□");
  }

  @Test
  void constants() {
    assertThat(cnf("P ∨ □").toString()).isEqualTo("P");
    assertThat(cnf("P ∧ ■").toString()).isEqualTo("P");
    assertThat(cnf("P ∧ □").toString()).isEqualTo("□");
  }

  @Test
  void clausalFormIsTheCnfWithoutConjunctions() {
    NormalForm n = cnf("K → L ∧ M");

    assertThat(n.clauses()).extracting(Clause::toString).containsExactly("¬K ∨ L", "¬K ∨ M");
    assertThat(n.clauses().getFirst().literals())
        .containsExactly(Literal.negative('K'), Literal.positive('L'));
  }

  @Test
  void traceFollowsTheFiveStepsAndNamesEachLaw() {
    List<Step> steps = NormalForms.cnf(f("¬(P → Q ∧ R) ∨ S")).steps();
    List<String> rules = steps.stream().map(Step::rule).toList();

    assertThat(rules).contains("Implicación", "De Morgan", "Involución", "Distributividad 5b");
    assertThat(
            steps.stream()
                .filter(NormalFormStep.Phase.class::isInstance)
                .map(s -> ((NormalFormStep.Phase) s).number()))
        .containsExactly(1, 2, 3, 4, 5);
    assertThat(rules.indexOf("Implicación")).isLessThan(rules.indexOf("De Morgan"));
    assertThat(rules.indexOf("De Morgan")).isLessThan(rules.indexOf("Involución"));
    assertThat(rules.indexOf("Involución")).isLessThan(rules.indexOf("Distributividad 5b"));
  }

  @Test
  void lawStepsShowTheTransformedPart() {
    NormalFormStep.LawApplication step =
        NormalForms.cnf(f("P → Q")).steps().stream()
            .filter(NormalFormStep.LawApplication.class::isInstance)
            .map(NormalFormStep.LawApplication.class::cast)
            .findFirst()
            .orElseThrow();

    assertThat(step.law()).isEqualTo(Law.IMPLICATION);
    assertThat(step.before()).isEqualTo(f("P → Q"));
    assertThat(step.after()).isEqualTo(f("¬P ∨ Q"));
    assertThat(step.description()).isEqualTo("P → Q = ¬P ∨ Q");
  }

  @Test
  void simplificationStepsNameTheirLaws() {
    assertThat(NormalForms.cnf(f("(P ∨ ¬P) ∧ Q")).steps())
        .extracting(Step::rule)
        .contains("Complementariedad 8b", "Supremo 7a");
    assertThat(NormalForms.dnf(f("(P ∧ ¬P) ∨ Q")).steps())
        .extracting(Step::rule)
        .contains("Complementariedad 8a", "Ínfimo 6b");
    assertThat(NormalForms.cnf(f("P ∨ Q ∨ P")).steps())
        .extracting(Step::rule)
        .contains("Idempotencia 1b");
    assertThat(NormalForms.dnf(f("(P ∨ Q) ∧ R")).steps())
        .extracting(Step::rule)
        .contains("Distributividad 5a");
  }
}
