package dev.jorgeolea.logic.bank;

import java.util.Arrays;
import java.util.Optional;

/** Which UOC module an entry belongs to. */
public enum Logic {
  PROPOSITIONAL("propositional"),
  PREDICATE("predicate");

  private final String yamlName;

  Logic(String yamlName) {
    this.yamlName = yamlName;
  }

  public String yamlName() {
    return yamlName;
  }

  public static Optional<Logic> fromYaml(String name) {
    return Arrays.stream(values()).filter(l -> l.yamlName.equals(name)).findFirst();
  }
}
