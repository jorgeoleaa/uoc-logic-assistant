package dev.jorgeolea.logic.bench;

import dev.jorgeolea.logic.normalform.NormalForms;
import dev.jorgeolea.logic.semantics.Semantics;
import dev.jorgeolea.logic.syntax.Formula;
import dev.jorgeolea.logic.syntax.Parser;
import java.util.concurrent.TimeUnit;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

/**
 * Truth tables and CNF by number of atoms, to set {@code logic.limits.max-atoms} with data.
 *
 * <p>Run: {@code ./mvnw -pl logic-bench -am package -DskipTests} and then {@code java -cp
 * "logic-bench/target/classes:logic-core/target/classes:$(cat cp.txt)" org.openjdk.jmh.Main}, or
 * from the IDE with {@link #main}.
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@Warmup(iterations = 2, time = 1)
@Measurement(iterations = 3, time = 1)
@Fork(1)
public class EngineBenchmark {

  @Param({"4", "6", "8", "10", "12"})
  public int atoms;

  private Formula formula;
  private final Semantics semantics = new Semantics(26);

  /** (A ∨ B) ∧ (¬B ∨ C) ∧ ... ∧ (¬Y ∨ Z) → A: one clause per atom, worst case for the table. */
  @Setup
  public void setUp() {
    StringBuilder s = new StringBuilder("(A ∨ B)");
    for (int i = 1; i < atoms - 1; i++) {
      s.append(" ∧ (¬")
          .append((char) ('A' + i))
          .append(" ∨ ")
          .append((char) ('A' + i + 1))
          .append(")");
    }
    formula =
        Parser.parseFormula("(" + s + ") → A ∨ " + (char) ('A' + atoms - 1))
            .toOptional()
            .orElseThrow();
  }

  @Benchmark
  public Object truthTable() {
    return semantics.truthTable(formula);
  }

  @Benchmark
  public Object dnf() {
    return NormalForms.dnf(formula);
  }

  @Benchmark
  public Object cnf() {
    return NormalForms.cnf(formula);
  }

  public static void main(String[] args) throws Exception {
    org.openjdk.jmh.Main.main(args);
  }
}
