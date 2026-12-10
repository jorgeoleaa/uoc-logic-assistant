package dev.jorgeolea.logic.resolution;

import dev.jorgeolea.logic.normalform.Clause;
import dev.jorgeolea.logic.normalform.Literal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

/** The resolution rule: from A ∨ B and ¬A ∨ C, B ∨ C, eliminating one complementary pair. */
public final class Resolver {

  private Resolver() {}

  /**
   * Every resolvent of two clauses that is not a theorem, one per complementary pair, in the order
   * of the first clause's literals. Literals: the rest of the first clause, then the rest of the
   * second, without repetitions.
   */
  public static List<Clause> resolvents(Clause first, Clause second) {
    List<Clause> result = new ArrayList<>();
    for (Literal literal : first.literals()) {
      resolve(first, second, literal).ifPresent(result::add);
    }
    return result;
  }

  /**
   * The resolvent eliminating {@code literal} of {@code first} with its complement in {@code
   * second}.
   */
  public static Optional<Clause> resolve(Clause first, Clause second, Literal literal) {
    if (!first.contains(literal) || !second.contains(literal.complement())) {
      return Optional.empty();
    }
    List<Literal> literals = new ArrayList<>();
    for (Literal l : first.literals()) {
      if (!l.equals(literal) && !literals.contains(l)) {
        literals.add(l);
      }
    }
    for (Literal l : second.literals()) {
      if (!l.equals(literal.complement()) && !literals.contains(l)) {
        literals.add(l);
      }
    }
    Clause resolvent = new Clause(literals);
    return resolvent.isTautology() ? Optional.empty() : Optional.of(resolvent);
  }

  /** Same literals, in any order. */
  public static boolean sameSet(Clause a, Clause b) {
    return a.literals().size() == b.literals().size()
        && new HashSet<>(a.literals()).equals(new HashSet<>(b.literals()));
  }

  /** Whether every literal of {@code a} is in {@code b}. */
  public static boolean subsumes(Clause a, Clause b) {
    return b.literals().containsAll(a.literals());
  }

  static boolean containsSet(List<Clause> clauses, Clause c) {
    return clauses.stream().anyMatch(x -> sameSet(x, c));
  }
}
