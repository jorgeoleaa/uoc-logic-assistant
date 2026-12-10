package dev.jorgeolea.logic.deduction;

import static dev.jorgeolea.logic.syntax.Printer.canonical;

import dev.jorgeolea.logic.syntax.*;
import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.ErrorCode;
import java.util.ArrayList;
import java.util.List;

/** E∨: A ∨ B, a subproof from A to C and another from B to C, give C. */
final class OrEliminationRule implements RuleValidator {
  @Override
  public List<EngineError> validate(ProofContext c, int i) {
    var closed = c.closedBy(i);
    var first = closed.flatMap(c::previousSibling);
    if (first.isEmpty()) {
      return List.of(
          EngineError.of(
              ErrorCode.RULE_NOT_APPLICABLE,
              "E∨ cierra dos subdeducciones seguidas, una por cada disyuntando"));
    }
    List<Integer> numbers = c.lines.get(i).refs();
    List<EngineError> errors = new ArrayList<>();
    if (numbers.size() != 3) {
      c.accessible(i, errors);
      return errors;
    }
    var disjunction = c.index(numbers.get(0)).filter(x -> x < i);
    if (disjunction.isEmpty()) {
      return List.of(
          EngineError.of(
              ErrorCode.WRONG_REFERENCES,
              "La línea " + numbers.get(0) + " no existe o no está antes"));
    }
    if (!c.scope(disjunction.get()).isAncestorOrSelfOf(c.scope(i))) {
      return List.of(
          EngineError.of(
              ErrorCode.INACCESSIBLE_REFERENCE, "La línea " + numbers.get(0) + " no es accesible"));
    }
    if (!Subproofs.accessibleFrom(c, first.get(), numbers.get(1), errors)
        || !Subproofs.accessibleFrom(c, closed.get(), numbers.get(2), errors)) {
      return errors;
    }
    Formula d = c.lines.get(disjunction.get()).formula();
    Formula h1 = c.lines.get(first.get().hypothesis).formula();
    Formula h2 = c.lines.get(closed.get().hypothesis).formula();
    Formula c1 = c.lines.get(c.index(numbers.get(1)).orElseThrow()).formula();
    Formula c2 = c.lines.get(c.index(numbers.get(2)).orElseThrow()).formula();
    Formula f = c.lines.get(i).formula();
    if (!(d instanceof Or or)) {
      return List.of(
          EngineError.of(
              ErrorCode.RULE_NOT_APPLICABLE,
              "E∨ se aplica a una disyunción y " + canonical(d) + " no lo es"));
    }
    if (!((or.left().equals(h1) && or.right().equals(h2))
        || (or.left().equals(h2) && or.right().equals(h1)))) {
      return List.of(
          EngineError.of(
              ErrorCode.RULE_NOT_APPLICABLE,
              "Las hipótesis de las subdeducciones tienen que ser los disyuntandos de "
                  + canonical(d)));
    }
    if (!c1.equals(f) || !c2.equals(f)) {
      return List.of(
          EngineError.of(
              ErrorCode.RULE_NOT_APPLICABLE,
              "Las dos subdeducciones tienen que llegar a " + canonical(f)));
    }
    return List.of();
  }
}
