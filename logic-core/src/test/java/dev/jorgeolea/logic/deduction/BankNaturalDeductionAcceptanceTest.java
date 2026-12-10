package dev.jorgeolea.logic.deduction;

import static org.assertj.core.api.Assertions.assertThat;

import dev.jorgeolea.logic.bank.BankEntry;
import dev.jorgeolea.logic.bank.BankLoader;
import dev.jorgeolea.logic.bank.BankPaths;
import dev.jorgeolea.logic.bank.ExerciseType;
import dev.jorgeolea.logic.bank.Logic;
import dev.jorgeolea.logic.syntax.Parser;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/**
 * Natural deduction against the bank: the verifier accepts the correct proofs and gives, on the
 * wrong ones, at least the expected code at the expected line.
 */
class BankNaturalDeductionAcceptanceTest {

  static Stream<BankEntry> entries(String mode) {
    return Stream.concat(
            BankLoader.load(BankPaths.publicBank()).stream(),
            BankLoader.load(BankPaths.uocBank()).stream())
        .filter(e ->
            e.logic() == Logic.PROPOSITIONAL
                && e.type() == ExerciseType.NATURAL_DEDUCTION
                && e.mode().orElseThrow().equals(mode));
  }

  @TestFactory
  Stream<DynamicTest> basicMode() {
    return entries("basic").map(BankNaturalDeductionAcceptanceTest::test);
  }

  @TestFactory
  Stream<DynamicTest> fullMode() {
    return entries("full").map(BankNaturalDeductionAcceptanceTest::test);
  }

  static DynamicTest test(BankEntry e) {
    return DynamicTest.dynamicTest(
        e.id() + " (" + e.source() + ")",
        () -> {
          var argument = Parser.parseArgument(e.input().orElseThrow()).toOptional().orElseThrow();
          ProofVerdict v =
              ProofVerifier.verify(
                      argument, e.solution().orElseThrow(), Mode.fromYaml(e.mode().orElseThrow()))
                  .toOptional()
                  .orElseThrow();
          assertThat(v.valid()).as(v.toString()).isEqualTo(e.expected().get("valid"));
          if (e.expected().get("errors") instanceof List<?> errors) {
            for (Object o : errors) {
              Map<?, ?> error = (Map<?, ?>) o;
              int line = ((Number) error.get("line")).intValue();
              assertThat(ProofTestSupport.codes(v, line).stream().map(Enum::name))
                  .as("line " + line + " " + v)
                  .contains((String) error.get("code"));
            }
          }
        });
  }
}
