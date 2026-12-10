package dev.jorgeolea.logic.syntax;

import static org.assertj.core.api.Assertions.assertThat;

import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

class SyntaxPropertiesTest {

  @Property
  void parsingTheCanonicalFormGivesTheSameFormula(@ForAll("formulas") Formula f) {
    assertThat(Parser.parseFormula(Printer.canonical(f)).toOptional()).contains(f);
  }

  @Property
  void parsingTheParenthesizedFormGivesTheSameFormula(@ForAll("formulas") Formula f) {
    assertThat(Parser.parseFormula(Printer.parenthesized(f)).toOptional()).contains(f);
  }

  @Property
  void canonicalFormHasNoUnnecessaryParentheses(@ForAll("formulas") Formula f) {
    assertThat(Parser.parseFormula(Printer.canonical(f)).steps())
        .noneMatch(ParseStep.RedundantParentheses.class::isInstance);
  }

  @Property
  void parenthesizedOutputReducesToTheCanonicalOne(@ForAll("formulas") Formula f) {
    Formula reparsed = Parser.parseFormula(Printer.parenthesized(f)).toOptional().orElseThrow();
    assertThat(Printer.canonical(reparsed)).isEqualTo(Printer.canonical(f));
  }

  @Provide
  Arbitrary<Formula> formulas() {
    return FormulaArbitraries.formulas();
  }
}
