package dev.jorgeolea.logic.syntax;

import static dev.jorgeolea.logic.syntax.Formulas.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** "Casos de aceptación del parser" of docs/PLAN.md, written before the parser. */
class PrecedenceAcceptanceTest {

  static Stream<Arguments> cases() {
    return Stream.of(
        Arguments.of("P ∧ Q ∨ R", "(P ∧ Q) ∨ R", or(and(P, Q), R)),
        Arguments.of("P ∨ Q ∧ R", "(P ∨ Q) ∧ R", and(or(P, Q), R)),
        Arguments.of("P → Q → R", "(P → Q) → R", implies(implies(P, Q), R)),
        Arguments.of("¬P ∧ Q", "(¬P) ∧ Q", and(not(P), Q)),
        Arguments.of("P ∧ Q → R ∨ S", "(P ∧ Q) → (R ∨ S)", implies(and(P, Q), or(R, S))),
        Arguments.of("¬(P → Q) ∨ R", "(¬(P → Q)) ∨ R", or(not(implies(P, Q)), R)));
  }

  @ParameterizedTest(name = "{0} se lee {1}")
  @MethodSource("cases")
  void readsWithUocPrecedence(String input, String reading, Formula tree) {
    Formula parsed = Parser.parseFormula(input).toOptional().orElseThrow();

    assertThat(parsed).isEqualTo(tree);
    assertThat(Printer.parenthesized(parsed)).isEqualTo(reading);
    assertThat(Printer.canonical(parsed)).isEqualTo(input);
  }
}
