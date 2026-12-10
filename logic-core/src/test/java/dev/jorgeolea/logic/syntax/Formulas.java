package dev.jorgeolea.logic.syntax;

/** Short constructors for tests. */
public final class Formulas {

  private Formulas() {}

  public static Atom atom(char name) {
    return new Atom(name);
  }

  public static Not not(Formula f) {
    return new Not(f);
  }

  public static And and(Formula l, Formula r) {
    return new And(l, r);
  }

  public static Or or(Formula l, Formula r) {
    return new Or(l, r);
  }

  public static Implies implies(Formula l, Formula r) {
    return new Implies(l, r);
  }

  public static final Atom P = atom('P');
  public static final Atom Q = atom('Q');
  public static final Atom R = atom('R');
  public static final Atom S = atom('S');
}
