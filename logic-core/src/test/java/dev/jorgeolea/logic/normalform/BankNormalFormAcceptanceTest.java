package dev.jorgeolea.logic.normalform;

import static org.assertj.core.api.Assertions.assertThat;

import dev.jorgeolea.logic.bank.BankEntry;
import dev.jorgeolea.logic.bank.BankLoader;
import dev.jorgeolea.logic.bank.BankPaths;
import dev.jorgeolea.logic.bank.ExerciseType;
import dev.jorgeolea.logic.bank.Logic;
import dev.jorgeolea.logic.semantics.Semantics;
import dev.jorgeolea.logic.syntax.Formula;
import dev.jorgeolea.logic.syntax.Parser;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/**
 * Normal forms against the bank. The solucionario's order of literals and clauses is not fixed by
 * the specification, so the result is compared as a set of sets of literals, and checked to be
 * equivalent to the expected formula.
 */
class BankNormalFormAcceptanceTest {

  @TestFactory
  Stream<DynamicTest> normalForms() {
    return Stream.concat(
            BankLoader.load(BankPaths.publicBank()).stream(),
            BankLoader.load(BankPaths.uocBank()).stream())
        .filter(e -> e.logic() == Logic.PROPOSITIONAL && e.type() == ExerciseType.NORMAL_FORM)
        .map(e -> DynamicTest.dynamicTest(e.id() + " (" + e.source() + ")", () -> check(e)));
  }

  private static void check(BankEntry e) {
    Formula input = Parser.parseFormula(e.input().orElseThrow()).toOptional().orElseThrow();
    Formula expected =
        Parser.parseFormula((String) e.expected().get("result")).toOptional().orElseThrow();
    boolean cnf = e.form().orElseThrow().equals("CNF");
    NormalForm actual =
        (cnf ? NormalForms.cnf(input) : NormalForms.dnf(input)).toOptional().orElseThrow();

    assertThat(
            Semantics.standard()
                .equivalence(actual.formula(), expected)
                .toOptional()
                .orElseThrow()
                .equivalent())
        .isTrue();
    NormalForm expectedForm = cnf ? NormalForm.readCnf(expected) : NormalForm.readDnf(expected);
    assertThat(asSets(actual.clauses())).isEqualTo(asSets(expectedForm.clauses()));
  }

  private static Set<Set<Literal>> asSets(List<Clause> clauses) {
    Set<Set<Literal>> sets = new HashSet<>();
    for (Clause c : clauses) {
      sets.add(new HashSet<>(c.literals()));
    }
    return sets;
  }
}
