package dev.jorgeolea.logic.deduction;

import java.util.Arrays;

/** Which rules the verifier accepts. */
public enum Mode {
  /** Only the nine basic rules (exercises 9 to 11 of the module). */
  BASIC("basic"),
  /** Basic rules, derived rules, deductive equivalences (ED) and theorems (TE). */
  FULL("full");

  private final String yamlName;

  Mode(String yamlName) {
    this.yamlName = yamlName;
  }

  public String yamlName() {
    return yamlName;
  }

  public static Mode fromYaml(String name) {
    return Arrays.stream(values())
        .filter(m -> m.yamlName.equals(name))
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("unknown mode: " + name));
  }
}
