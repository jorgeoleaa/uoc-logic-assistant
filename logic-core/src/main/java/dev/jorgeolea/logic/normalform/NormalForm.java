package dev.jorgeolea.logic.normalform;

import dev.jorgeolea.logic.syntax.And;
import dev.jorgeolea.logic.syntax.Binary;
import dev.jorgeolea.logic.syntax.Bottom;
import dev.jorgeolea.logic.syntax.Formula;
import dev.jorgeolea.logic.syntax.Or;
import dev.jorgeolea.logic.syntax.Top;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * A formula in normal form.
 *
 * @param form CNF or DNF
 * @param formula the formula, clauses joined left to right
 * @param clauses for CNF the clauses (the clausal form); for DNF the conjunctive terms, each as the
 *     list of its literals. No clauses means ■ in CNF and □ in DNF; a single empty one means □ in
 *     CNF and ■ in DNF.
 */
public record NormalForm(Form form, Formula formula, List<Clause> clauses) {

  public NormalForm {
    Objects.requireNonNull(form, "form");
    Objects.requireNonNull(formula, "formula");
    clauses = List.copyOf(clauses);
  }

  static NormalForm of(Form form, List<Clause> clauses) {
    return new NormalForm(form, build(form, clauses), clauses);
  }

  static Formula build(Form form, List<Clause> clauses) {
    boolean cnf = form == Form.CNF;
    if (clauses.isEmpty()) {
      return cnf ? new Top() : new Bottom();
    }
    if (clauses.size() == 1 && clauses.getFirst().isEmpty()) {
      return cnf ? new Bottom() : new Top();
    }
    return clauses.stream()
        .map(c ->
            c.literals().stream()
                .map(Literal::formula)
                .reduce((a, b) -> cnf ? new Or(a, b) : new And(a, b))
                .orElseThrow())
        .reduce((a, b) -> cnf ? new And(a, b) : new Or(a, b))
        .orElseThrow();
  }

  /** Reads a formula already in CNF, without simplifying it. */
  public static NormalForm readCnf(Formula f) {
    return new NormalForm(Form.CNF, f, read(f, true));
  }

  /** Reads a formula already in DNF, without simplifying it. */
  public static NormalForm readDnf(Formula f) {
    return new NormalForm(Form.DNF, f, read(f, false));
  }

  private static List<Clause> read(Formula f, boolean cnf) {
    List<Clause> clauses = new ArrayList<>();
    for (Formula part : flatten(f, cnf ? And.class : Or.class)) {
      List<Literal> literals = new ArrayList<>();
      for (Formula l : flatten(part, cnf ? Or.class : And.class)) {
        Literal literal =
            Literal.of(l).orElseThrow(() -> new IllegalArgumentException("not a literal: " + l));
        if (!literals.contains(literal)) {
          literals.add(literal);
        }
      }
      clauses.add(new Clause(literals));
    }
    return clauses;
  }

  static List<Formula> flatten(Formula f, Class<? extends Binary> connective) {
    List<Formula> parts = new ArrayList<>();
    flatten(f, connective, parts);
    return parts;
  }

  private static void flatten(Formula f, Class<? extends Binary> connective, List<Formula> into) {
    if (connective.isInstance(f)) {
      Binary b = (Binary) f;
      flatten(b.left(), connective, into);
      flatten(b.right(), connective, into);
    } else {
      into.add(f);
    }
  }

  /**
   * As the module writes it: each clause in parentheses when there are several, e.g. (¬K ∨ L) ∧ M.
   */
  @Override
  public String toString() {
    if (formula instanceof Top) {
      return "■";
    }
    if (formula instanceof Bottom) {
      return "□";
    }
    boolean cnf = form == Form.CNF;
    String inner = cnf ? " ∨ " : " ∧ ";
    return clauses.stream()
        .map(c -> {
          String text =
              c.literals().stream().map(Literal::toString).collect(Collectors.joining(inner));
          return clauses.size() > 1 && c.literals().size() > 1 ? "(" + text + ")" : text;
        })
        .collect(Collectors.joining(cnf ? " ∧ " : " ∨ "));
  }
}
