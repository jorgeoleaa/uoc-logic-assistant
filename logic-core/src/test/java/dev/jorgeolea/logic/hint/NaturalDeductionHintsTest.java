package dev.jorgeolea.logic.hint;

import static org.assertj.core.api.Assertions.assertThat;

import dev.jorgeolea.logic.bank.BankEntry;
import dev.jorgeolea.logic.bank.BankLoader;
import dev.jorgeolea.logic.bank.BankPaths;
import dev.jorgeolea.logic.bank.ExerciseType;
import dev.jorgeolea.logic.bank.Logic;
import dev.jorgeolea.logic.deduction.Mode;
import dev.jorgeolea.logic.deduction.ProofVerifier;
import dev.jorgeolea.logic.syntax.Argument;
import dev.jorgeolea.logic.syntax.Parser;
import java.util.List;
import org.junit.jupiter.api.Test;

class NaturalDeductionHintsTest {

  static Argument arg(String s) {
    return Parser.parseArgument(s).toOptional().orElseThrow();
  }

  @Test
  void anImplicationGoalOpensAHypothesis() {
    Hint h = NaturalDeductionHints.next(arg("Q ∴ P → Q"), "1 Q P", Mode.BASIC);
    assertThat(h.level(1)).contains("hipótesis");
    assertThat(h.level(2)).contains("I→");
    assertThat(h.line()).contains("2  | P  H");
  }

  @Test
  void startsWithThePremises() {
    Hint h = NaturalDeductionHints.next(arg("P, Q ∴ P ∧ Q"), "", Mode.BASIC);
    assertThat(h.line()).contains("1  P  P");
  }

  @Test
  void aNegationGoalLooksForAContradiction() {
    Hint h =
        NaturalDeductionHints.next(arg("P → Q, ¬Q ∴ ¬P"), "1 P → Q P\n2 ¬Q P", Mode.BASIC);
    assertThat(h.level(1)).contains("contradicción");
    assertThat(h.line()).contains("3  | P  H");
  }

  @Test
  void pointsToTheFirstWrongLine() {
    Hint h = NaturalDeductionHints.next(arg("K → L, L ∴ K"), "1 K → L P\n2 L P\n3 K E→ 1, 2", Mode.BASIC);
    assertThat(h.level(1)).contains("línea 3");
    assertThat(h.line()).isEmpty();
  }

  @Test
  void completeProof() {
    Hint h = NaturalDeductionHints.next(arg("P ∴ P"), "1 P P", Mode.BASIC);
    assertThat(h.level(1)).contains("terminada");
    assertThat(h.line()).isEmpty();
  }

  @Test
  void followingTheHintsProvesMostOfTheBank() {
    List<BankEntry> entries =
        java.util.stream.Stream.concat(
                BankLoader.load(BankPaths.publicBank()).stream(),
                BankLoader.load(BankPaths.uocBank()).stream())
            .filter(
                e ->
                    e.logic() == Logic.PROPOSITIONAL
                        && e.type() == ExerciseType.NATURAL_DEDUCTION
                        && Boolean.TRUE.equals(e.expected().get("valid")))
            .toList();
    int proved = 0;
    StringBuilder failures = new StringBuilder();
    for (BankEntry e : entries) {
      Argument a = arg(e.input().orElseThrow());
      String proof = "";
      boolean done = false;
      for (int i = 0; i < 150 && !done; i++) {
        Hint h = NaturalDeductionHints.next(a, proof, Mode.BASIC);
        if (h.line().isEmpty()) {
          break;
        }
        proof = proof.isEmpty() ? h.line().get() : proof + "\n" + h.line().get();
        var v = ProofVerifier.verify(a, proof, Mode.BASIC).toOptional().orElseThrow();
        assertThat(v.lines()).as(e.id() + "\n" + proof).allMatch(l -> l.correct());
        done = v.valid();
      }
      if (done) {
        proved++;
      } else {
        failures.append(e.id()).append(' ');
      }
    }
    assertThat(proved * 100 / Math.max(1, entries.size()))
        .as("probadas %d de %d; sin terminar: %s", proved, entries.size(), failures)
        .isGreaterThanOrEqualTo(80);
  }
}
