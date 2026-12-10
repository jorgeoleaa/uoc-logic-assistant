package dev.jorgeolea.logic.deduction;

import static dev.jorgeolea.logic.deduction.ProofTestSupport.basic;
import static dev.jorgeolea.logic.deduction.ProofTestSupport.codes;
import static org.assertj.core.api.Assertions.assertThat;

import dev.jorgeolea.logic.trace.ErrorCode;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** The nine basic rules, each with correct and incorrect uses (the module's examples as guide). */
class BasicRulesTest {

  @Nested
  class AndIntroduction {
    @Test
    void eitherOrder() {
      assertThat(basic("P, Q ∴ Q ∧ P", "1 P P\n2 Q P\n3 Q ∧ P I∧ 1, 2").valid()).isTrue();
    }

    @Test
    void conjunctMustBeFree() {
      var v = basic("P, R ∨ Q, ¬S ∴ P ∧ Q", "1 P P\n2 R ∨ Q P\n3 ¬S P\n4 P ∧ Q I∧ 1, 2");
      assertThat(codes(v, 4)).containsExactly(ErrorCode.NOT_FREE);
    }

    @Test
    void needsTwoReferences() {
      var v = basic("P ∴ P ∧ Q", "1 P P\n2 P ∧ Q I∧ 1");
      assertThat(codes(v, 2)).containsExactly(ErrorCode.WRONG_REFERENCES);
    }
  }

  @Nested
  class AndElimination {
    @Test
    void eitherConjunct() {
      assertThat(basic("P ∧ Q ∴ Q", "1 P ∧ Q P\n2 Q E∧ 1").valid()).isTrue();
    }

    @Test
    void uocPrecedenceMakesItAnImplication() {
      var v = basic("R ∧ T → P ∴ R", "1 R ∧ T → P P\n2 R E∧ 1");
      assertThat(codes(v, 2)).containsExactly(ErrorCode.RULE_NOT_APPLICABLE);
    }

    @Test
    void notOnANegatedConjunction() {
      var v = basic("¬(A ∧ B) ∴ ¬A", "1 ¬(A ∧ B) P\n2 ¬A E∧ 1");
      assertThat(codes(v, 2)).containsExactly(ErrorCode.RULE_NOT_APPLICABLE);
    }
  }

  @Nested
  class OrIntroduction {
    @Test
    void anyOtherDisjunct() {
      assertThat(basic("P ∴ R ∨ P", "1 P P\n2 R ∨ P I∨ 1").valid()).isTrue();
    }

    @Test
    void resultMustBeADisjunction() {
      var v = basic("B → (C → D) ∴ A ∨ B → (C → D)", "1 B → (C → D) P\n2 A ∨ B → (C → D) I∨ 1");
      assertThat(codes(v, 2)).containsExactly(ErrorCode.RULE_NOT_APPLICABLE);
    }
  }

  @Nested
  class ImplicationElimination {
    @Test
    void referencesInAnyOrder() {
      assertThat(basic("P, P → Q ∴ Q", "1 P P\n2 P → Q P\n3 Q E→ 1, 2").valid()).isTrue();
    }

    @Test
    void backwardsHasASpecificMessage() {
      var v = basic("Q, T → Q ∴ T", "1 Q P\n2 T → Q P\n3 T E→ 1, 2");
      assertThat(codes(v, 3)).containsExactly(ErrorCode.RULE_NOT_APPLICABLE);
      assertThat(v.lines().get(2).errors().getFirst().message()).contains("al revés");
    }
  }

  @Nested
  class ImplicationIntroduction {
    @Test
    void closesTheSubproof() {
      assertThat(
              basic(
                      "P → Q, Q → R ∴ P → R",
                      """
                      1 P → Q P
                      2 Q → R P
                      3 | P H
                      4 | Q E→ 3, 1
                      5 | R E→ 4, 2
                      6 P → R I→ 3, 5
                      """)
                  .valid())
          .isTrue();
    }

    @Test
    void needsASubproofClosingHere() {
      var v =
          basic(
              "A → B, B → C ∴ A → (B → C)",
              """
              1 A → B P
              2 B → C P
              3 | A H
              4 | B E→ 1, 3
              5 | C E→ 2, 4
              6 | B → C I→ 4, 5
              7 A → (B → C) I→ 3, 6
              """);
      assertThat(codes(v, 6)).containsExactly(ErrorCode.RULE_NOT_APPLICABLE);
      assertThat(codes(v, 7)).isEmpty();
    }

    @Test
    void theoremWithoutPremises() {
      assertThat(basic("∴ P → P", "1 | P H\n2 P → P I→ 1, 1").valid()).isTrue();
    }
  }

  @Nested
  class NegationIntroduction {
    @Test
    void contradictionInTheSubproof() {
      assertThat(
              basic(
                      "P → Q, ¬Q ∴ ¬P",
                      """
                      1 P → Q P
                      2 ¬Q P
                      3 | P H
                      4 | Q E→ 3, 1
                      5 | ¬Q it 2
                      6 ¬P I¬ 3, 4, 5
                      """)
                  .valid())
          .isTrue();
    }

    @Test
    void needsAContradiction() {
      var v = basic("P → Q ∴ ¬P", "1 P → Q P\n2 | P H\n3 | Q E→ 2, 1\n4 ¬P I¬ 2, 3, 3");
      assertThat(codes(v, 4)).containsExactly(ErrorCode.RULE_NOT_APPLICABLE);
    }
  }

  @Nested
  class NegationElimination {
    @Test
    void doubleNegation() {
      assertThat(basic("¬¬P ∴ P", "1 ¬¬P P\n2 P E¬ 1").valid()).isTrue();
    }

    @Test
    void singleNegationIsNotEnough() {
      var v = basic("¬P ∴ P", "1 ¬P P\n2 P E¬ 1");
      assertThat(codes(v, 2)).containsExactly(ErrorCode.RULE_NOT_APPLICABLE);
    }
  }

  @Nested
  class OrElimination {
    private static final String PROOF =
        """
        1 P ∨ Q P
        2 P → R P
        3 Q → R P
        4 | P H
        5 | R E→ 4, 2
        6 | Q H
        7 | R E→ 6, 3
        8 R E∨ 1, 5, 7
        """;

    @Test
    void proofByCases() {
      assertThat(basic("P ∨ Q, P → R, Q → R ∴ R", PROOF).valid()).isTrue();
    }

    @Test
    void theTwoSubproofsAreIndependent() {
      var v =
          basic(
              "P ∨ Q, Q → T, P → S ∧ T ∴ S",
              """
              1 P ∨ Q P
              2 Q → T P
              3 P → S ∧ T P
              4 | P H
              5 | S ∧ T E→ 3, 4
              6 | S E∧ 5
              7 | Q H
              8 | S E∧ 5
              9 S E∨ 1, 6, 8
              """);
      assertThat(codes(v, 8)).containsExactly(ErrorCode.INACCESSIBLE_REFERENCE);
    }

    @Test
    void casesMustEndInTheSameFormula() {
      var v =
          basic(
              "P ∨ Q, P → R, Q → S ∴ R",
              """
              1 P ∨ Q P
              2 P → R P
              3 Q → S P
              4 | P H
              5 | R E→ 4, 2
              6 | Q H
              7 | S E→ 6, 3
              8 R E∨ 1, 5, 7
              """);
      assertThat(codes(v, 8)).containsExactly(ErrorCode.RULE_NOT_APPLICABLE);
    }
  }

  @Nested
  class Iteration {
    @Test
    void fromAnOuterScope() {
      assertThat(basic("Q ∴ P → Q", "1 Q P\n2 | P H\n3 | Q it 1\n4 P → Q I→ 2, 3").valid())
          .isTrue();
    }

    @Test
    void neverOutwards() {
      var v =
          basic(
              "P → Q ∧ R ∴ Q ∧ R",
              """
              1 P → Q ∧ R P
              2 | P H
              3 | Q ∧ R E→ 1, 2
              4 | R E∧ 3
              5 P → R I→ 2, 4
              6 Q ∧ R it 3
              """);
      assertThat(codes(v, 6)).containsExactly(ErrorCode.INACCESSIBLE_REFERENCE);
      assertThat(v.valid()).isFalse();
    }

    @Test
    void mustCopyTheWholeLine() {
      var v = basic("P ∧ Q ∴ P", "1 P ∧ Q P\n2 P it 1");
      assertThat(codes(v, 2)).containsExactly(ErrorCode.NOT_FREE);
    }
  }

  @Test
  void andEliminationGivesTheLeftConjunctToo() {
    assertThat(basic("P ∧ Q ∴ P", "1 P ∧ Q P\n2 P E∧ 1").valid()).isTrue();
  }

  @Test
  void orIntroductionWithTheDisjunctOnTheLeft() {
    assertThat(basic("P ∴ P ∨ R", "1 P P\n2 P ∨ R I∨ 1").valid()).isTrue();
  }

  @Test
  void tooManyReferencesAreRejected() {
    assertThat(codes(basic("P ∴ P ∧ P", "1 P P\n2 P ∧ P I∧ 1, 1, 1"), 2))
        .containsExactly(ErrorCode.WRONG_REFERENCES);
    assertThat(codes(basic("P ∧ Q ∴ P", "1 P ∧ Q P\n2 P E∧ 1, 1"), 2))
        .containsExactly(ErrorCode.WRONG_REFERENCES);
  }
}
