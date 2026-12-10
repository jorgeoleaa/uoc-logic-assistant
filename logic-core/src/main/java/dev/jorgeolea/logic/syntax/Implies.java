package dev.jorgeolea.logic.syntax;

import java.util.Objects;

/** The implicación A → B. */
public record Implies(Formula left, Formula right) implements Binary {

  public Implies {
    Objects.requireNonNull(left, "left");
    Objects.requireNonNull(right, "right");
  }

  @Override
  public String symbol() {
    return "→";
  }

  @Override
  public String toString() {
    return Printer.canonical(this);
  }
}
