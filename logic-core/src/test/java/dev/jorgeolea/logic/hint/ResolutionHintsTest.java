package dev.jorgeolea.logic.hint;

import static org.assertj.core.api.Assertions.assertThat;

import dev.jorgeolea.logic.bank.BankEntry;
import dev.jorgeolea.logic.bank.BankLoader;
import dev.jorgeolea.logic.bank.BankPaths;
import dev.jorgeolea.logic.bank.ExerciseType;
import dev.jorgeolea.logic.bank.Logic;
import dev.jorgeolea.logic.normalform.Clause;
import dev.jorgeolea.logic.resolution.Resolution;
import dev.jorgeolea.logic.resolution.ResolutionChecker;
import dev.jorgeolea.logic.resolution.Strategy;
import dev.jorgeolea.logic.syntax.Parser;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

class ResolutionHintsTest {

  static List<Clause> set(String argument) {
    return Resolution.clauseSet(Parser.parseArgument(argument).toOptional().orElseThrow());
  }

  @Test
  void startsByWritingTheSet() {
    Hint h = ResolutionHints.next(set("P → Q, P ∴ Q"), "", Strategy.GENERAL);
    assertThat(h.line()).contains("1  ¬P ∨ Q  S");
  }

  @Test
  void linearEliminatesTheRightmostLiteral() {
    Hint h =
        ResolutionHints.next(set("P → Q, P ∴ Q"), "1 ¬P ∨ Q S\n2 P S\n3 ¬Q S", Strategy.LINEAR);
    assertThat(h.level(1)).contains("derecha");
    assertThat(h.line()).isPresent();
  }

  @Test
  void pointsToTheFirstWrongLine() {
    Hint h =
        ResolutionHints.next(
            set("P → Q, P ∴ Q"), "1 ¬P ∨ Q S\n2 P S\n3 ¬Q S\n4 P R 1, 2", Strategy.GENERAL);
    assertThat(h.level(1)).contains("línea 4");
    assertThat(h.line()).isEmpty();
  }

  @TestFactory
  Stream<DynamicTest> followingTheHintsReachesTheEmptyClause() {
    return Stream.concat(
            BankLoader.load(BankPaths.publicBank()).stream(),
            BankLoader.load(BankPaths.uocBank()).stream())
        .filter(
            e ->
                e.logic() == Logic.PROPOSITIONAL
                    && e.type() == ExerciseType.RESOLUTION
                    && e.input().isPresent()
                    && Boolean.TRUE.equals(e.expected().get("valid")))
        .flatMap(
            e ->
                Stream.of(Strategy.GENERAL, Strategy.LINEAR)
                    .map(s -> DynamicTest.dynamicTest(e.id() + " " + s, () -> follow(e, s))));
  }

  static void follow(BankEntry e, Strategy strategy) {
    List<Clause> set = set(e.input().orElseThrow());
    String text = "";
    for (int i = 0; i < 200; i++) {
      Hint h = ResolutionHints.next(set, text, strategy);
      if (h.line().isEmpty()) {
        break;
      }
      text = text.isEmpty() ? h.line().get() : text + "\n" + h.line().get();
      var checked =
          ResolutionChecker.check(set, text, strategy != Strategy.GENERAL).toOptional().orElseThrow();
      assertThat(checked.lines()).as(text).allMatch(l -> l.correct());
      if (checked.valid()) {
        return;
      }
    }
    throw new AssertionError("no se llega a □ siguiendo las pistas:\n" + text);
  }
}
