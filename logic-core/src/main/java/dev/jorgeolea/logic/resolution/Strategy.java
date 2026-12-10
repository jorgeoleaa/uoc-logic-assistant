package dev.jorgeolea.logic.resolution;

import java.util.Arrays;

/** Resolution strategies of the module. */
public enum Strategy {
  /** Saturation until □ or no new clauses. */
  GENERAL("general"),
  /** Linear resolution: each trunk clause eliminates its rightmost literal; backtracking. */
  LINEAR("linear"),
  /** Linear resolution starting from the clauses of the negated conclusion. */
  SUPPORT_SET("support-set");

  private final String yamlName;

  Strategy(String yamlName) {
    this.yamlName = yamlName;
  }

  public String yamlName() {
    return yamlName;
  }

  public static Strategy fromYaml(String name) {
    return Arrays.stream(values())
        .filter(s -> s.yamlName.equals(name))
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("unknown strategy: " + name));
  }
}
