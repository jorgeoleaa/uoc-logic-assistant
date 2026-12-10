package dev.jorgeolea.logic.semantics;

import java.util.List;
import java.util.Objects;

/**
 * Validity of an argument by truth table.
 *
 * @param table the table with the premises and the conclusion among its columns
 * @param premiseColumns index in {@code table.columns()} of each premise
 * @param conclusionColumn index of the conclusion
 * @param valid every interpretation that makes all premises V makes the conclusion V
 * @param counterexamples every interpretation with all premises V and the conclusion F, in row
 *     order
 * @param counterexampleRows row index of each counterexample
 * @param inconsistentPremises no interpretation makes all premises V (the argument is then valid)
 */
public record ValidityVerdict(
    TruthTable table,
    List<Integer> premiseColumns,
    int conclusionColumn,
    boolean valid,
    List<Interpretation> counterexamples,
    List<Integer> counterexampleRows,
    boolean inconsistentPremises) {

  public ValidityVerdict {
    Objects.requireNonNull(table, "table");
    premiseColumns = List.copyOf(premiseColumns);
    counterexamples = List.copyOf(counterexamples);
    counterexampleRows = List.copyOf(counterexampleRows);
  }
}
