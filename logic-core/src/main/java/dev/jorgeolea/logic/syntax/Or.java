package dev.jorgeolea.logic.syntax;

import java.util.Objects;

/** The disyunción A ∨ B. */
public record Or(Formula left, Formula right) implements Binary {

  public Or {
    Objects.requireNonNull(left, "left");
    Objects.requireNonNull(right, "right");
  }

  @Override
  public String symbol() {
    return "∨";
  }

  @Override
  public String toString() {
    return Printer.canonical(this);
  }
}
