package dev.jorgeolea.logic.trace;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Combinators;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

/** Algebraic laws of {@link Result}: traces compose in order and failures short-circuit. */
class ResultPropertiesTest {

  @Property
  void mapWithIdentityChangesNothing(@ForAll("results") Result<Integer> r) {
    assertThat(r.map(Function.identity())).isEqualTo(r);
  }

  @Property
  void mapComposes(@ForAll("results") Result<Integer> r) {
    Function<Integer, Integer> f = x -> x + 1;
    Function<Integer, String> g = String::valueOf;

    assertThat(r.map(f).map(g)).isEqualTo(r.map(f.andThen(g)));
  }

  @Property
  void flatMapLeftIdentity(
      @ForAll int value, @ForAll("functions") Function<Integer, Result<Integer>> f) {
    assertThat(Result.ok(value).flatMap(f)).isEqualTo(f.apply(value));
  }

  @Property
  void flatMapRightIdentity(@ForAll("results") Result<Integer> r) {
    assertThat(r.flatMap(Result::ok)).isEqualTo(r);
  }

  @Property
  void flatMapIsAssociative(
      @ForAll("results") Result<Integer> r,
      @ForAll("functions") Function<Integer, Result<Integer>> f,
      @ForAll("functions") Function<Integer, Result<Integer>> g) {
    assertThat(r.flatMap(f).flatMap(g)).isEqualTo(r.flatMap(x -> f.apply(x).flatMap(g)));
  }

  @Property
  void flatMapConcatenatesTheSteps(
      @ForAll("okResults") Result<Integer> r,
      @ForAll("functions") Function<Integer, Result<Integer>> f) {
    Result<Integer> next = f.apply(r.toOptional().orElseThrow());
    List<Step> expected = new ArrayList<>(r.steps());
    expected.addAll(next.steps());

    Result<Integer> combined = r.flatMap(f);

    assertThat(combined.steps()).isEqualTo(expected);
    assertThat(combined.errors()).isEqualTo(next.errors());
    assertThat(combined.toOptional()).isEqualTo(next.toOptional());
  }

  @Provide
  Arbitrary<Result<Integer>> results() {
    return Arbitraries.oneOf(okResults(), failedResults());
  }

  @Provide
  Arbitrary<Result<Integer>> okResults() {
    return Combinators.combine(Arbitraries.integers(), steps()).as(Result::ok);
  }

  Arbitrary<Result<Integer>> failedResults() {
    return Combinators.combine(errors().list().ofMinSize(1).ofMaxSize(3), steps())
        .as(Result::failed);
  }

  /** Functions that add their own steps, and fail for some inputs. */
  @Provide
  Arbitrary<Function<Integer, Result<Integer>>> functions() {
    return Combinators.combine(Arbitraries.integers().between(2, 5), steps(), errors())
        .as((modulus, steps, error) ->
            x ->
                Math.floorMod(x, modulus) == 0
                    ? Result.failed(List.of(error), steps)
                    : Result.ok(x * 2 + 1, steps));
  }

  private Arbitrary<List<Step>> steps() {
    Arbitrary<Step> step =
        Arbitraries.of("E∧", "I∨", "E→", "Distributividad 5b")
            .map(rule -> (Step) new TestStep(rule, "Paso " + rule));
    return step.list().ofMaxSize(4);
  }

  private Arbitrary<EngineError> errors() {
    return Arbitraries.of(ErrorCode.class).map(EngineError::of);
  }
}
