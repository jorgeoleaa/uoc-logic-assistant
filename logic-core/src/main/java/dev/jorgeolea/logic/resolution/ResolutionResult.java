package dev.jorgeolea.logic.resolution;

import dev.jorgeolea.logic.normalform.Clause;
import dev.jorgeolea.logic.trace.Step;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * The outcome of a resolution.
 *
 * @param strategy the strategy used
 * @param clauses the set S after the optional simplification
 * @param supportSet the clauses of the negated conclusion that remain in S
 * @param valid □ was reached (or, with the support set, the premises are inconsistent)
 * @param inconsistentPremises the premises alone reach □
 * @param derivation the lines: all of S first, then the resolvents leading to □ (or, when □ is not
 *     reached, every resolvent the general method produced; empty for the linear strategies)
 * @param revokedDecisions the decisions linear resolution revoked, in order
 * @param steps the whole trace
 */
public record ResolutionResult(
    Strategy strategy,
    List<Clause> clauses,
    List<Clause> supportSet,
    boolean valid,
    boolean inconsistentPremises,
    List<DerivationLine> derivation,
    List<ResolutionStep.Revocation> revokedDecisions,
    List<Step> steps) {

  public ResolutionResult {
    Objects.requireNonNull(strategy, "strategy");
    clauses = List.copyOf(clauses);
    supportSet = List.copyOf(supportSet);
    derivation = List.copyOf(derivation);
    revokedDecisions = List.copyOf(revokedDecisions);
    steps = List.copyOf(steps);
  }

  /** The derivation in the text format the checker reads. */
  public String toText() {
    return derivation.stream().map(DerivationLine::toString).collect(Collectors.joining("\n"));
  }
}
