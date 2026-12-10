package dev.jorgeolea.logic.hint;

import dev.jorgeolea.logic.normalform.Form;
import dev.jorgeolea.logic.normalform.NormalFormStep;
import dev.jorgeolea.logic.normalform.NormalForms;
import dev.jorgeolea.logic.syntax.Formula;
import dev.jorgeolea.logic.syntax.Printer;
import dev.jorgeolea.logic.trace.Step;
import java.util.List;
import java.util.Optional;

/** The next step towards a normal form: the step of the method and the law that applies. */
public final class NormalFormHints {

  private NormalFormHints() {}

  /** The first law the method applies to the formula, if it is not in normal form yet. */
  public static Optional<NormalFormStep.LawApplication> nextLaw(Formula formula, Form form) {
    return steps(formula, form).stream()
        .filter(s -> s instanceof NormalFormStep.LawApplication)
        .map(s -> (NormalFormStep.LawApplication) s)
        .findFirst();
  }

  public static Hint next(Formula formula, Form form) {
    String name = form == Form.CNF ? "FNC" : "FND";
    List<Step> steps = steps(formula, form);
    for (int i = 0; i < steps.size(); i++) {
      if (steps.get(i) instanceof NormalFormStep.LawApplication law) {
        int phase =
            steps.subList(i, steps.size()).stream()
                .filter(s -> s instanceof NormalFormStep.Phase)
                .map(s -> ((NormalFormStep.Phase) s).number())
                .findFirst()
                .orElse(5);
        return Hint.message(
            "Paso " + phase + " del método: " + phaseText(phase, form) + ".",
            "Aplica la ley " + law.law().label() + " (" + law.law().scheme() + ").",
            "Transforma "
                + Printer.canonical(law.before())
                + " en "
                + Printer.canonical(law.after())
                + ".");
      }
    }
    return Hint.message(
        "El enunciado ya está en " + name + ": " + Printer.canonical(formula) + ".",
        "No hace falta aplicar ninguna ley más.",
        "Escribe el resultado.");
  }

  private static List<Step> steps(Formula formula, Form form) {
    var result = NormalForms.of(formula, form);
    return result.isOk() ? result.steps() : List.of();
  }

  private static String phaseText(int phase, Form form) {
    return switch (phase) {
      case 1 -> "eliminar las implicaciones";
      case 2 -> "interiorizar las negaciones con De Morgan";
      case 3 -> "simplificar las dobles negaciones";
      case 4 -> form == Form.CNF ? "distribuir ∨ sobre ∧" : "distribuir ∧ sobre ∨";
      default -> "simplificar (idempotencia, complementariedad, ínfimo y supremo)";
    };
  }
}
