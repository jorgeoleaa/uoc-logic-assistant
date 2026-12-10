package dev.jorgeolea.logic.syntax;

import java.util.Objects;

/** Negation ¬A. */
public record Not(Formula operand) implements Formula {

  public Not {
    Objects.requireNonNull(operand, "operand");
  }

  @Override
  public String toString() {
    return Printer.canonical(this);
  }
}
