package dev.jorgeolea.logic.semantics;

import dev.jorgeolea.logic.syntax.Argument;
import dev.jorgeolea.logic.syntax.Atom;
import dev.jorgeolea.logic.syntax.Binary;
import dev.jorgeolea.logic.syntax.Formula;
import dev.jorgeolea.logic.syntax.Not;
import dev.jorgeolea.logic.syntax.Printer;
import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.ErrorCode;
import dev.jorgeolea.logic.trace.Result;
import dev.jorgeolea.logic.trace.Step;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.SequencedSet;
import java.util.stream.Stream;

/** Truth tables, classification, validity and equivalence, with a limit on the number of atoms. */
public final class Semantics {

  /** Default maximum number of atoms (1024 rows). */
  public static final int DEFAULT_MAX_ATOMS = 10;

  private final int maxAtoms;

  public Semantics(int maxAtoms) {
    if (maxAtoms < 1) {
      throw new IllegalArgumentException("maxAtoms must be positive");
    }
    this.maxAtoms = maxAtoms;
  }

  /** Semantics with the default limit. */
  public static Semantics standard() {
    return new Semantics(DEFAULT_MAX_ATOMS);
  }

  public int maxAtoms() {
    return maxAtoms;
  }

  /** Truth table of a formula with its classification. */
  public Result<FormulaTable> truthTable(Formula f) {
    return table(f.atoms(), List.of(f))
        .flatMap(t -> {
          List<Boolean> values = t.column(f);
          Classification c = Classification.of(values);
          Step step =
              new SemanticStep.Conclusion(
                  "Clasificación",
                  switch (c) {
                    case TAUTOLOGY -> "Es una tautología: es V en todas las interpretaciones";
                    case ANTINOMY -> "Es una antinomia: es F en todas las interpretaciones";
                    case CONTINGENT -> "Es contingente: es V en unas interpretaciones y F en otras";
                  });
          return Result.ok(new FormulaTable(t, values, c), List.of(step));
        });
  }

  /** Validity of an argument: counterexamples and inconsistent premises. */
  public Result<ValidityVerdict> validity(Argument argument) {
    return table(argument.atoms(), argument.formulas())
        .flatMap(t -> {
          List<Integer> premiseColumns =
              argument.premises().stream().map(p -> t.columns().indexOf(p)).toList();
          int conclusionColumn = t.columns().indexOf(argument.conclusion());
          List<Interpretation> counterexamples = new ArrayList<>();
          List<Integer> rows = new ArrayList<>();
          boolean anyPremisesTrue = false;
          for (int r = 0; r < t.rows().size(); r++) {
            TruthTable.Row row = t.rows().get(r);
            boolean premisesTrue = premiseColumns.stream().allMatch(c -> row.values().get(c));
            if (premisesTrue) {
              anyPremisesTrue = true;
              if (!row.values().get(conclusionColumn)) {
                counterexamples.add(row.interpretation());
                rows.add(r);
              }
            }
          }
          boolean inconsistent = !anyPremisesTrue;
          boolean valid = counterexamples.isEmpty();
          List<Step> steps = new ArrayList<>();
          if (inconsistent) {
            steps.add(
                new SemanticStep.Conclusion(
                    "Premisas inconsistentes",
                    "Ninguna interpretación hace V todas las premisas: son inconsistentes y el"
                        + " razonamiento es válido sea cual sea la conclusión"));
          } else if (valid) {
            steps.add(
                new SemanticStep.Conclusion(
                    "Validez",
                    "Toda interpretación que hace V las premisas hace V la conclusión: el razonamiento"
                        + " es válido"));
          } else {
            steps.add(
                new SemanticStep.Conclusion(
                    "Contraejemplos",
                    "No es válido: "
                        + counterexamples.size()
                        + (counterexamples.size() == 1 ? " contraejemplo" : " contraejemplos")
                        + " con las premisas V y la conclusión F ("
                        + String.join(
                            "; ", counterexamples.stream().map(Interpretation::toString).toList())
                        + ")"));
          }
          return Result.ok(
              new ValidityVerdict(
                  t, premiseColumns, conclusionColumn, valid, counterexamples, rows, inconsistent),
              steps);
        });
  }

  /** Equivalence of two formulas by their truth tables. */
  public Result<EquivalenceVerdict> equivalence(Formula left, Formula right) {
    List<Atom> atoms =
        Stream.concat(left.atoms().stream(), right.atoms().stream()).distinct().toList();
    return table(atoms, List.of(left, right))
        .flatMap(t -> {
          List<Boolean> l = t.column(left);
          List<Boolean> r = t.column(right);
          Optional<Interpretation> distinguishing = Optional.empty();
          for (int i = 0; i < l.size() && distinguishing.isEmpty(); i++) {
            if (!l.get(i).equals(r.get(i))) {
              distinguishing = Optional.of(t.rows().get(i).interpretation());
            }
          }
          boolean equivalent = distinguishing.isEmpty();
          Step step =
              new SemanticStep.Conclusion(
                  "Equivalencia",
                  equivalent
                      ? Printer.canonical(left)
                          + " ⊣⊢ "
                          + Printer.canonical(right)
                          + ": tienen la misma tabla de verdad"
                      : "No son equivalentes: con "
                          + distinguishing.get()
                          + " "
                          + Printer.canonical(left)
                          + " vale "
                          + vf(l, t, distinguishing.get())
                          + " y "
                          + Printer.canonical(right)
                          + " vale "
                          + vf(r, t, distinguishing.get()));
          return Result.ok(
              new EquivalenceVerdict(t, l, r, equivalent, distinguishing), List.of(step));
        });
  }

  private static String vf(List<Boolean> values, TruthTable t, Interpretation i) {
    for (int r = 0; r < t.rows().size(); r++) {
      if (t.rows().get(r).interpretation().equals(i)) {
        return values.get(r) ? "V" : "F";
      }
    }
    throw new IllegalStateException("interpretation not in table");
  }

  private Result<TruthTable> table(List<Atom> atoms, List<Formula> targets) {
    if (atoms.size() > maxAtoms) {
      return Result.failed(
          EngineError.of(
              ErrorCode.TOO_MANY_ATOMS,
              "El enunciado tiene "
                  + atoms.size()
                  + " átomos y el máximo es "
                  + maxAtoms
                  + " ("
                  + (1 << maxAtoms)
                  + " filas)"));
    }
    List<Formula> columns = columns(targets);
    int n = atoms.size();
    List<TruthTable.Row> rows = new ArrayList<>();
    for (int r = 0; r < (1 << n); r++) {
      List<Boolean> values = new ArrayList<>(n);
      for (int a = 0; a < n; a++) {
        // first atom changes slowest; V (bit 0) before F (bit 1)
        values.add(((r >> (n - 1 - a)) & 1) == 0);
      }
      Interpretation interpretation = new Interpretation(atoms, values);
      rows.add(
          new TruthTable.Row(
              interpretation,
              columns.stream().map(c -> Evaluator.evaluate(c, interpretation)).toList()));
    }
    return Result.ok(
        new TruthTable(atoms, columns, rows), List.of(new SemanticStep.TableBuilt(n, rows.size())));
  }

  /**
   * Columns of the module: negated atoms first, then the other compound subformulas from least to
   * most complex, without repetitions. With one target its whole formula is the last column; the
   * targets are always columns.
   */
  static List<Formula> columns(List<Formula> targets) {
    SequencedSet<Formula> negatedAtoms = new LinkedHashSet<>();
    SequencedSet<Formula> others = new LinkedHashSet<>();
    for (Formula target : targets) {
      collect(target, negatedAtoms, others);
    }
    List<Formula> sorted = new ArrayList<>(others);
    sorted.sort(Comparator.comparingInt(Formula::connectives));
    List<Formula> columns = new ArrayList<>(negatedAtoms);
    columns.addAll(sorted);
    for (Formula target : targets) {
      if (!columns.contains(target)) {
        columns.add(target); // atoms and constants as targets
      }
    }
    return columns;
  }

  private static void collect(
      Formula f, SequencedSet<Formula> negatedAtoms, SequencedSet<Formula> others) {
    switch (f) {
      case Not n when n.operand() instanceof Atom -> negatedAtoms.add(n);
      case Not n -> {
        collect(n.operand(), negatedAtoms, others);
        others.add(n);
      }
      case Binary b -> {
        collect(b.left(), negatedAtoms, others);
        collect(b.right(), negatedAtoms, others);
        others.add(b);
      }
      default -> {}
    }
  }
}
