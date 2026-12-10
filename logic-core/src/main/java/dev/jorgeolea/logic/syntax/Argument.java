package dev.jorgeolea.logic.syntax;

import java.util.List;
import java.util.Objects;

/**
 * An argument A1, …, An ∴ B. With no premises the conclusion is a theorem candidate.
 *
 * @param premises the premises, possibly empty; copied and unmodifiable
 * @param conclusion the conclusion
 */
public record Argument(List<Formula> premises, Formula conclusion) {

  public Argument {
    premises = List.copyOf(premises);
    Objects.requireNonNull(conclusion, "conclusion");
  }

  /** Premises then conclusion, in order. */
  public List<Formula> formulas() {
    return java.util.stream.Stream.concat(premises.stream(), java.util.stream.Stream.of(conclusion))
        .toList();
  }

  /** Atoms in order of first appearance: premises first, then the conclusion. */
  public List<Atom> atoms() {
    return formulas().stream().flatMap(f -> f.atoms().stream()).distinct().toList();
  }

  @Override
  public String toString() {
    return Printer.canonical(this);
  }
}
