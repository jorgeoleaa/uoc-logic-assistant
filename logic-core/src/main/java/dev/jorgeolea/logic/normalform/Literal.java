package dev.jorgeolea.logic.normalform;

import dev.jorgeolea.logic.syntax.Atom;
import dev.jorgeolea.logic.syntax.Formula;
import dev.jorgeolea.logic.syntax.Not;
import java.util.Objects;
import java.util.Optional;

/**
 * An atom or a negated atom.
 *
 * @param atom the atom
 * @param positive false for ¬atom
 */
public record Literal(Atom atom, boolean positive) {

  public Literal {
    Objects.requireNonNull(atom, "atom");
  }

  public static Literal positive(char name) {
    return new Literal(new Atom(name), true);
  }

  public static Literal negative(char name) {
    return new Literal(new Atom(name), false);
  }

  /** The literal a formula is, if it is one. */
  public static Optional<Literal> of(Formula f) {
    return switch (f) {
      case Atom a -> Optional.of(new Literal(a, true));
      case Not(Atom a) -> Optional.of(new Literal(a, false));
      default -> Optional.empty();
    };
  }

  /** ¬L for L, L for ¬L. */
  public Literal complement() {
    return new Literal(atom, !positive);
  }

  public Formula formula() {
    return positive ? atom : new Not(atom);
  }

  @Override
  public String toString() {
    return (positive ? "" : "¬") + atom.name();
  }
}
