package dev.jorgeolea.logic.deduction;

import static org.assertj.core.api.Assertions.assertThat;

import dev.jorgeolea.logic.bank.BankLoader;
import dev.jorgeolea.logic.bank.BankPaths;
import dev.jorgeolea.logic.bank.ExerciseType;
import dev.jorgeolea.logic.bank.Logic;
import dev.jorgeolea.logic.syntax.Parser;
import dev.jorgeolea.logic.syntax.Printer;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/** Plan, phase 4: a valid proof stays valid when correct iteration lines are added. */
class IterationPreservesValidityTest {

  @TestFactory
  Stream<DynamicTest> addingIterationsKeepsTheProofValid() {
    return Stream.concat(
            BankLoader.load(BankPaths.publicBank()).stream(),
            BankLoader.load(BankPaths.uocBank()).stream())
        .filter(e ->
            e.logic() == Logic.PROPOSITIONAL
                && e.type() == ExerciseType.NATURAL_DEDUCTION
                && Boolean.TRUE.equals(e.expected().get("valid"))
                && !BankNaturalDeductionAcceptanceTest.KNOWN_DISCREPANCIES.containsKey(e.id()))
        .map(e ->
            DynamicTest.dynamicTest(
                e.id(),
                () -> {
                  var argument =
                      Parser.parseArgument(e.input().orElseThrow()).toOptional().orElseThrow();
                  Mode mode = Mode.fromYaml(e.mode().orElseThrow());
                  var lines =
                      ProofParser.parse(e.solution().orElseThrow()).toOptional().orElseThrow();
                  StringBuilder proof = new StringBuilder(e.solution().orElseThrow().strip());
                  int next = lines.getLast().number() + 1;
                  for (ProofLine l : lines) {
                    if (l.level() == 0) {
                      proof
                          .append("\n")
                          .append(next++)
                          .append("  ")
                          .append(Printer.canonical(l.formula()))
                          .append("  it ")
                          .append(l.number());
                    }
                  }
                  var v =
                      ProofVerifier.verify(argument, proof.toString(), mode)
                          .toOptional()
                          .orElseThrow();
                  assertThat(v.valid()).as(proof.toString()).isTrue();
                }));
  }
}
