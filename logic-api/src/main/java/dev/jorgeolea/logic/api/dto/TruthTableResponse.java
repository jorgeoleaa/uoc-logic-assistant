package dev.jorgeolea.logic.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/**
 * A truth table in the UOC format, for a formula or an argument.
 *
 * @param atoms in order of first appearance
 * @param columns the formulas of the columns after the atoms
 * @param rows V/F values
 * @param classification for a formula: tautology, antinomy or contingent
 * @param valid for an argument
 * @param premiseColumns for an argument: index in {@code columns} of each premise
 * @param conclusionColumn for an argument: index in {@code columns} of the conclusion
 * @param counterexamples for an argument, e.g. {@code "P=F, Q=V"}
 * @param counterexampleRows their row indexes
 * @param inconsistentPremises for an argument
 * @param steps the trace
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TruthTableResponse(
    List<String> atoms,
    List<String> columns,
    List<Row> rows,
    String classification,
    Boolean valid,
    List<Integer> premiseColumns,
    Integer conclusionColumn,
    List<String> counterexamples,
    List<Integer> counterexampleRows,
    Boolean inconsistentPremises,
    List<StepDto> steps) {

  /**
   * @param atoms value of each atom
   * @param values value of each column
   */
  public record Row(List<String> atoms, List<String> values) {}
}
