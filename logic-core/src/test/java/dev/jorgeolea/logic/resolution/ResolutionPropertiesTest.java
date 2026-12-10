package dev.jorgeolea.logic.resolution;

import static org.assertj.core.api.Assertions.assertThat;

import dev.jorgeolea.logic.semantics.Semantics;
import dev.jorgeolea.logic.syntax.Argument;
import dev.jorgeolea.logic.syntax.Formula;
import dev.jorgeolea.logic.syntax.FormulaArbitraries;
import java.util.List;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

/** Cross property: □ is reached if and only if the truth table says the argument is valid. */
class ResolutionPropertiesTest {

  private final Semantics semantics = Semantics.standard();
  private final Resolution resolution = Resolution.standard();

  @Property(tries = 300)
  void everyStrategyAgreesWithTheTruthTable(
      @ForAll("formulas") Formula p1,
      @ForAll("formulas") Formula p2,
      @ForAll("formulas") Formula c,
      @ForAll boolean simplify) {
    Argument argument = new Argument(List.of(p1, p2), c);
    var semantic = semantics.validity(argument).toOptional().orElseThrow();

    for (Strategy strategy : Strategy.values()) {
      ResolutionResult r =
          resolution.prove(argument, strategy, simplify).toOptional().orElseThrow();
      assertThat(r.valid()).as(strategy + " " + argument).isEqualTo(semantic.valid());
      if (semantic.valid()) {
        assertThat(r.inconsistentPremises())
            .as(strategy + " " + argument)
            .isEqualTo(semantic.inconsistentPremises());
      }
    }
  }

  @Property(tries = 300)
  void everyDerivationTheEngineWritesPassesTheChecker(
      @ForAll("formulas") Formula p1, @ForAll("formulas") Formula c) {
    Argument argument = new Argument(List.of(p1), c);
    for (Strategy strategy : Strategy.values()) {
      ResolutionResult r = resolution.prove(argument, strategy, false).toOptional().orElseThrow();
      if (r.valid() && !r.derivation().isEmpty()) {
        var checked =
            ResolutionChecker.check(r.clauses(), r.toText(), strategy != Strategy.GENERAL)
                .toOptional()
                .orElseThrow();
        assertThat(checked.valid()).as(strategy + "\n" + r.toText() + checked).isTrue();
      }
    }
  }

  @Provide
  Arbitrary<Formula> formulas() {
    return FormulaArbitraries.plainFormulas(2, "PQR");
  }
}
