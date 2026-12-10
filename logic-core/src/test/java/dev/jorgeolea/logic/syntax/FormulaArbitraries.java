package dev.jorgeolea.logic.syntax;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;

/** Random formulas for property tests, over a few atoms and the two constants. */
public final class FormulaArbitraries {

  private FormulaArbitraries() {}

  public static Arbitrary<Formula> formulas() {
    return formulas(4, "PQRS");
  }

  public static Arbitrary<Formula> formulas(int depth, String atoms) {
    Arbitrary<Formula> leaf =
        Arbitraries.frequencyOf(
            net.jqwik.api.Tuple.of(
                10,
                Arbitraries.of(atoms.chars().mapToObj(c -> (Formula) new Atom((char) c)).toList())),
            net.jqwik.api.Tuple.of(1, Arbitraries.of(new Top(), new Bottom())));
    return formulas(depth, leaf);
  }

  /** Formulas without ■ and □. */
  public static Arbitrary<Formula> plainFormulas(int depth, String atoms) {
    return formulas(
        depth, Arbitraries.of(atoms.chars().mapToObj(c -> (Formula) new Atom((char) c)).toList()));
  }

  private static Arbitrary<Formula> formulas(int depth, Arbitrary<Formula> leaf) {
    if (depth == 0) {
      return leaf;
    }
    Arbitrary<Formula> sub = Arbitraries.lazy(() -> formulas(depth - 1, leaf));
    return Arbitraries.frequencyOf(
        net.jqwik.api.Tuple.of(3, leaf),
        net.jqwik.api.Tuple.of(2, sub.map(Not::new)),
        net.jqwik.api.Tuple.of(2, net.jqwik.api.Combinators.combine(sub, sub).as(And::new)),
        net.jqwik.api.Tuple.of(2, net.jqwik.api.Combinators.combine(sub, sub).as(Or::new)),
        net.jqwik.api.Tuple.of(2, net.jqwik.api.Combinators.combine(sub, sub).as(Implies::new)));
  }
}
