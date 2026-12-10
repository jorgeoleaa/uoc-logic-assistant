package dev.jorgeolea.logic.normalform;

import dev.jorgeolea.logic.syntax.Formula;
import dev.jorgeolea.logic.syntax.Printer;
import dev.jorgeolea.logic.trace.Step;
import java.util.Objects;

/** Steps of a normal-form computation. */
public sealed interface NormalFormStep extends Step {

  /**
   * One of the five steps of the module ended.
   *
   * @param number 1 to 5
   * @param result the whole formula after the step
   */
  record Phase(int number, Formula result) implements NormalFormStep {

    public Phase {
      Objects.requireNonNull(result, "result");
    }

    @Override
    public String rule() {
      return "Paso " + number;
    }

    @Override
    public String description() {
      String what =
          switch (number) {
            case 1 -> "Eliminar las implicaciones";
            case 2 -> "Interiorizar las negaciones con De Morgan";
            case 3 -> "Simplificar las dobles negaciones";
            case 4 -> "Distribuir";
            default -> "Simplificar";
          };
      return what + ": " + Printer.canonical(result);
    }
  }

  /**
   * A law applied to part of the formula.
   *
   * @param law the law
   * @param before the part before
   * @param after the part after
   */
  record LawApplication(Law law, Formula before, Formula after) implements NormalFormStep {

    public LawApplication {
      Objects.requireNonNull(law, "law");
      Objects.requireNonNull(before, "before");
      Objects.requireNonNull(after, "after");
    }

    @Override
    public String rule() {
      return law.label();
    }

    @Override
    public String description() {
      return Printer.canonical(before) + " = " + Printer.canonical(after);
    }
  }
}
