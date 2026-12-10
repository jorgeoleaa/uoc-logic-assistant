package dev.jorgeolea.logic.normalform;

import dev.jorgeolea.logic.syntax.Bottom;
import dev.jorgeolea.logic.syntax.Formula;
import dev.jorgeolea.logic.syntax.Or;
import java.util.List;
import java.util.stream.Collectors;

/**
 * A clause: a disjunction of literals, as an ordered list without repetitions (the order matters in
 * linear resolution). The empty clause is □.
 *
 * @param literals the literals, in order
 */
public record Clause(List<Literal> literals) {

  /** □, the empty clause. */
  public static final Clause EMPTY = new Clause(List.of());

  public Clause {
    literals = List.copyOf(literals);
    if (literals.stream().distinct().count() != literals.size()) {
      throw new IllegalArgumentException("repeated literal in " + literals);
    }
  }

  public static Clause of(Literal... literals) {
    return new Clause(List.of(literals));
  }

  public boolean isEmpty() {
    return literals.isEmpty();
  }

  /** Whether it contains a literal and its complement (it is then a theorem, ■). */
  public boolean isTautology() {
    return literals.stream().anyMatch(l -> literals.contains(l.complement()));
  }

  public boolean contains(Literal literal) {
    return literals.contains(literal);
  }

  /** The disjunction, left to right; □ when empty. */
  public Formula formula() {
    return literals.stream().map(Literal::formula).reduce(Or::new).orElse(new Bottom());
  }

  @Override
  public String toString() {
    return isEmpty()
        ? "□"
        : literals.stream().map(Literal::toString).collect(Collectors.joining(" ∨ "));
  }
}
