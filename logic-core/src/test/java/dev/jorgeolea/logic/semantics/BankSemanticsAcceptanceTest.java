package dev.jorgeolea.logic.semantics;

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

/** Truth tables, validity and equivalence against bank/public and, when present, bank/uoc. */
class BankSemanticsAcceptanceTest {

  private final Semantics semantics = Semantics.standard();

  private static Stream<BankEntry> entries(ExerciseType type) {
    return Stream.concat(
            BankLoader.load(BankPaths.publicBank()).stream(),
            BankLoader.load(BankPaths.uocBank()).stream())
        .filter(e -> e.logic() == Logic.PROPOSITIONAL && e.type() == type);
  }

  private static DynamicTest test(BankEntry e, Runnable check) {
    return DynamicTest.dynamicTest(e.id() + " (" + e.source() + ")", check::run);
  }

  private static List<String> vf(List<Boolean> values) {
    return values.stream().map(b -> b ? "V" : "F").toList();
  }

  private static List<String> names(TruthTable t) {
    return t.atoms().stream().map(a -> String.valueOf(a.name())).toList();
  }

  @TestFactory
  Stream<DynamicTest> truthTables() {
    return entries(ExerciseType.TRUTH_TABLE)
        .map(e ->
            test(
                e,
                () -> {
                  var formula =
                      Parser.parseFormula(e.input().orElseThrow()).toOptional().orElseThrow();
                  FormulaTable t = semantics.truthTable(formula).toOptional().orElseThrow();
                  assertThat(names(t.table())).isEqualTo(e.expected().get("atoms"));
                  assertThat(vf(t.values())).isEqualTo(e.expected().get("values"));
                  if (e.expected().get("classification") instanceof String c) {
                    assertThat(t.classification().yamlName()).isEqualTo(c);
                  }
                }));
  }

  @TestFactory
  Stream<DynamicTest> validity() {
    return entries(ExerciseType.VALIDITY)
        .map(e ->
            test(
                e,
                () -> {
                  var argument =
                      Parser.parseArgument(e.input().orElseThrow()).toOptional().orElseThrow();
                  ValidityVerdict v = semantics.validity(argument).toOptional().orElseThrow();
                  assertThat(v.valid()).isEqualTo(e.expected().get("valid"));
                  if (e.expected().get("inconsistentPremises") instanceof Boolean inconsistent) {
                    assertThat(v.inconsistentPremises()).isEqualTo(inconsistent);
                  }
                  if (e.expected().get("counterexamples") instanceof List<?> expected) {
                    List<Map<String, String>> actual =
                        v.counterexamples().stream().map(Interpretation::toVf).toList();
                    if (e.id().startsWith("pub-")) {
                      assertThat(actual).isEqualTo(expected);
                    } else {
                      // The solucionario may give only some of them.
                      assertThat(actual)
                          .containsAll(
                              expected.stream().map(m -> (Map<String, String>) m).toList());
                    }
                  }
                }));
  }

  @TestFactory
  Stream<DynamicTest> equivalence() {
    return entries(ExerciseType.EQUIVALENCE)
        .map(e ->
            test(
                e,
                () -> {
                  var left = Parser.parseFormula(e.left().orElseThrow()).toOptional().orElseThrow();
                  var right =
                      Parser.parseFormula(e.right().orElseThrow()).toOptional().orElseThrow();
                  EquivalenceVerdict v =
                      semantics.equivalence(left, right).toOptional().orElseThrow();
                  assertThat(v.equivalent()).isEqualTo(e.expected().get("equivalent"));
                  if (e.expected().get("atoms") != null) {
                    assertThat(names(v.table())).isEqualTo(e.expected().get("atoms"));
                    assertThat(vf(v.leftValues())).isEqualTo(e.expected().get("leftValues"));
                    assertThat(vf(v.rightValues())).isEqualTo(e.expected().get("rightValues"));
                  }
                }));
  }
}
