package dev.jorgeolea.logic.api.dto;

import java.util.List;

/**
 * @param strategy the strategy used
 * @param clauses the set S
 * @param supportSet the clauses of the negated conclusion
 * @param valid □ reached (or inconsistent premises with the support set)
 * @param inconsistentPremises the premises alone reach □
 * @param derivation numbered lines; the first reference of a resolvent is the trunk
 * @param text the derivation in the format the checker reads
 * @param revokedDecisions decisions linear resolution revoked
 * @param steps the trace
 */
public record ResolutionResponse(
    String strategy,
    List<String> clauses,
    List<String> supportSet,
    boolean valid,
    boolean inconsistentPremises,
    List<Line> derivation,
    String text,
    List<StepDto> revokedDecisions,
    List<StepDto> steps) {

  /**
   * @param number line number
   * @param clause the clause, □ for the empty one
   * @param origin {@code S} or {@code R i, j}
   * @param trunk for a resolvent, the first parent
   * @param lateral for a resolvent, the second parent
   */
  public record Line(int number, String clause, String origin, Integer trunk, Integer lateral) {}
}
