package dev.jorgeolea.logic.syntax;

import static dev.jorgeolea.logic.syntax.Formulas.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class PrinterTest {

  @Test
  void canonicalKeepsOnlyNecessaryParentheses() {
    assertThat(Printer.canonical(and(P, or(Q, R)))).isEqualTo("P ∧ (Q ∨ R)");
    assertThat(Printer.canonical(or(and(P, Q), R))).isEqualTo("P ∧ Q ∨ R");
    assertThat(Printer.canonical(implies(P, implies(Q, R)))).isEqualTo("P → (Q → R)");
    assertThat(Printer.canonical(implies(implies(P, Q), R))).isEqualTo("P → Q → R");
    assertThat(Printer.canonical(and(implies(P, Q), R))).isEqualTo("(P → Q) ∧ R");
    assertThat(Printer.canonical(not(and(P, Q)))).isEqualTo("¬(P ∧ Q)");
    assertThat(Printer.canonical(not(not(P)))).isEqualTo("¬¬P");
    assertThat(Printer.canonical(or(new Top(), new Bottom()))).isEqualTo("■ ∨ □");
  }

  @Test
  void parenthesizedWrapsEveryCompoundOperand() {
    assertThat(Printer.parenthesized(P)).isEqualTo("P");
    assertThat(Printer.parenthesized(not(P))).isEqualTo("¬P");
    assertThat(Printer.parenthesized(not(not(P)))).isEqualTo("¬(¬P)");
    assertThat(Printer.parenthesized(and(not(P), or(Q, R)))).isEqualTo("(¬P) ∧ (Q ∨ R)");
  }

  @Test
  void arguments() {
    assertThat(Printer.canonical(new Argument(List.of(implies(P, Q), not(Q)), not(P))))
        .isEqualTo("P → Q, ¬Q ∴ ¬P");
    assertThat(Printer.canonical(new Argument(List.of(), or(P, not(P))))).isEqualTo("∴ P ∨ ¬P");
  }
}
