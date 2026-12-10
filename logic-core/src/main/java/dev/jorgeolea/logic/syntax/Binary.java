package dev.jorgeolea.logic.syntax;

/** A formula with a binary connective. */
public sealed interface Binary extends Formula permits And, Or, Implies {

  Formula left();

  Formula right();

  /** The connective symbol, e.g. {@code "∧"}. */
  String symbol();
}
