package dev.jorgeolea.logic.deduction;

import dev.jorgeolea.logic.syntax.Formula;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * A line of a proof as written.
 *
 * @param number the line number
 * @param level how many subproofs deep (number of {@code |})
 * @param formula the formula
 * @param rule the comment
 * @param refs the referenced line numbers, in the order written
 */
public record ProofLine(int number, int level, Formula formula, Rule rule, List<Integer> refs) {

  public ProofLine {
    Objects.requireNonNull(formula, "formula");
    Objects.requireNonNull(rule, "rule");
    refs = List.copyOf(refs);
  }

  /** The comment as the module writes it, e.g. {@code "E→ 3, 1"}. */
  public String comment() {
    return refs.isEmpty()
        ? rule.symbol()
        : rule.symbol()
            + " "
            + refs.stream().map(String::valueOf).collect(Collectors.joining(", "));
  }
}
