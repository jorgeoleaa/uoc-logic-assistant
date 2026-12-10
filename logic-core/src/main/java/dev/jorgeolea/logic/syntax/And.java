package dev.jorgeolea.logic.syntax;

import java.util.Objects;

/** The conjunción A ∧ B. */
public record And(Formula left, Formula right) implements Binary {

  public And {
    Objects.requireNonNull(left, "left");
    Objects.requireNonNull(right, "right");
  }

  @Override
  public String symbol() {
    return "∧";
  }

  @Override
  public String toString() {
    return Printer.canonical(this);
  }
}
