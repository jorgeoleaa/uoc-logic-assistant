package dev.jorgeolea.logic.semantics;

import java.util.List;
import java.util.Objects;

/**
 * Truth table of one formula and its classification.
 *
 * @param table the table; its last column is the formula
 * @param values the values of the formula, one per row
 * @param classification tautology, antinomy or contingent
 */
public record FormulaTable(TruthTable table, List<Boolean> values, Classification classification) {

  public FormulaTable {
    Objects.requireNonNull(table, "table");
    values = List.copyOf(values);
    Objects.requireNonNull(classification, "classification");
  }
}
