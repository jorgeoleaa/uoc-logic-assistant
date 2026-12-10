package dev.jorgeolea.logic.semantics;

/** Classification of a formula by its truth table. */
public enum Classification {
  /** V in every interpretation; a theorem. */
  TAUTOLOGY("tautology", "tautología"),
  /** F in every interpretation; a contradiction. */
  ANTINOMY("antinomy", "antinomia"),
  /** V in some interpretations and F in others. */
  CONTINGENT("contingent", "contingente");

  private final String yamlName;
  private final String spanish;

  Classification(String yamlName, String spanish) {
    this.yamlName = yamlName;
    this.spanish = spanish;
  }

  /** The name used in the bank. */
  public String yamlName() {
    return yamlName;
  }

  /** The Spanish name shown to the student. */
  public String spanish() {
    return spanish;
  }

  static Classification of(java.util.List<Boolean> values) {
    if (values.stream().allMatch(v -> v)) {
      return TAUTOLOGY;
    }
    if (values.stream().noneMatch(v -> v)) {
      return ANTINOMY;
    }
    return CONTINGENT;
  }
}
