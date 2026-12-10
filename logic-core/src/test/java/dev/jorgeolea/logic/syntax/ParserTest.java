package dev.jorgeolea.logic.syntax;

import static dev.jorgeolea.logic.syntax.Formulas.*;
import static org.assertj.core.api.Assertions.assertThat;

import dev.jorgeolea.logic.trace.Result;
import dev.jorgeolea.logic.trace.Span;
import dev.jorgeolea.logic.trace.Step;
import java.util.List;
import org.junit.jupiter.api.Test;

class ParserTest {

  private static Formula parse(String text) {
    Result<Formula> result = Parser.parseFormula(text);
    assertThat(result.errors()).as(text).isEmpty();
    return result.toOptional().orElseThrow();
  }

  @Test
  void atomsAreUppercaseLetters() {
    assertThat(parse("A")).isEqualTo(atom('A'));
    assertThat(parse("V")).isEqualTo(atom('V'));
    assertThat(parse("Z")).isEqualTo(atom('Z'));
  }

  @Test
  void constants() {
    assertThat(parse("■")).isEqualTo(new Top());
    assertThat(parse("□")).isEqualTo(new Bottom());
    assertThat(parse("P ∨ □")).isEqualTo(or(P, new Bottom()));
  }

  @Test
  void asciiAliases() {
    assertThat(parse("~P & Q | R -> S")).isEqualTo(parse("¬P ∧ Q ∨ R → S"));
    assertThat(parse("!P")).isEqualTo(not(P));
    assertThat(parse("P->Q")).isEqualTo(implies(P, Q));
  }

  @Test
  void whitespaceIsIgnored() {
    assertThat(parse("  P∧Q\t∨ R ")).isEqualTo(or(and(P, Q), R));
  }

  @Test
  void negationBindsTighterThanEverything() {
    assertThat(parse("¬¬P → ¬Q ∨ R")).isEqualTo(implies(not(not(P)), or(not(Q), R)));
  }

  @Test
  void parenthesesOverridePriorities() {
    assertThat(parse("P ∧ (Q ∨ R)")).isEqualTo(and(P, or(Q, R)));
    assertThat(parse("P → (Q → R)")).isEqualTo(implies(P, implies(Q, R)));
    assertThat(parse("((P))")).isEqualTo(P);
  }

  @Test
  void longChainsAssociateLeft() {
    assertThat(parse("P ∨ Q ∧ R ∨ S")).isEqualTo(or(and(or(P, Q), R), S));
    assertThat(parse("P → Q → R → S")).isEqualTo(implies(implies(implies(P, Q), R), S));
  }

  @Test
  void argumentWithPremises() {
    Argument argument = Parser.parseArgument("P → Q, ¬Q ∴ ¬P").toOptional().orElseThrow();

    assertThat(argument.premises()).containsExactly(implies(P, Q), not(Q));
    assertThat(argument.conclusion()).isEqualTo(not(P));
  }

  @Test
  void argumentWithAsciiTherefore() {
    assertThat(Parser.parseArgument("P, Q :. P & Q").toOptional().orElseThrow())
        .isEqualTo(new Argument(List.of(P, Q), and(P, Q)));
  }

  @Test
  void argumentWithoutPremisesIsATheoremCandidate() {
    Argument argument = Parser.parseArgument("∴ P ∨ ¬P").toOptional().orElseThrow();

    assertThat(argument.premises()).isEmpty();
    assertThat(argument.conclusion()).isEqualTo(or(P, not(P)));
  }

  @Test
  void aFormulaIsNotAnArgument() {
    assertThat(Parser.parseArgument("P → Q").isOk()).isFalse();
    assertThat(Parser.parseFormula("P ∴ Q").isOk()).isFalse();
  }

  @Test
  void traceGroupsByPriorityInReadingOrder() {
    List<Step> steps = Parser.parseFormula("P ∧ Q ∨ R").steps();

    assertThat(steps).hasSize(2);
    assertThat(steps).allSatisfy(s -> assertThat(s).isInstanceOf(ParseStep.Grouping.class));
    assertThat(((ParseStep.Grouping) steps.get(0)).formula()).isEqualTo(and(P, Q));
    assertThat(((ParseStep.Grouping) steps.get(1)).formula()).isEqualTo(or(and(P, Q), R));
    assertThat(steps.get(0).rule()).isEqualTo("Prioridades");
    assertThat(steps.get(0).description()).contains("(P ∧ Q)").contains("misma prioridad");
  }

  @Test
  void traceReportsUnnecessaryParentheses() {
    // "((P ∧ Q) ∨ R)": the outer pair and the pair around P ∧ Q are both unnecessary.
    List<ParseStep.RedundantParentheses> redundant =
        Parser.parseFormula("((P ∧ Q) ∨ R)").steps().stream()
            .filter(ParseStep.RedundantParentheses.class::isInstance)
            .map(ParseStep.RedundantParentheses.class::cast)
            .toList();

    assertThat(redundant)
        .extracting(ParseStep.RedundantParentheses::open)
        .containsExactlyInAnyOrder(Span.at(1), Span.at(2));
    assertThat(redundant)
        .extracting(ParseStep.RedundantParentheses::close)
        .containsExactlyInAnyOrder(Span.at(13), Span.at(8));
  }

  @Test
  void necessaryParenthesesAreNotReported() {
    assertThat(Parser.parseFormula("P ∧ (Q ∨ R)").steps())
        .noneMatch(ParseStep.RedundantParentheses.class::isInstance);
    assertThat(Parser.parseFormula("¬(P → Q)").steps())
        .noneMatch(ParseStep.RedundantParentheses.class::isInstance);
  }

  @Test
  void parenthesesAroundANegationAreUnnecessary() {
    assertThat(Parser.parseFormula("(¬P) ∧ Q").steps())
        .filteredOn(ParseStep.RedundantParentheses.class::isInstance)
        .hasSize(1);
  }
}
