package dev.jorgeolea.logic.resolution;

import dev.jorgeolea.logic.normalform.Clause;
import java.util.Objects;

/**
 * A numbered line of a derivation, in the format of the bank: number, clause, origin.
 *
 * @param number line number, from 1
 * @param clause the clause
 * @param origin where it comes from
 */
public record DerivationLine(int number, Clause clause, Origin origin) {

  public DerivationLine {
    Objects.requireNonNull(clause, "clause");
    Objects.requireNonNull(origin, "origin");
  }

  /** Origin of a clause. */
  public sealed interface Origin {

    /** A clause of the initial set S. */
    record Initial() implements Origin {}

    /**
     * A resolvent.
     *
     * @param trunk the first parent; in linear resolution the trunk clause
     * @param lateral the second parent; in linear resolution the lateral clause
     */
    record Resolvent(int trunk, int lateral) implements Origin {}
  }

  @Override
  public String toString() {
    String origin =
        switch (this.origin) {
          case Origin.Initial i -> "S";
          case Origin.Resolvent r -> "R " + r.trunk() + ", " + r.lateral();
        };
    return number + "  " + clause + "  " + origin;
  }
}
