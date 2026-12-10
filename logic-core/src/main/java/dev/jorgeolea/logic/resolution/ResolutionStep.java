package dev.jorgeolea.logic.resolution;

import dev.jorgeolea.logic.normalform.Clause;
import dev.jorgeolea.logic.normalform.Literal;
import dev.jorgeolea.logic.syntax.Formula;
import dev.jorgeolea.logic.syntax.Printer;
import dev.jorgeolea.logic.trace.Step;
import java.util.List;
import java.util.stream.Collectors;

/** Steps of a resolution. */
public sealed interface ResolutionStep extends Step {

  /** A revoked decision of linear resolution. */
  sealed interface Revocation extends ResolutionStep permits Backtrack, Restart {}

  /**
   * The clauses of a formula of the set.
   *
   * @param formula a premise or the negated conclusion
   * @param clauses its CNF without the conjunctions
   */
  record Clausified(Formula formula, List<Clause> clauses) implements ResolutionStep {
    public Clausified {
      clauses = List.copyOf(clauses);
    }

    @Override
    public String rule() {
      return "Forma clausular";
    }

    @Override
    public String description() {
      return Printer.canonical(formula)
          + " da "
          + (clauses.isEmpty()
              ? "■ (ninguna cláusula)"
              : clauses.stream().map(Clause::toString).collect(Collectors.joining("; ")));
    }
  }

  /**
   * A clause left out of the set.
   *
   * @param clause the clause
   * @param rule why: "Literal puro", "Subsunción", "Teorema" or "Repetida"
   * @param reason details in Spanish
   */
  record Removed(Clause clause, String rule, String reason) implements ResolutionStep {
    @Override
    public String description() {
      return "Se descarta " + clause + ": " + reason;
    }

    static Removed pure(Clause clause, Literal literal) {
      return new Removed(
          clause,
          "Literal puro",
          "el complementario de " + literal + " no aparece en ninguna otra cláusula");
    }

    static Removed subsumed(Clause clause, Clause by) {
      return new Removed(clause, "Subsunción", "contiene todos los literales de " + by);
    }
  }

  /**
   * A resolvent was added.
   *
   * @param line the new line
   * @param trunk the first parent
   * @param lateral the second parent
   */
  record Resolved(DerivationLine line, Clause trunk, Clause lateral) implements ResolutionStep {
    @Override
    public String rule() {
      return "Resolución";
    }

    @Override
    public String description() {
      return "De " + trunk + " y " + lateral + " se obtiene " + line.clause();
    }
  }

  /**
   * Linear resolution revoked a decision that still had alternatives.
   *
   * @param trunk the trunk clause at the decision
   * @param revoked the lateral that led to a dead end
   * @param next the lateral tried instead
   */
  record Backtrack(Clause trunk, Clause revoked, Clause next) implements Revocation {
    @Override
    public String rule() {
      return "Replanteamiento de la última decisión";
    }

    @Override
    public String description() {
      return "La elección de "
          + revoked
          + " como lateral de "
          + trunk
          + " no lleva a □: se revoca y se prueba "
          + next;
    }
  }

  /**
   * Linear resolution found no way to □ from one starting clause and tries the next.
   *
   * @param previous the starting clause C0 abandoned
   * @param next the next starting clause
   */
  record Restart(Clause previous, Clause next) implements Revocation {
    @Override
    public String rule() {
      return "Replanteamiento de la última decisión";
    }

    @Override
    public String description() {
      return "Empezando por " + previous + " no se llega a □: se empieza por " + next;
    }
  }

  /**
   * The verdict.
   *
   * @param description in Spanish
   */
  record Verdict(String description) implements ResolutionStep {
    @Override
    public String rule() {
      return "Veredicto";
    }
  }
}
