package dev.jorgeolea.logic.semantics;

import dev.jorgeolea.logic.trace.Step;
import java.util.Objects;

/** Steps of the semantic operations. */
public sealed interface SemanticStep extends Step {

  /**
   * The table was built.
   *
   * @param atoms number of atoms
   * @param rows number of rows
   */
  record TableBuilt(int atoms, int rows) implements SemanticStep {
    @Override
    public String rule() {
      return "Tabla de verdad";
    }

    @Override
    public String description() {
      return atoms
          + (atoms == 1 ? " átomo" : " átomos")
          + ": 2^"
          + atoms
          + " = "
          + rows
          + " interpretaciones, empezando por todo V";
    }
  }

  /**
   * A conclusion drawn from the table.
   *
   * @param rule the name of the check, e.g. "Clasificación"
   * @param description what it concluded and why
   */
  record Conclusion(String rule, String description) implements SemanticStep {
    public Conclusion {
      Objects.requireNonNull(rule, "rule");
      Objects.requireNonNull(description, "description");
    }
  }
}
