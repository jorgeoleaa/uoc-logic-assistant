package dev.jorgeolea.logic.semantics;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Whether two formulas are deductively equivalent (same truth table).
 *
 * @param table the joint table; atoms of the left formula first
 * @param leftValues values of the left formula
 * @param rightValues values of the right formula
 * @param equivalent same value in every row
 * @param distinguishing the first interpretation where they differ, if any
 */
public record EquivalenceVerdict(
    TruthTable table,
    List<Boolean> leftValues,
    List<Boolean> rightValues,
    boolean equivalent,
    Optional<Interpretation> distinguishing) {

  public EquivalenceVerdict {
    Objects.requireNonNull(table, "table");
    leftValues = List.copyOf(leftValues);
    rightValues = List.copyOf(rightValues);
    Objects.requireNonNull(distinguishing, "distinguishing");
  }
}
