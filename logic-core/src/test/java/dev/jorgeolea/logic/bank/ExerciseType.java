package dev.jorgeolea.logic.bank;

import java.util.Arrays;
import java.util.Optional;

/** Exercise types of the bank, as named in {@code bank/README.md}. */
public enum ExerciseType {
  PARSE("parse", false),
  TRUTH_TABLE("truth-table", false),
  VALIDITY("validity", false),
  EQUIVALENCE("equivalence", false),
  NORMAL_FORM("normal-form", false),
  RESOLUTION("resolution", false),
  NATURAL_DEDUCTION("natural-deduction", false),
  // Provisional, predicate logic only: not specified in docs/PLAN.md yet.
  VARIABLE_SCOPE("variable-scope", true),
  INTERPRETATION("interpretation", true),
  SKOLEM_NORMAL_FORM("skolem-normal-form", true);

  private final String yamlName;
  private final boolean predicateOnly;

  ExerciseType(String yamlName, boolean predicateOnly) {
    this.yamlName = yamlName;
    this.predicateOnly = predicateOnly;
  }

  public String yamlName() {
    return yamlName;
  }

  public boolean predicateOnly() {
    return predicateOnly;
  }

  public static Optional<ExerciseType> fromYaml(String name) {
    return Arrays.stream(values()).filter(t -> t.yamlName.equals(name)).findFirst();
  }
}
