package dev.jorgeolea.logic.hint;

import java.util.Objects;
import java.util.Optional;

/**
 * A hint in three levels, in Spanish.
 *
 * @param approach level 1: what approach to take
 * @param rule level 2: which rule or law to apply
 * @param detail level 3: on which lines or subformulas
 * @param line the next line in the exercise's own text format, when there is one
 */
public record Hint(String approach, String rule, String detail, Optional<String> line) {

  public Hint {
    Objects.requireNonNull(approach, "approach");
    Objects.requireNonNull(rule, "rule");
    Objects.requireNonNull(detail, "detail");
    Objects.requireNonNull(line, "line");
  }

  /** A hint with no next line (finished, or an error to fix first). */
  public static Hint message(String approach, String rule, String detail) {
    return new Hint(approach, rule, detail, Optional.empty());
  }

  /** The text of a level from 1 to 3; each level includes the previous ones' information. */
  public String level(int level) {
    return switch (level) {
      case 1 -> approach;
      case 2 -> approach + " " + rule;
      default -> approach + " " + rule + " " + detail;
    };
  }
}
