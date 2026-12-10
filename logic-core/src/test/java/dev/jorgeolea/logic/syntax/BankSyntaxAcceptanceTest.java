package dev.jorgeolea.logic.syntax;

import static org.assertj.core.api.Assertions.assertThat;

import dev.jorgeolea.logic.bank.BankEntry;
import dev.jorgeolea.logic.bank.BankLoader;
import dev.jorgeolea.logic.bank.BankPaths;
import dev.jorgeolea.logic.bank.ExerciseType;
import dev.jorgeolea.logic.bank.Logic;
import dev.jorgeolea.logic.trace.Result;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/**
 * Acceptance against bank/public and, when present, bank/uoc: every parse entry gives the expected
 * verdict and printings, and every formula of the other entries parses.
 */
class BankSyntaxAcceptanceTest {

  static Stream<BankEntry> propositional() {
    return Stream.concat(
            BankLoader.load(BankPaths.publicBank()).stream(),
            BankLoader.load(BankPaths.uocBank()).stream())
        .filter(e -> e.logic() == Logic.PROPOSITIONAL);
  }

  private static String name(BankEntry e) {
    return e.id() + " (" + e.source() + ")";
  }

  @TestFactory
  Stream<DynamicTest> parseEntries() {
    return propositional()
        .filter(e -> e.type() == ExerciseType.PARSE)
        .map(e -> DynamicTest.dynamicTest(name(e), () -> checkParse(e)));
  }

  private static void checkParse(BankEntry e) {
    String input = e.input().orElseThrow();
    Result<Formula> result = Parser.parseFormula(input);
    assertThat(result.isOk())
        .as(input + " " + result.errors())
        .isEqualTo(e.expected().get("wellFormed"));
    result
        .toOptional()
        .ifPresent(f -> {
          if (e.expected().get("canonical") instanceof String canonical) {
            assertThat(Printer.canonical(f)).isEqualTo(canonical);
          }
          if (e.expected().get("parenthesized") instanceof String parenthesized) {
            assertThat(Printer.parenthesized(f)).isEqualTo(parenthesized);
          }
        });
  }

  @TestFactory
  Stream<DynamicTest> everyOtherFormulaParses() {
    return propositional()
        .filter(e -> e.type() != ExerciseType.PARSE)
        .map(e ->
            DynamicTest.dynamicTest(
                name(e),
                () -> {
                  e.input().ifPresent(BankSyntaxAcceptanceTest::assertParses);
                  e.left().ifPresent(BankSyntaxAcceptanceTest::assertParses);
                  e.right().ifPresent(BankSyntaxAcceptanceTest::assertParses);
                  for (String clause : concat(e.clauses(), e.supportSet())) {
                    assertParses(clause);
                  }
                }));
  }

  private static List<String> concat(List<String> a, List<String> b) {
    return Stream.concat(a.stream(), b.stream()).toList();
  }

  private static void assertParses(String text) {
    boolean ok =
        text.contains("∴") ? Parser.parseArgument(text).isOk() : Parser.parseFormula(text).isOk();
    assertThat(ok).as(text).isTrue();
  }
}
