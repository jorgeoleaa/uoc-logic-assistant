package dev.jorgeolea.logic.semantics;

import dev.jorgeolea.logic.syntax.Atom;
import dev.jorgeolea.logic.syntax.Formula;
import java.util.List;

/**
 * A truth table in the module's format.
 *
 * @param atoms atom columns, in order of first appearance
 * @param columns the other columns: negated atoms first, then subformulas from least to most
 *     complex, without repetitions
 * @param rows one row per interpretation, starting with all V; the first atom changes slowest
 */
public record TruthTable(List<Atom> atoms, List<Formula> columns, List<Row> rows) {

  public TruthTable {
    atoms = List.copyOf(atoms);
    columns = List.copyOf(columns);
    rows = List.copyOf(rows);
  }

  /** The values of one column, top to bottom. */
  public List<Boolean> column(int index) {
    return rows.stream().map(r -> r.values().get(index)).toList();
  }

  /** The values of a formula that is one of the columns. */
  public List<Boolean> column(Formula f) {
    int index = columns.indexOf(f);
    if (index < 0) {
      throw new IllegalArgumentException("not a column: " + f);
    }
    return column(index);
  }

  /**
   * One row.
   *
   * @param interpretation the values of the atoms
   * @param values the value of each column
   */
  public record Row(Interpretation interpretation, List<Boolean> values) {
    public Row {
      values = List.copyOf(values);
    }
  }
}
