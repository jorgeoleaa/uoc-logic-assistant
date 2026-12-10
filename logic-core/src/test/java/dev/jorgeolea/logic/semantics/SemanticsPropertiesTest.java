package dev.jorgeolea.logic.semantics;

import static org.assertj.core.api.Assertions.assertThat;

import dev.jorgeolea.logic.syntax.And;
import dev.jorgeolea.logic.syntax.Argument;
import dev.jorgeolea.logic.syntax.Formula;
import dev.jorgeolea.logic.syntax.FormulaArbitraries;
import dev.jorgeolea.logic.syntax.Not;
import java.util.List;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

class SemanticsPropertiesTest {

  private final Semantics semantics = Semantics.standard();

  @Property
  void tableHasTwoToTheNRowsAndFirstRowAllTrue(@ForAll("formulas") Formula f) {
    TruthTable t = semantics.truthTable(f).toOptional().orElseThrow().table();

    assertThat(t.rows()).hasSize(1 << t.atoms().size());
    assertThat(t.rows().getFirst().interpretation().values()).allMatch(v -> v);
    assertThat(t.columns().getLast()).isEqualTo(f);
  }

  @Property
  void tautologyIffNegationIsAntinomy(@ForAll("formulas") Formula f) {
    boolean tautology =
        semantics.truthTable(f).toOptional().orElseThrow().classification()
            == Classification.TAUTOLOGY;
    boolean negationAntinomy =
        semantics.truthTable(new Not(f)).toOptional().orElseThrow().classification()
            == Classification.ANTINOMY;

    assertThat(tautology).isEqualTo(negationAntinomy);
  }

  @Property
  void validIffPremisesAndNegatedConclusionAreUnsatisfiable(
      @ForAll("formulas") Formula p1,
      @ForAll("formulas") Formula p2,
      @ForAll("formulas") Formula c) {
    boolean valid =
        semantics.validity(new Argument(List.of(p1, p2), c)).toOptional().orElseThrow().valid();
    Classification joint =
        semantics
            .truthTable(new And(new And(p1, p2), new Not(c)))
            .toOptional()
            .orElseThrow()
            .classification();

    assertThat(valid).isEqualTo(joint == Classification.ANTINOMY);
  }

  @Property
  void counterexamplesMakePremisesTrueAndConclusionFalse(
      @ForAll("formulas") Formula p, @ForAll("formulas") Formula c) {
    ValidityVerdict v = semantics.validity(new Argument(List.of(p), c)).toOptional().orElseThrow();

    assertThat(v.counterexamples())
        .allSatisfy(i -> {
          assertThat(Evaluator.evaluate(p, i)).isTrue();
          assertThat(Evaluator.evaluate(c, i)).isFalse();
        });
    assertThat(v.valid()).isEqualTo(v.counterexamples().isEmpty());
  }

  @Property
  void equivalenceIsReflexiveAndDoubleNegationHolds(@ForAll("formulas") Formula f) {
    assertThat(semantics.equivalence(f, f).toOptional().orElseThrow().equivalent()).isTrue();
    assertThat(
            semantics.equivalence(f, new Not(new Not(f))).toOptional().orElseThrow().equivalent())
        .isTrue();
  }

  @Property
  void equivalenceIsSymmetric(@ForAll("formulas") Formula a, @ForAll("formulas") Formula b) {
    assertThat(semantics.equivalence(a, b).toOptional().orElseThrow().equivalent())
        .isEqualTo(semantics.equivalence(b, a).toOptional().orElseThrow().equivalent());
  }

  @Provide
  Arbitrary<Formula> formulas() {
    return FormulaArbitraries.formulas(3, "PQR");
  }
}
