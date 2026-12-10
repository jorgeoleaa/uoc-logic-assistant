package dev.jorgeolea.logic.hint;

import dev.jorgeolea.logic.deduction.Rule;
import dev.jorgeolea.logic.syntax.And;
import dev.jorgeolea.logic.syntax.Formula;
import dev.jorgeolea.logic.syntax.Implies;
import dev.jorgeolea.logic.syntax.Not;
import dev.jorgeolea.logic.syntax.Or;
import dev.jorgeolea.logic.syntax.Printer;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Proof search with the nine basic rules, following the strategy of section 2.3 of the module:
 * introduce the main connective of the goal, work forward with E∧, E→ and E¬, prove by cases with
 * E∨, and as a last resort reduce to the absurd.
 */
final class Prover {

  static final ProofBuilder.Reason IMPLICATION =
      new ProofBuilder.Reason(
          "El objetivo es una implicación: abre una hipótesis con el antecedente, llega al"
              + " consecuente y cierra con I→.",
          "Abre la hipótesis para cerrarla después con I→.");
  static final ProofBuilder.Reason NEGATION =
      new ProofBuilder.Reason(
          "El objetivo es una negación: abre una hipótesis con lo negado y busca una contradicción"
              + " (B y ¬B) para cerrar con I¬.",
          "Abre la hipótesis para cerrarla después con I¬.");
  static final ProofBuilder.Reason ABSURD =
      new ProofBuilder.Reason(
          "Reducción al absurdo: supón la negación del objetivo, busca una contradicción, cierra"
              + " con I¬ y quita la doble negación con E¬.",
          "Abre la hipótesis para cerrarla después con I¬.");
  static final ProofBuilder.Reason CASES =
      new ProofBuilder.Reason(
          "Prueba por casos: de una disyunción, llega al objetivo desde cada disyuntando y cierra"
              + " con E∨.",
          "Abre la hipótesis de un caso para cerrar los dos después con E∨.");

  private final ProofBuilder b;
  private final int maxDepth;
  private int budget;
  private final Set<String> path = new HashSet<>();

  Prover(ProofBuilder builder, int maxDepth, int budget) {
    this.b = builder;
    this.maxDepth = maxDepth;
    this.budget = budget;
  }

  /** Proves the goal in the current scope; returns its line number there, or null. */
  Integer prove(Formula goal, int depth) {
    var found = b.find(goal);
    if (found.isPresent()) {
      return b.here(found.get());
    }
    if (depth > maxDepth || --budget < 0) {
      return null;
    }
    saturate();
    found = b.find(goal);
    if (found.isPresent()) {
      return b.here(found.get());
    }
    String key = b.level() + ":" + Printer.canonical(goal);
    if (!path.add(key)) {
      return null;
    }
    try {
      Integer r = introduce(goal, depth);
      if (r == null && !(goal instanceof Not) && contradictionAtHand()) {
        r = absurd(goal, depth);
      }
      if (r == null) {
        r = backwards(goal, depth);
      }
      if (r == null) {
        r = byCases(goal, depth);
      }
      if (r == null && !(goal instanceof Not)) {
        r = absurd(goal, depth);
      }
      return r;
    } finally {
      path.remove(key);
    }
  }

  private Integer introduce(Formula goal, int depth) {
    Object mark = b.mark();
    switch (goal) {
      case Implies imp -> {
        int h = b.open(imp.left(), IMPLICATION);
        Integer r = prove(imp.right(), depth + 1);
        if (r != null) {
          b.close();
          return b.add(goal, Rule.IMPLIES_INTRO, h, r);
        }
      }
      case And and -> {
        Integer left = prove(and.left(), depth + 1);
        Integer right = left == null ? null : prove(and.right(), depth + 1);
        if (right != null) {
          return b.add(goal, Rule.AND_INTRO, b.here(left), right);
        }
      }
      case Not not -> {
        int h = b.open(not.operand(), NEGATION);
        int[] c = contradiction(depth + 1);
        if (c != null) {
          b.close();
          return b.add(goal, Rule.NOT_INTRO, h, c[0], c[1]);
        }
      }
      case Or or -> {
        Integer left = prove(or.left(), depth + 1);
        if (left != null) {
          return b.add(goal, Rule.OR_INTRO, left);
        }
        b.reset(mark);
        Integer right = prove(or.right(), depth + 1);
        if (right != null) {
          return b.add(goal, Rule.OR_INTRO, right);
        }
      }
      default -> {}
    }
    b.reset(mark);
    return null;
  }

  /** E→ backwards: for an accessible A → goal, prove A. */
  private Integer backwards(Formula goal, int depth) {
    for (int n : b.accessible()) {
      if (b.formula(n) instanceof Implies imp && imp.right().equals(goal)) {
        Object mark = b.mark();
        Integer a = prove(imp.left(), depth + 1);
        if (a != null) {
          return b.add(goal, Rule.IMPLIES_ELIM, n, a);
        }
        b.reset(mark);
      }
    }
    return null;
  }

  private Integer byCases(Formula goal, int depth) {
    for (int d : b.accessible()) {
      if (!(b.formula(d) instanceof Or or) || b.assumed(or.left()) || b.assumed(or.right())) {
        continue;
      }
      String key = "cases:" + d;
      if (!path.add(key)) {
        continue;
      }
      Object mark = b.mark();
      try {
        Integer r = cases(d, or, goal, depth);
        if (r != null) {
          return r;
        }
      } finally {
        path.remove(key);
      }
      b.reset(mark);
    }
    return null;
  }

  /** E∨ on line d, whose disjunction is {@code or}: one subproof per disjunct. */
  Integer cases(int d, Or or, Formula goal, int depth) {
    b.open(or.left(), CASES);
    Integer first = prove(goal, depth + 1);
    if (first == null) {
      return null;
    }
    int end1 = b.asLast(first);
    return secondCase(d, or.right(), goal, end1, depth);
  }

  Integer secondCase(int d, Formula disjunct, Formula goal, int end1, int depth) {
    b.openSibling(disjunct, CASES);
    Integer second = prove(goal, depth + 1);
    if (second == null) {
      return null;
    }
    int end2 = b.asLast(second);
    b.close();
    return b.add(goal, Rule.OR_ELIM, d, end1, end2);
  }

  private Integer absurd(Formula goal, int depth) {
    Object mark = b.mark();
    int h = b.open(new Not(goal), ABSURD);
    int[] c = contradiction(depth + 1);
    if (c != null) {
      b.close();
      int nn = b.add(new Not(new Not(goal)), Rule.NOT_INTRO, h, c[0], c[1]);
      return b.add(goal, Rule.NOT_ELIM, nn);
    }
    b.reset(mark);
    return null;
  }

  private boolean contradictionAtHand() {
    for (int x : b.accessible()) {
      if (b.find(new Not(b.formula(x))).isPresent()) {
        return true;
      }
    }
    return false;
  }

  /** Lines B and ¬B accessible from the current scope, writing them if needed; or null. */
  int[] contradiction(int depth) {
    saturate();
    for (int x : b.accessible()) {
      var neg = b.find(new Not(b.formula(x)));
      if (neg.isPresent()) {
        return new int[] {b.here(x), b.here(neg.get())};
      }
    }
    if (depth > maxDepth || --budget < 0) {
      return null;
    }
    for (int n : b.accessible()) {
      if (b.formula(n) instanceof Implies imp) {
        Formula c = imp.right();
        var other = b.find(new Not(c));
        if (other.isEmpty() && c instanceof Not nc) {
          other = b.find(nc.operand());
        }
        if (other.isPresent()) {
          int otherLine = other.get();
          Object mark = b.mark();
          Integer a = prove(imp.left(), depth + 1);
          if (a != null) {
            int r = b.add(c, Rule.IMPLIES_ELIM, n, a);
            return new int[] {r, b.here(otherLine)};
          }
          b.reset(mark);
        }
      }
    }
    for (int nx : b.accessible()) {
      if (b.formula(nx) instanceof Not not) {
        String key = "contra:" + b.level() + ":" + Printer.canonical(not.operand());
        if (!path.add(key)) {
          continue;
        }
        Object mark = b.mark();
        try {
          Integer x = prove(not.operand(), depth + 1);
          if (x != null) {
            return new int[] {x, b.here(nx)};
          }
        } finally {
          path.remove(key);
        }
        b.reset(mark);
      }
    }
    return null;
  }

  /** Works forward: E∧ on conjunctions, E→ when the antecedent is there, E¬ on ¬¬A. */
  void saturate() {
    boolean changed = true;
    for (int round = 0; changed && round < 20; round++) {
      changed = false;
      List<Integer> lines = b.accessible();
      for (int n : lines) {
        Formula f = b.formula(n);
        switch (f) {
          case And and -> {
            for (Formula part : List.of(and.left(), and.right())) {
              if (b.find(part).isEmpty()) {
                b.add(part, Rule.AND_ELIM, n);
                changed = true;
              }
            }
          }
          case Implies imp -> {
            var antecedent = b.find(imp.left());
            if (antecedent.isPresent() && b.find(imp.right()).isEmpty()) {
              b.add(imp.right(), Rule.IMPLIES_ELIM, n, antecedent.get());
              changed = true;
            }
          }
          case Not n1 when n1.operand() instanceof Not n2 -> {
            if (b.find(n2.operand()).isEmpty()) {
              b.add(n2.operand(), Rule.NOT_ELIM, n);
              changed = true;
            }
          }
          default -> {}
        }
      }
    }
  }
}
