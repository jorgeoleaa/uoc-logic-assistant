package dev.jorgeolea.logic.deduction;

import dev.jorgeolea.logic.syntax.*;
import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.ErrorCode;
import java.util.ArrayList;
import java.util.List;

/**
 * ED: one of the seven deductive equivalences of the module, in either direction, applied to one
 * subformula (principle of substitution).
 */
final class EquivalenceRule implements RuleValidator {
  @Override
  public List<EngineError> validate(ProofContext c, int i) {
    List<EngineError> errors = new ArrayList<>();
    var refs = c.accessible(i, errors);
    if (refs.isEmpty()) {
      return errors;
    }
    Formula ref = refs.get().getFirst();
    Formula f = c.lines.get(i).formula();
    if (rewrites(ref).contains(f) || rewrites(f).contains(ref)) {
      return List.of();
    }
    return List.of(
        EngineError.of(
            ErrorCode.RULE_NOT_APPLICABLE,
            "No se pasa de "
                + Printer.canonical(ref)
                + " a "
                + Printer.canonical(f)
                + " con una sola de las 7 equivalencias deductivas"));
  }

  /** Every formula obtained by one equivalence on one subformula. */
  static List<Formula> rewrites(Formula f) {
    List<Formula> out = new ArrayList<>(atRoot(f));
    switch (f) {
      case Not n -> rewrites(n.operand()).forEach(x -> out.add(new Not(x)));
      case And b -> {
        rewrites(b.left()).forEach(x -> out.add(new And(x, b.right())));
        rewrites(b.right()).forEach(x -> out.add(new And(b.left(), x)));
      }
      case Or b -> {
        rewrites(b.left()).forEach(x -> out.add(new Or(x, b.right())));
        rewrites(b.right()).forEach(x -> out.add(new Or(b.left(), x)));
      }
      case Implies b -> {
        rewrites(b.left()).forEach(x -> out.add(new Implies(x, b.right())));
        rewrites(b.right()).forEach(x -> out.add(new Implies(b.left(), x)));
      }
      default -> {}
    }
    return out;
  }

  private static List<Formula> atRoot(Formula f) {
    List<Formula> out = new ArrayList<>();
    out.add(new Not(new Not(f))); // 1, right to left
    if (f instanceof Not n && n.operand() instanceof Not nn) {
      out.add(nn.operand()); // 1
    }
    if (f instanceof Implies imp) {
      out.add(new Implies(new Not(imp.right()), new Not(imp.left()))); // 2
      out.add(new Or(new Not(imp.left()), imp.right())); // 3
      if (imp.left() instanceof Not a && imp.right() instanceof Not b) {
        out.add(new Implies(b.operand(), a.operand())); // 2, right to left
      }
      if (imp.left() instanceof And and) {
        out.add(new Implies(and.left(), new Implies(and.right(), imp.right()))); // 7
      }
      if (imp.right() instanceof Implies inner) {
        out.add(new Implies(new And(imp.left(), inner.left()), inner.right())); // 7, right to left
      }
    }
    if (f instanceof Or or && or.left() instanceof Not a) {
      out.add(new Implies(a.operand(), or.right())); // 3, right to left
    }
    if (f instanceof Not n) {
      switch (n.operand()) {
        case Implies imp -> out.add(new And(imp.left(), new Not(imp.right()))); // 4
        case Or or -> out.add(new And(new Not(or.left()), new Not(or.right()))); // 5
        case And and -> out.add(new Or(new Not(and.left()), new Not(and.right()))); // 6
        default -> {}
      }
    }
    if (f instanceof And and) {
      if (and.right() instanceof Not b) {
        out.add(new Not(new Implies(and.left(), b.operand()))); // 4, right to left
      }
      if (and.left() instanceof Not a && and.right() instanceof Not b) {
        out.add(new Not(new Or(a.operand(), b.operand()))); // 5, right to left
      }
    }
    if (f instanceof Or or && or.left() instanceof Not a && or.right() instanceof Not b) {
      out.add(new Not(new And(a.operand(), b.operand()))); // 6, right to left
    }
    return out;
  }
}
