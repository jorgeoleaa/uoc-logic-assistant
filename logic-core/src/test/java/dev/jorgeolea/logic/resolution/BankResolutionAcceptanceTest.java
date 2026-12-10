package dev.jorgeolea.logic.resolution;

import static dev.jorgeolea.logic.resolution.ResolutionTestSupport.asSets;
import static dev.jorgeolea.logic.resolution.ResolutionTestSupport.clause;
import static org.assertj.core.api.Assertions.assertThat;

import dev.jorgeolea.logic.bank.BankEntry;
import dev.jorgeolea.logic.bank.BankLoader;
import dev.jorgeolea.logic.bank.BankPaths;
import dev.jorgeolea.logic.bank.ExerciseType;
import dev.jorgeolea.logic.bank.Logic;
import dev.jorgeolea.logic.normalform.Clause;
import dev.jorgeolea.logic.syntax.Parser;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/**
 * Resolution against the bank: the verdict of the strategy, the clause set, and the solucionario's
 * own derivation passes the checker. The bank stores only the module's final tree, so the engine's
 * tree is not compared line by line.
 */
class BankResolutionAcceptanceTest {

  static Stream<BankEntry> entries() {
    return Stream.concat(
            BankLoader.load(BankPaths.publicBank()).stream(),
            BankLoader.load(BankPaths.uocBank()).stream())
        .filter(e -> e.logic() == Logic.PROPOSITIONAL && e.type() == ExerciseType.RESOLUTION);
  }

  @TestFactory
  Stream<DynamicTest> verdicts() {
    return entries()
        .map(e ->
            DynamicTest.dynamicTest(
                e.id() + " (" + e.source() + ")",
                () -> {
                  Strategy strategy = Strategy.fromYaml(e.strategy().orElse("general"));
                  ResolutionResult r;
                  if (e.input().isPresent()) {
                    r =
                        Resolution.standard()
                            .prove(
                                Parser.parseArgument(e.input().get()).toOptional().orElseThrow(),
                                strategy,
                                false)
                            .toOptional()
                            .orElseThrow();
                    if (!e.clauses().isEmpty()) {
                      assertThat(asSets(r.clauses()))
                          .isEqualTo(
                              asSets(
                                  e.clauses().stream()
                                      .map(ResolutionTestSupport::clause)
                                      .toList()));
                    }
                  } else {
                    r =
                        Resolution.standard()
                            .refute(clauses(e.clauses()), clauses(e.supportSet()), strategy)
                            .toOptional()
                            .orElseThrow();
                  }
                  assertThat(r.valid()).isEqualTo(e.expected().get("valid"));
                  if (e.expected().get("inconsistentPremises") instanceof Boolean inconsistent
                      && r.valid()) {
                    assertThat(r.inconsistentPremises()).isEqualTo(inconsistent);
                  }
                }));
  }

  @TestFactory
  Stream<DynamicTest> solucionarioDerivationsPassTheChecker() {
    return entries()
        .filter(e -> e.solution().isPresent() && Boolean.TRUE.equals(e.expected().get("valid")))
        .map(e ->
            DynamicTest.dynamicTest(
                e.id() + " (" + e.source() + ")",
                () -> {
                  boolean linear = e.strategy().orElse("general").equals("linear");
                  CheckedResolution c =
                      ResolutionChecker.check(clauses(e.clauses()), e.solution().get(), linear)
                          .toOptional()
                          .orElseThrow();
                  assertThat(c.valid()).as(c.toString()).isTrue();
                }));
  }

  private static List<Clause> clauses(List<String> texts) {
    return texts.stream().map(t -> clause(t)).toList();
  }
}
