package dev.jorgeolea.logic.resolution;

import static dev.jorgeolea.logic.resolution.ResolutionTestSupport.clauses;
import static org.assertj.core.api.Assertions.assertThat;

import dev.jorgeolea.logic.trace.ErrorCode;
import java.util.List;
import org.junit.jupiter.api.Test;

class ResolutionCheckerTest {

  private static final List<dev.jorgeolea.logic.normalform.Clause> SET =
      clauses("¬K ∨ L", "¬L ∨ M", "K", "¬M");

  private static CheckedResolution check(String text, boolean linear) {
    return ResolutionChecker.check(SET, text, linear).toOptional().orElseThrow();
  }

  @Test
  void correctResolution() {
    CheckedResolution c =
        check(
            """
            1  ¬K ∨ L  S
            2  ¬L ∨ M  S
            3  K       S
            4  ¬M      S
            5  L       R 3, 1
            6  M       R 5, 2
            7  □       R 6, 4
            """,
            false);

    assertThat(c.valid()).isTrue();
    assertThat(c.lines()).allMatch(LineVerdict::correct);
  }

  @Test
  void wrongResolvent() {
    CheckedResolution c =
        check(
            """
            1  ¬K ∨ L  S
            3  K       S
            5  M       R 3, 1
            """,
            false);

    assertThat(c.valid()).isFalse();
    assertThat(c.lines().get(2).errors().getFirst().code()).isEqualTo(ErrorCode.WRONG_RESOLVENT);
  }

  @Test
  void eliminatingTwoPairsAtOnceIsDetected() {
    CheckedResolution c =
        ResolutionChecker.check(
                clauses("A ∨ B", "¬A ∨ ¬B"),
                """
                1  A ∨ B    S
                2  ¬A ∨ ¬B  S
                3  □        R 1, 2
                """,
                false)
            .toOptional()
            .orElseThrow();

    assertThat(c.lines().get(2).errors().getFirst().code()).isEqualTo(ErrorCode.TWO_PAIRS_AT_ONCE);
  }

  @Test
  void initialClauseMustBeInTheSet() {
    CheckedResolution c = check("1  ¬K ∨ M  S", false);

    assertThat(c.lines().getFirst().errors().getFirst().code())
        .isEqualTo(ErrorCode.CLAUSE_NOT_IN_SET);
  }

  @Test
  void referencesMustBeEarlierLines() {
    CheckedResolution c =
        check(
            """
            1  K  S
            2  L  R 1, 3
            3  ¬K ∨ L  S
            """,
            false);

    assertThat(c.lines().get(1).errors().getFirst().code()).isEqualTo(ErrorCode.WRONG_REFERENCES);
  }

  @Test
  void mustEndInTheEmptyClause() {
    CheckedResolution c =
        check(
            """
            1  ¬K ∨ L  S
            2  K       S
            3  L       R 2, 1
            """,
            false);

    assertThat(c.valid()).isFalse();
    assertThat(c.errors()).extracting(e -> e.code()).contains(ErrorCode.EMPTY_CLAUSE_NOT_REACHED);
  }

  @Test
  void simplificationArrowRemovesRepeatedLiterals() {
    CheckedResolution c =
        ResolutionChecker.check(
                clauses("¬P ∨ Q", "¬P ∨ ¬Q", "P"),
                """
                1  ¬P ∨ Q   S
                2  ¬P ∨ ¬Q  S
                3  P        S
                4  ¬P ∨ ¬P  R 1, 2
                5  ¬P       ↓ 4
                6  □        R 5, 3
                """,
                false)
            .toOptional()
            .orElseThrow();

    assertThat(c.valid()).isTrue();
  }

  @Test
  void linearModeRequiresTheRightmostLiteral() {
    CheckedResolution c =
        ResolutionChecker.check(
                clauses("P ∨ Q", "¬P", "¬Q"),
                """
                1  P ∨ Q  S
                2  ¬P     S
                3  ¬Q     S
                4  Q      R 1, 2
                5  □      R 4, 3
                """,
                true)
            .toOptional()
            .orElseThrow();

    assertThat(c.lines().get(3).errors().getFirst().code())
        .isEqualTo(ErrorCode.RIGHTMOST_LITERAL_NOT_ELIMINATED);
  }

  @Test
  void linearModeRequiresThePreviousTrunk() {
    CheckedResolution c =
        ResolutionChecker.check(
                clauses("P ∨ Q", "¬Q", "¬P", "R"),
                """
                1  P ∨ Q  S
                2  ¬Q     S
                3  ¬P     S
                4  R      S
                5  P      R 1, 2
                6  Q      R 3, 1
                """,
                true)
            .toOptional()
            .orElseThrow();

    assertThat(c.lines().get(5).errors().getFirst().code()).isEqualTo(ErrorCode.NOT_LINEAR);
  }

  @Test
  void malformedLine() {
    var result = ResolutionChecker.check(SET, "1  ¬K ∨ L  X 3", false);

    assertThat(result.isOk()).isFalse();
    assertThat(result.errors().getFirst().code()).isEqualTo(ErrorCode.MALFORMED_LINE);
  }

  @Test
  void aTautologicalResolventIsDiscardedNotWritten() {
    var set =
        java.util.List.of(
            dev.jorgeolea.logic.normalform.Clause.of(
                dev.jorgeolea.logic.normalform.Literal.positive('P'),
                dev.jorgeolea.logic.normalform.Literal.positive('Q')),
            dev.jorgeolea.logic.normalform.Clause.of(
                dev.jorgeolea.logic.normalform.Literal.negative('P'),
                dev.jorgeolea.logic.normalform.Literal.negative('Q')));
    var checked =
        ResolutionChecker.check(set, "1 P ∨ Q S\n2 ¬P ∨ ¬Q S\n3 Q ∨ ¬Q R 1, 2", false)
            .toOptional()
            .orElseThrow();
    org.assertj.core.api.Assertions.assertThat(checked.lines().get(2).errors())
        .extracting(e -> e.code())
        .containsExactly(dev.jorgeolea.logic.trace.ErrorCode.WRONG_RESOLVENT);
  }
}
