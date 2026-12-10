package dev.jorgeolea.logic.normalform;

import dev.jorgeolea.logic.syntax.And;
import dev.jorgeolea.logic.syntax.Binary;
import dev.jorgeolea.logic.syntax.Bottom;
import dev.jorgeolea.logic.syntax.Formula;
import dev.jorgeolea.logic.syntax.Implies;
import dev.jorgeolea.logic.syntax.Not;
import dev.jorgeolea.logic.syntax.Or;
import dev.jorgeolea.logic.syntax.Top;
import dev.jorgeolea.logic.trace.Result;
import dev.jorgeolea.logic.trace.Step;
import java.util.ArrayList;
import java.util.List;

/**
 * CNF and DNF by the module's five steps:
 *
 * <ol>
 *   <li>eliminate → (A → B = ¬A ∨ B);
 *   <li>move negations inwards with De Morgan;
 *   <li>simplify double negations;
 *   <li>distribute: 5b for CNF, 5a for DNF;
 *   <li>simplify with idempotence, complementarity and supremum (CNF) or infimum (DNF).
 * </ol>
 *
 * Absorption is not applied: the module's step 5 does not list it.
 */
public final class NormalForms {

  private final Form form;
  private final List<Step> steps = new ArrayList<>();

  private NormalForms(Form form) {
    this.form = form;
  }

  public static Result<NormalForm> cnf(Formula f) {
    return new NormalForms(Form.CNF).run(f);
  }

  public static Result<NormalForm> dnf(Formula f) {
    return new NormalForms(Form.DNF).run(f);
  }

  public static Result<NormalForm> of(Formula f, Form form) {
    return new NormalForms(form).run(f);
  }

  /** Whether f is a conjunction of disjunctions of literals (■ and □ included). */
  public static boolean isCnf(Formula f) {
    return f instanceof Top || f instanceof Bottom || nested(f, And.class, Or.class);
  }

  /** Whether f is a disjunction of conjunctions of literals (■ and □ included). */
  public static boolean isDnf(Formula f) {
    return f instanceof Top || f instanceof Bottom || nested(f, Or.class, And.class);
  }

  private static boolean nested(
      Formula f, Class<? extends Binary> outer, Class<? extends Binary> inner) {
    return NormalForm.flatten(f, outer).stream()
        .allMatch(part ->
            NormalForm.flatten(part, inner).stream().allMatch(l -> Literal.of(l).isPresent()));
  }

  private Result<NormalForm> run(Formula f) {
    Formula g = eliminateImplications(f);
    steps.add(new NormalFormStep.Phase(1, g));
    g = deMorgan(g);
    steps.add(new NormalFormStep.Phase(2, g));
    g = doubleNegations(g);
    steps.add(new NormalFormStep.Phase(3, g));
    g = distribute(g);
    steps.add(new NormalFormStep.Phase(4, g));
    NormalForm result = simplify(g);
    steps.add(new NormalFormStep.Phase(5, result.formula()));
    return Result.ok(result, steps);
  }

  private void law(Law law, Formula before, Formula after) {
    steps.add(new NormalFormStep.LawApplication(law, before, after));
  }

  // Step 1 ------------------------------------------------------------------------------------

  private Formula eliminateImplications(Formula f) {
    return switch (f) {
      case Not n -> new Not(eliminateImplications(n.operand()));
      case And a -> new And(eliminateImplications(a.left()), eliminateImplications(a.right()));
      case Or o -> new Or(eliminateImplications(o.left()), eliminateImplications(o.right()));
      case Implies i -> {
        Formula left = eliminateImplications(i.left());
        Formula right = eliminateImplications(i.right());
        Formula after = new Or(new Not(left), right);
        law(Law.IMPLICATION, new Implies(left, right), after);
        yield after;
      }
      default -> f;
    };
  }

  // Step 2 ------------------------------------------------------------------------------------

  private Formula deMorgan(Formula f) {
    return switch (f) {
      case Not n -> {
        Formula inner = deMorgan(n.operand());
        if (inner instanceof And(Formula l, Formula r)) {
          Formula after = new Or(new Not(l), new Not(r));
          law(Law.DE_MORGAN, new Not(inner), after);
          yield new Or(deMorgan(new Not(l)), deMorgan(new Not(r)));
        }
        if (inner instanceof Or(Formula l, Formula r)) {
          Formula after = new And(new Not(l), new Not(r));
          law(Law.DE_MORGAN, new Not(inner), after);
          yield new And(deMorgan(new Not(l)), deMorgan(new Not(r)));
        }
        yield new Not(inner);
      }
      case And a -> new And(deMorgan(a.left()), deMorgan(a.right()));
      case Or o -> new Or(deMorgan(o.left()), deMorgan(o.right()));
      default -> f;
    };
  }

  // Step 3 ------------------------------------------------------------------------------------

  private Formula doubleNegations(Formula f) {
    return switch (f) {
      case Not(Not(Formula a)) -> {
        law(Law.INVOLUTION, f, a);
        yield doubleNegations(a);
      }
      case Not(Top t) -> {
        law(Law.NEGATED_CONSTANT, f, new Bottom());
        yield new Bottom();
      }
      case Not(Bottom b) -> {
        law(Law.NEGATED_CONSTANT, f, new Top());
        yield new Top();
      }
      case And a -> new And(doubleNegations(a.left()), doubleNegations(a.right()));
      case Or o -> new Or(doubleNegations(o.left()), doubleNegations(o.right()));
      default -> f;
    };
  }

  // Step 4 ------------------------------------------------------------------------------------

  private Formula distribute(Formula f) {
    boolean cnf = form == Form.CNF;
    return switch (f) {
      case And a when cnf -> new And(distribute(a.left()), distribute(a.right()));
      case Or o when !cnf -> new Or(distribute(o.left()), distribute(o.right()));
      case Or o when cnf -> distributeOver(distribute(o.left()), distribute(o.right()));
      case And a when !cnf -> distributeOver(distribute(a.left()), distribute(a.right()));
      default -> f;
    };
  }

  /** Joins two distributed operands with the inner connective, distributing over the outer one. */
  private Formula distributeOver(Formula left, Formula right) {
    boolean cnf = form == Form.CNF;
    Law law = cnf ? Law.DISTRIBUTIVITY_B : Law.DISTRIBUTIVITY_A;
    if (isOuter(right)) {
      Binary r = (Binary) right;
      Formula after = outer(inner(left, r.left()), inner(left, r.right()));
      law(law, inner(left, right), after);
      return outer(distributeOver(left, r.left()), distributeOver(left, r.right()));
    }
    if (isOuter(left)) {
      Binary l = (Binary) left;
      Formula after = outer(inner(l.left(), right), inner(l.right(), right));
      law(law, inner(left, right), after);
      return outer(distributeOver(l.left(), right), distributeOver(l.right(), right));
    }
    return inner(left, right);
  }

  private boolean isOuter(Formula f) {
    return form == Form.CNF ? f instanceof And : f instanceof Or;
  }

  private Formula outer(Formula a, Formula b) {
    return form == Form.CNF ? new And(a, b) : new Or(a, b);
  }

  private Formula inner(Formula a, Formula b) {
    return form == Form.CNF ? new Or(a, b) : new And(a, b);
  }

  // Step 5 ------------------------------------------------------------------------------------

  private NormalForm simplify(Formula f) {
    boolean cnf = form == Form.CNF;
    Class<? extends Binary> outerClass = cnf ? And.class : Or.class;
    Class<? extends Binary> innerClass = cnf ? Or.class : And.class;
    // CNF: ■ absorbs a clause (7b) and the clause disappears (7a); □ disappears from a clause (6b);
    // a clause that is only □ makes the whole conjunction □ (6a). DNF: the duals.
    Law absorbingInside = cnf ? Law.SUPREMUM_B : Law.INFIMUM_A;
    Law neutralInside = cnf ? Law.INFIMUM_B : Law.SUPREMUM_A;
    Law absorbingWhole = cnf ? Law.INFIMUM_A : Law.SUPREMUM_B;
    Law repeatedLiteral = cnf ? Law.IDEMPOTENCE_B : Law.IDEMPOTENCE_A;
    Law repeatedPart = cnf ? Law.IDEMPOTENCE_A : Law.IDEMPOTENCE_B;
    Law complement = cnf ? Law.COMPLEMENT_B : Law.COMPLEMENT_A;
    Formula neutral = cnf ? new Bottom() : new Top();
    Formula absorbing = cnf ? new Top() : new Bottom();

    List<Formula> parts = new ArrayList<>(NormalForm.flatten(f, outerClass));
    List<Clause> clauses = new ArrayList<>();
    int i = 0;
    while (i < parts.size()) {
      Formula part = parts.get(i);
      List<Formula> members = NormalForm.flatten(part, innerClass);
      if (members.contains(absorbing)) {
        if (members.size() > 1) {
          law(absorbingInside, part, absorbing);
        }
        drop(parts, i, absorbing);
        continue;
      }
      List<Formula> kept = members.stream().filter(m -> !m.equals(neutral)).toList();
      if (kept.isEmpty()) {
        if (parts.size() > 1) {
          law(absorbingWhole, join(parts, true), neutral);
        }
        return NormalForm.of(form, List.of(Clause.EMPTY));
      }
      if (kept.size() < members.size()) {
        Formula after = join(kept, false);
        law(neutralInside, part, after);
      }
      List<Literal> literals = new ArrayList<>();
      for (Formula m : kept) {
        Literal literal = Literal.of(m).orElseThrow();
        if (literals.contains(literal)) {
          law(repeatedLiteral, inner(m, m), m);
        } else {
          literals.add(literal);
        }
      }
      Clause clause = new Clause(literals);
      part = join(literals.stream().map(Literal::formula).toList(), false);
      parts.set(i, part);
      if (clause.isTautology()) {
        Literal l =
            literals.stream()
                .filter(x -> literals.contains(x.complement()))
                .findFirst()
                .orElseThrow();
        law(complement, inner(l.formula(), l.complement().formula()), absorbing);
        drop(parts, i, absorbing);
      } else if (clauses.contains(clause)) {
        law(repeatedPart, outer(part, part), part);
        parts.remove(i);
      } else {
        clauses.add(clause);
        i++;
      }
    }
    return NormalForm.of(form, clauses);
  }

  /**
   * Part i has become the absorbing constant of its part; it disappears from the whole (7a / 6b).
   */
  private void drop(List<Formula> parts, int i, Formula absorbing) {
    parts.set(i, absorbing);
    Formula before = join(parts, true);
    parts.remove(i);
    if (!parts.isEmpty()) {
      law(form == Form.CNF ? Law.SUPREMUM_A : Law.INFIMUM_B, before, join(parts, true));
    }
  }

  private Formula join(List<Formula> fs, boolean outer) {
    return fs.stream().reduce((a, b) -> outer ? outer(a, b) : inner(a, b)).orElseThrow();
  }
}
