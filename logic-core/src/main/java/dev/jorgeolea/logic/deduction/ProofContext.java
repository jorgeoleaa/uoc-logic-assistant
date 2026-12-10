package dev.jorgeolea.logic.deduction;

import dev.jorgeolea.logic.syntax.Argument;
import dev.jorgeolea.logic.syntax.Formula;
import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.ErrorCode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** What a rule validator can see: the argument, the lines and the scopes. */
final class ProofContext {

  final Argument argument;
  final Mode mode;
  final List<ProofLine> lines;
  private final Map<Integer, Integer> indexByNumber = new HashMap<>();
  private final List<Scope> scopeOfLine = new ArrayList<>();
  private final List<Scope> closedByLine = new ArrayList<>(); // innermost subproof the line closes
  private final List<Scope> scopes = new ArrayList<>();

  ProofContext(Argument argument, Mode mode, List<ProofLine> lines) {
    this.argument = argument;
    this.mode = mode;
    this.lines = List.copyOf(lines);
    Scope main = new Scope(0, null, -1);
    scopes.add(main);
    List<Scope> stack = new ArrayList<>(List.of(main));
    for (int i = 0; i < lines.size(); i++) {
      ProofLine line = lines.get(i);
      indexByNumber.putIfAbsent(line.number(), i);
      int target = line.rule() == Rule.HYPOTHESIS ? Math.max(line.level() - 1, 0) : line.level();
      Scope closed = null;
      while (stack.size() - 1 > target) {
        closed = stack.removeLast();
      }
      while (stack.size() - 1 < target) {
        stack.add(newScope(stack.getLast(), i)); // malformed: a level without its hypothesis
      }
      if (line.rule() == Rule.HYPOTHESIS && line.level() > 0) {
        stack.add(newScope(stack.getLast(), i));
      }
      for (Scope s : stack) {
        s.last = i;
      }
      scopeOfLine.add(stack.getLast());
      closedByLine.add(line.rule() == Rule.HYPOTHESIS ? null : closed);
    }
  }

  private Scope newScope(Scope parent, int hypothesis) {
    Scope s = new Scope(scopes.size(), parent, hypothesis);
    scopes.add(s);
    return s;
  }

  Scope scope(int index) {
    return scopeOfLine.get(index);
  }

  Optional<Integer> index(int number) {
    return Optional.ofNullable(indexByNumber.get(number));
  }

  /** The subproof this line closes, when its level is one less than the previous line's. */
  Optional<Scope> closedBy(int index) {
    Scope closed = closedByLine.get(index);
    return closed != null && closed.parent == scope(index) ? Optional.of(closed) : Optional.empty();
  }

  /** For a hypothesis at the same level as the previous line: the subproof it closes. */
  Optional<Scope> siblingClosedBy(int index) {
    ProofLine line = lines.get(index);
    if (index == 0
        || line.rule() != Rule.HYPOTHESIS
        || line.level() == 0
        || lines.get(index - 1).level() != line.level()) {
      return Optional.empty();
    }
    Scope s = scope(index - 1);
    while (s != null && s.depth > line.level()) {
      s = s.parent;
    }
    return Optional.ofNullable(s).filter(x -> x.depth == line.level());
  }

  /** The subproof with the same parent that ended right before {@code s} was opened. */
  Optional<Scope> previousSibling(Scope s) {
    return scopes.stream()
        .filter(o -> o != s && o.parent == s.parent && o.last == s.hypothesis - 1)
        .filter(o -> o.hypothesis >= 0 && lines.get(o.hypothesis).rule() == Rule.HYPOTHESIS)
        .findFirst();
  }

  /**
   * Resolves references that must be accessible from the line: they exist, come before it, and are
   * in its scope or an enclosing one. Adds the errors and returns empty on failure.
   */
  Optional<List<Formula>> accessible(int index, List<EngineError> errors) {
    return references(index, scope(index), errors);
  }

  /** As {@link #accessible} but from inside a given scope (for the rules that close it). */
  Optional<List<Formula>> references(int index, Scope from, List<EngineError> errors) {
    ProofLine line = lines.get(index);
    if (line.refs().size() != line.rule().references()) {
      errors.add(
          EngineError.of(
              ErrorCode.WRONG_REFERENCES,
              line.rule().symbol()
                  + " necesita "
                  + line.rule().references()
                  + (line.rule().references() == 1 ? " referencia" : " referencias")
                  + " y se han indicado "
                  + line.refs().size()));
      return Optional.empty();
    }
    List<Formula> formulas = new ArrayList<>();
    for (int ref : line.refs()) {
      Optional<Integer> r = index(ref).filter(x -> x < index);
      if (r.isEmpty()) {
        errors.add(
            EngineError.of(
                ErrorCode.WRONG_REFERENCES, "La línea " + ref + " no existe o no está antes"));
        return Optional.empty();
      }
      if (!scope(r.get()).isAncestorOrSelfOf(from)) {
        errors.add(
            EngineError.of(
                ErrorCode.INACCESSIBLE_REFERENCE,
                "La línea "
                    + ref
                    + " está en una subdeducción ya cerrada o independiente: no es accesible"));
        return Optional.empty();
      }
      formulas.add(lines.get(r.get()).formula());
    }
    return Optional.of(formulas);
  }

  /** Whether {@code part} occurs strictly inside {@code whole}. */
  static boolean properSubformula(Formula part, Formula whole) {
    return switch (whole) {
      case dev.jorgeolea.logic.syntax.Not n ->
          n.operand().equals(part) || properSubformula(part, n.operand());
      case dev.jorgeolea.logic.syntax.Binary b ->
          b.left().equals(part)
              || b.right().equals(part)
              || properSubformula(part, b.left())
              || properSubformula(part, b.right());
      default -> false;
    };
  }

  /** NOT_FREE when the formula only appears inside a referenced line; otherwise the fallback. */
  static EngineError notFreeOr(Formula needed, List<Formula> refs, EngineError fallback) {
    for (Formula f : refs) {
      if (properSubformula(needed, f)) {
        return EngineError.of(
            ErrorCode.NOT_FREE,
            dev.jorgeolea.logic.syntax.Printer.canonical(needed)
                + " no aparece libre: solo es parte de "
                + dev.jorgeolea.logic.syntax.Printer.canonical(f));
      }
    }
    return fallback;
  }
}
