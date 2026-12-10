package dev.jorgeolea.logic.trace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

class ResultTest {

  private static final Step S1 = new TestStep("E∧", "De A ∧ B se obtiene A");
  private static final Step S2 = new TestStep("I∨", "De A se obtiene A ∨ C");
  private static final EngineError E1 = EngineError.of(ErrorCode.NOT_FREE);

  @Test
  void okCarriesTheValueAndTheSteps() {
    Result<String> result = Result.ok("A", List.of(S1, S2));

    assertThat(result.isOk()).isTrue();
    assertThat(result.toOptional()).contains("A");
    assertThat(result.steps()).containsExactly(S1, S2);
    assertThat(result.errors()).isEmpty();
  }

  @Test
  void okWithoutSteps() {
    assertThat(Result.ok(1).steps()).isEmpty();
  }

  @Test
  void failedCarriesTheErrorsAndThePartialTrace() {
    Result<String> result = Result.failed(List.of(E1), List.of(S1));

    assertThat(result.isOk()).isFalse();
    assertThat(result.toOptional()).isEmpty();
    assertThat(result.errors()).containsExactly(E1);
    assertThat(result.steps()).containsExactly(S1);
  }

  @Test
  void failedFromASingleError() {
    Result<String> result = Result.failed(E1);

    assertThat(result.errors()).containsExactly(E1);
    assertThat(result.steps()).isEmpty();
  }

  @Test
  void failedNeedsAtLeastOneError() {
    assertThatThrownBy(() -> Result.failed(List.of(), List.of()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void rejectsNulls() {
    assertThatThrownBy(() -> Result.ok(null)).isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> Result.ok("A", null)).isInstanceOf(NullPointerException.class);
    List<Step> withNull = new ArrayList<>();
    withNull.add(null);
    assertThatThrownBy(() -> Result.ok("A", withNull)).isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> Result.failed((EngineError) null))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void listsAreCopiedAndUnmodifiable() {
    List<Step> steps = new ArrayList<>(List.of(S1));
    Result<String> result = Result.ok("A", steps);
    steps.add(S2);

    assertThat(result.steps()).containsExactly(S1);
    assertThatThrownBy(() -> result.steps().add(S2))
        .isInstanceOf(UnsupportedOperationException.class);
    assertThatThrownBy(() -> result.errors().add(E1))
        .isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void mapKeepsTheSteps() {
    Result<Integer> result = Result.ok("ABC", List.of(S1)).map(String::length);

    assertThat(result).isEqualTo(Result.ok(3, List.of(S1)));
  }

  @Test
  void flatMapAppendsTheNextSteps() {
    Result<Integer> result =
        Result.ok("ABC", List.of(S1)).flatMap(s -> Result.ok(s.length(), List.of(S2)));

    assertThat(result).isEqualTo(Result.ok(3, List.of(S1, S2)));
  }

  @Test
  void flatMapIntoAFailureKeepsTheWholeTrace() {
    Result<Integer> result =
        Result.ok("ABC", List.of(S1)).flatMap(s -> Result.failed(List.of(E1), List.of(S2)));

    assertThat(result).isEqualTo(Result.failed(List.of(E1), List.of(S1, S2)));
  }

  @Test
  void aFailureShortCircuits() {
    AtomicBoolean called = new AtomicBoolean();
    Result<String> failed = Result.failed(List.of(E1), List.of(S1));

    Result<Integer> mapped =
        failed.map(s -> {
          called.set(true);
          return s.length();
        });
    Result<Integer> flatMapped =
        failed.flatMap(s -> {
          called.set(true);
          return Result.ok(1);
        });

    assertThat(called).isFalse();
    assertThat(mapped).isEqualTo(Result.failed(List.of(E1), List.of(S1)));
    assertThat(flatMapped).isEqualTo(Result.failed(List.of(E1), List.of(S1)));
  }

  @Test
  void functionsMustNotReturnNull() {
    assertThatThrownBy(() -> Result.ok("A").map(s -> null))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> Result.ok("A").flatMap(s -> null))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void patternMatchingIsExhaustive() {
    Result<String> result = Result.ok("A");

    String text =
        switch (result) {
          case Result.Ok<String>(String value, List<Step> steps) -> "ok " + value;
          case Result.Failed<String>(List<EngineError> errors, List<Step> steps) -> "failed";
        };

    assertThat(text).isEqualTo("ok A");
  }
}
