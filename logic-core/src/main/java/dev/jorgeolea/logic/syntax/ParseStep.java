package dev.jorgeolea.logic.syntax;

import dev.jorgeolea.logic.trace.Span;
import dev.jorgeolea.logic.trace.Step;
import java.util.Objects;

/** Steps of the parse trace: how the priorities group the formula, and which parentheses sobran. */
public sealed interface ParseStep extends Step {

  /**
   * A binary connective grouped its two operands.
   *
   * @param formula the subformula just formed
   */
  record Grouping(Binary formula) implements ParseStep {

    public Grouping {
      Objects.requireNonNull(formula, "formula");
    }

    @Override
    public String rule() {
      return "Prioridades";
    }

    @Override
    public String description() {
      String reason =
          formula instanceof Implies
              ? "→ tiene la prioridad más baja y se agrupa de izquierda a derecha"
              : "∧ y ∨ tienen la misma prioridad y se agrupan de izquierda a derecha";
      return "Se lee (" + Printer.parenthesized(formula) + "): " + reason;
    }
  }

  /**
   * A pair of parentheses the priorities make unnecessary.
   *
   * @param open column of {@code (}
   * @param close column of {@code )}
   */
  record RedundantParentheses(Span open, Span close) implements ParseStep {

    public RedundantParentheses {
      Objects.requireNonNull(open, "open");
      Objects.requireNonNull(close, "close");
    }

    @Override
    public String rule() {
      return "Paréntesis innecesarios";
    }

    @Override
    public String description() {
      return "Los paréntesis de las columnas "
          + open.start()
          + " y "
          + close.start()
          + " sobran: las prioridades ya agrupan así";
    }
  }
}
