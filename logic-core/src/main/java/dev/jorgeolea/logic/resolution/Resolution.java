package dev.jorgeolea.logic.resolution;

import dev.jorgeolea.logic.normalform.Clause;
import dev.jorgeolea.logic.normalform.Literal;
import dev.jorgeolea.logic.normalform.NormalForms;
import dev.jorgeolea.logic.syntax.Argument;
import dev.jorgeolea.logic.syntax.Formula;
import dev.jorgeolea.logic.syntax.Not;
import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.ErrorCode;
import dev.jorgeolea.logic.trace.Result;
import dev.jorgeolea.logic.trace.Step;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Resolution by refutation: S is the clauses of the premises and of the negated conclusion, and the
 * argument is valid when □ is derived.
 */
public final class Resolution {

  /** Default limit of clauses (general) or search nodes (linear). */
  public static final int DEFAULT_LIMIT = 20_000;

  private final int limit;

  public Resolution(int limit) {
    this.limit = limit;
  }

  public static Resolution standard() {
    return new Resolution(DEFAULT_LIMIT);
  }

  /** Builds S from the argument and refutes it. */
  public Result<ResolutionResult> prove(Argument argument, Strategy strategy, boolean simplify) {
    List<Step> steps = new ArrayList<>();
    List<Clause> premises = new ArrayList<>();
    for (Formula premise : argument.premises()) {
      premises.addAll(clausify(premise, steps));
    }
    List<Clause> support = clausify(new Not(argument.conclusion()), steps);
    return refute(premises, support, strategy, simplify, steps);
  }

  /**
   * The set S of an argument as it is written before resolving: the clauses of each premise, then
   * those of the negated conclusion, without theorems or repeated clauses.
   */
  public static List<Clause> clauseSet(Argument argument) {
    List<Clause> all = new ArrayList<>();
    for (Formula premise : argument.premises()) {
      all.addAll(clausify(premise, new ArrayList<>()));
    }
    all.addAll(clausify(new Not(argument.conclusion()), new ArrayList<>()));
    List<Clause> set = new ArrayList<>();
    for (Clause c : all) {
      if (!c.isTautology() && !Resolver.containsSet(set, c)) {
        set.add(c);
      }
    }
    return set;
  }

  /** The clauses of the negated conclusion: the support set of the argument. */
  public static List<Clause> supportSet(Argument argument) {
    return clausify(new Not(argument.conclusion()), new ArrayList<>()).stream()
        .filter(c -> !c.isTautology())
        .toList();
  }

  /** Refutes a given set: {@code clauses} includes the support set, which may be empty. */
  public Result<ResolutionResult> refute(
      List<Clause> clauses, List<Clause> supportSet, Strategy strategy) {
    return refute(clauses, supportSet, strategy, false);
  }

  public Result<ResolutionResult> refute(
      List<Clause> clauses, List<Clause> supportSet, Strategy strategy, boolean simplify) {
    List<Clause> premises =
        clauses.stream().filter(c -> !Resolver.containsSet(supportSet, c)).toList();
    return refute(premises, supportSet, strategy, simplify, new ArrayList<>());
  }

  private static List<Clause> clausify(Formula f, List<Step> steps) {
    List<Clause> clauses = NormalForms.cnf(f).toOptional().orElseThrow().clauses();
    steps.add(new ResolutionStep.Clausified(f, clauses));
    return clauses;
  }

  private Result<ResolutionResult> refute(
      List<Clause> premises,
      List<Clause> support,
      Strategy strategy,
      boolean simplify,
      List<Step> steps) {
    List<Clause> set = new ArrayList<>();
    for (Clause c : concat(premises, support)) {
      if (c.isTautology()) {
        steps.add(new ResolutionStep.Removed(c, "Teorema", "es un teorema (■)"));
      } else if (Resolver.containsSet(set, c)) {
        steps.add(new ResolutionStep.Removed(c, "Repetida", "ya está en el conjunto"));
      } else {
        set.add(c);
      }
    }
    if (simplify) {
      simplify(set, steps);
    }
    List<Clause> supportLeft = set.stream().filter(c -> Resolver.containsSet(support, c)).toList();
    List<Clause> premisesLeft = premises.stream().filter(c -> !c.isTautology()).distinct().toList();

    Search search = new Search(set, steps);
    boolean found;
    try {
      found =
          switch (strategy) {
            case GENERAL -> search.general();
            case LINEAR -> search.linear(set);
            case SUPPORT_SET -> search.linear(supportLeft);
          };
    } catch (LimitExceeded e) {
      return Result.failed(
          List.of(
              EngineError.of(
                  ErrorCode.RESOLUTION_LIMIT,
                  "La resolución supera el límite de " + limit + " pasos")),
          steps);
    }

    boolean inconsistent = false;
    Search premisesOnly = new Search(premisesLeft, new ArrayList<>());
    if (found || strategy == Strategy.SUPPORT_SET) {
      try {
        inconsistent =
            strategy == Strategy.GENERAL
                ? premisesOnly.general()
                : premisesOnly.linear(premisesLeft);
      } catch (LimitExceeded e) {
        return Result.failed(
            List.of(
                EngineError.of(
                    ErrorCode.RESOLUTION_LIMIT,
                    "La resolución supera el límite de " + limit + " pasos")),
            steps);
      }
    }
    boolean valid = found || inconsistent;
    String verdict;
    if (found && !inconsistent) {
      verdict = "Se llega a □: el razonamiento es correcto";
    } else if (inconsistent) {
      verdict =
          "Las cláusulas de las premisas solas llegan a □: las premisas son inconsistentes y el"
              + " razonamiento es correcto";
    } else if (strategy == Strategy.SUPPORT_SET) {
      verdict =
          "Ninguna cláusula del conjunto de apoyo lleva a □ y las premisas son consistentes: el"
              + " razonamiento no es correcto";
    } else {
      verdict = "No se puede llegar a □: el razonamiento no es correcto";
    }
    steps.add(new ResolutionStep.Verdict(verdict));
    List<DerivationLine> derivation;
    if (found || strategy == Strategy.GENERAL) {
      derivation = search.derivation();
    } else if (inconsistent) {
      derivation = premisesOnly.derivation(); // □ from the premises alone
    } else {
      derivation = search.initialLines();
    }
    return Result.ok(
        new ResolutionResult(
            strategy, set, supportLeft, valid, inconsistent, derivation, search.revoked, steps),
        steps);
  }

  private static void simplify(List<Clause> set, List<Step> steps) {
    boolean changed = true;
    while (changed) {
      changed = false;
      for (int i = 0; i < set.size() && !changed; i++) {
        for (int j = 0; j < set.size(); j++) {
          if (i != j && Resolver.subsumes(set.get(i), set.get(j))) {
            steps.add(ResolutionStep.Removed.subsumed(set.get(j), set.get(i)));
            set.remove(j);
            changed = true;
            break;
          }
        }
      }
      for (int i = 0; i < set.size() && !changed; i++) {
        Clause c = set.get(i);
        for (Literal l : c.literals()) {
          final int index = i;
          boolean complementElsewhere = false;
          for (int j = 0; j < set.size(); j++) {
            if (j != index && set.get(j).contains(l.complement())) {
              complementElsewhere = true;
              break;
            }
          }
          if (!complementElsewhere) {
            steps.add(ResolutionStep.Removed.pure(c, l));
            set.remove(i);
            changed = true;
            break;
          }
        }
      }
    }
  }

  private static List<Clause> concat(List<Clause> a, List<Clause> b) {
    List<Clause> all = new ArrayList<>(a);
    all.addAll(b);
    return all;
  }

  private static final class LimitExceeded extends RuntimeException {
    LimitExceeded() {
      super(null, null, false, false);
    }
  }

  /** One search over a fixed initial set. */
  private final class Search {
    private final List<Clause> initial;
    private final List<Step> steps;
    // all lines: initial first, then resolvents; parents index into this list (0-based)
    private final List<Clause> lines = new ArrayList<>();
    private final List<int[]> parents = new ArrayList<>();
    private final List<ResolutionStep.Revocation> revoked = new ArrayList<>();
    private int nodes;
    private int empty = -1;

    Search(List<Clause> initial, List<Step> steps) {
      this.initial = List.copyOf(initial);
      this.steps = steps;
      for (Clause c : this.initial) {
        lines.add(c);
        parents.add(null);
      }
    }

    // General method ---------------------------------------------------------------------------

    boolean general() {
      for (int i = 0; i < lines.size(); i++) {
        if (lines.get(i).isEmpty()) {
          empty = i;
          return true;
        }
      }
      for (int j = 1; j < lines.size(); j++) {
        for (int i = 0; i < j; i++) {
          for (Clause r : Resolver.resolvents(lines.get(i), lines.get(j))) {
            if (Resolver.containsSet(lines, r)) {
              continue;
            }
            if (lines.size() >= limit) {
              throw new LimitExceeded();
            }
            lines.add(r);
            parents.add(new int[] {i, j});
            if (r.isEmpty()) {
              empty = lines.size() - 1;
              return true;
            }
          }
        }
      }
      return false;
    }

    // Linear resolution ------------------------------------------------------------------------

    private final List<Integer> branch = new ArrayList<>(); // line indexes of the trunk clauses

    boolean linear(List<Clause> starts) {
      for (int i = 0; i < lines.size(); i++) {
        if (lines.get(i).isEmpty()) {
          empty = i;
          return true;
        }
      }
      Clause previousStart = null;
      for (Clause start : starts) {
        int index = indexOf(start);
        if (index < 0) {
          continue;
        }
        if (previousStart != null) {
          revoked.add(new ResolutionStep.Restart(previousStart, start));
          steps.add(revoked.getLast());
        }
        branch.clear();
        branch.add(index);
        if (dfs()) {
          return true;
        }
        previousStart = start;
      }
      return false;
    }

    private int indexOf(Clause c) {
      for (int i = 0; i < initial.size(); i++) {
        if (Resolver.sameSet(initial.get(i), c)) {
          return i;
        }
      }
      return -1;
    }

    private boolean dfs() {
      if (++nodes > limit) {
        throw new LimitExceeded();
      }
      int trunkIndex = branch.getLast();
      Clause trunk = lines.get(trunkIndex);
      if (trunk.isEmpty()) {
        empty = trunkIndex;
        return true;
      }
      Literal rightmost = trunk.literals().getLast();
      List<Integer> candidates = new ArrayList<>();
      for (int i = 0; i < initial.size(); i++) {
        candidates.add(i);
      }
      for (int b = 0; b < branch.size() - 1; b++) {
        if (branch.get(b) >= initial.size()) { // C0 is already among the clauses of S
          candidates.add(branch.get(b));
        }
      }
      Clause lastFailed = null;
      for (int lateralIndex : candidates) {
        Clause lateral = lines.get(lateralIndex);
        Optional<Clause> resolvent = Resolver.resolve(trunk, lateral, rightmost);
        if (resolvent.isEmpty()) {
          continue;
        }
        Clause r = resolvent.get();
        if (branch.stream().anyMatch(b -> Resolver.sameSet(lines.get(b), r))) {
          continue;
        }
        if (lastFailed != null) {
          revoked.add(new ResolutionStep.Backtrack(trunk, lastFailed, lateral));
          steps.add(revoked.getLast());
        }
        lines.add(r);
        parents.add(new int[] {trunkIndex, lateralIndex});
        branch.add(lines.size() - 1);
        if (dfs()) {
          return true;
        }
        branch.removeLast();
        lastFailed = lateral;
      }
      return false;
    }

    // Derivation -------------------------------------------------------------------------------

    List<DerivationLine> initialLines() {
      List<DerivationLine> out = new ArrayList<>();
      for (int i = 0; i < initial.size(); i++) {
        out.add(new DerivationLine(i + 1, initial.get(i), new DerivationLine.Origin.Initial()));
      }
      return out;
    }

    /** S first, then the resolvents needed for □ (all of them when □ was not reached). */
    List<DerivationLine> derivation() {
      boolean[] needed = new boolean[lines.size()];
      if (empty >= 0) {
        mark(empty, needed);
      } else {
        java.util.Arrays.fill(needed, true);
      }
      int[] number = new int[lines.size()];
      List<DerivationLine> out = initialLines();
      for (int i = 0; i < initial.size(); i++) {
        number[i] = i + 1;
      }
      for (int i = initial.size(); i < lines.size(); i++) {
        if (!needed[i]) {
          continue;
        }
        number[i] = out.size() + 1;
        DerivationLine line =
            new DerivationLine(
                number[i],
                lines.get(i),
                new DerivationLine.Origin.Resolvent(
                    number[parents.get(i)[0]], number[parents.get(i)[1]]));
        out.add(line);
        steps.add(
            new ResolutionStep.Resolved(
                line, lines.get(parents.get(i)[0]), lines.get(parents.get(i)[1])));
      }
      return out;
    }

    private void mark(int i, boolean[] needed) {
      if (needed[i]) {
        return;
      }
      needed[i] = true;
      if (parents.get(i) != null) {
        mark(parents.get(i)[0], needed);
        mark(parents.get(i)[1], needed);
      }
    }
  }
}
