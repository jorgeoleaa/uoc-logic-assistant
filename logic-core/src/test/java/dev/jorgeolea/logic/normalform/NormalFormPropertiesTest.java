package dev.jorgeolea.logic.normalform;

import static org.assertj.core.api.Assertions.assertThat;

import dev.jorgeolea.logic.semantics.Semantics;
import dev.jorgeolea.logic.syntax.Formula;
import dev.jorgeolea.logic.syntax.FormulaArbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

class NormalFormPropertiesTest {

  private final Semantics semantics = Semantics.standard();

  @Property
  void cnfIsEquivalentAndInCnf(@ForAll("formulas") Formula f) {
    NormalForm n = NormalForms.cnf(f).toOptional().orElseThrow();

    assertThat(semantics.equivalence(f, n.formula()).toOptional().orElseThrow().equivalent())
        .isTrue();
    assertThat(NormalForms.isCnf(n.formula())).isTrue();
  }

  @Property
  void dnfIsEquivalentAndInDnf(@ForAll("formulas") Formula f) {
    NormalForm n = NormalForms.dnf(f).toOptional().orElseThrow();

    assertThat(semantics.equivalence(f, n.formula()).toOptional().orElseThrow().equivalent())
        .isTrue();
    assertThat(NormalForms.isDnf(n.formula())).isTrue();
  }

  @Property
  void normalFormsAreStable(@ForAll("formulas") Formula f) {
    NormalForm cnf = NormalForms.cnf(f).toOptional().orElseThrow();
    NormalForm dnf = NormalForms.dnf(f).toOptional().orElseThrow();

    assertThat(NormalForms.cnf(cnf.formula()).toOptional().orElseThrow().clauses())
        .isEqualTo(cnf.clauses());
    assertThat(NormalForms.dnf(dnf.formula()).toOptional().orElseThrow().clauses())
        .isEqualTo(dnf.clauses());
  }

  @Property
  void printedFormReadsBackAsTheSameFormula(@ForAll("formulas") Formula f) {
    NormalForm n = NormalForms.cnf(f).toOptional().orElseThrow();

    assertThat(dev.jorgeolea.logic.syntax.Parser.parseFormula(n.toString()).toOptional())
        .contains(n.formula());
  }

  @Provide
  Arbitrary<Formula> formulas() {
    return FormulaArbitraries.formulas(3, "PQR");
  }
}
