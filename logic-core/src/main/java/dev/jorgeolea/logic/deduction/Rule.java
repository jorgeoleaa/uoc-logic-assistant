package dev.jorgeolea.logic.deduction;

import java.util.List;
import java.util.Optional;

/** The comment of a proof line: premise, hypothesis or a rule, as the module abbreviates it. */
public enum Rule {
  PREMISE("P", false, 0),
  HYPOTHESIS("H", false, 0),
  AND_INTRO("I∧", false, 2, "I&", "I^"),
  AND_ELIM("E∧", false, 1, "E&", "E^"),
  OR_INTRO("I∨", false, 1, "I|"),
  OR_ELIM("E∨", false, 3, "E|"),
  IMPLIES_INTRO("I→", false, 2, "I->"),
  IMPLIES_ELIM("E→", false, 2, "E->"),
  NOT_INTRO("I¬", false, 3, "I~", "I!"),
  NOT_ELIM("E¬", false, 1, "E~", "E!"),
  ITERATION("it", false, 1, "It", "IT"),
  HYPOTHETICAL_SYLLOGISM("SH", true, 2),
  QUODLIBET("QS", true, 2),
  DISJUNCTIVE_SYLLOGISM("SD", true, 2),
  MODUS_TOLLENS("MT", true, 2),
  RESOLUTION("Res", true, 2, "RES"),
  EQUIVALENCE("ED", true, 1),
  THEOREM("TE", true, 0);

  private final String symbol;
  private final boolean derived;
  private final int references;
  private final List<String> aliases;

  Rule(String symbol, boolean derived, int references, String... aliases) {
    this.symbol = symbol;
    this.derived = derived;
    this.references = references;
    this.aliases = List.of(aliases);
  }

  /** The abbreviation the module writes, e.g. {@code E→}. */
  public String symbol() {
    return symbol;
  }

  /** Not one of the nine basic rules (nor P or H): only allowed in {@link Mode#FULL}. */
  public boolean derived() {
    return derived;
  }

  /** How many line references the rule takes. */
  public int references() {
    return references;
  }

  /** Reads an abbreviation, Unicode or ASCII. */
  public static Optional<Rule> parse(String text) {
    for (Rule r : values()) {
      if (r.symbol.equals(text) || r.aliases.contains(text)) {
        return Optional.of(r);
      }
    }
    return Optional.empty();
  }
}
