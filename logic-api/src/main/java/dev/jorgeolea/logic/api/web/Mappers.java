package dev.jorgeolea.logic.api.web;

import dev.jorgeolea.logic.api.dto.CheckResponse;
import dev.jorgeolea.logic.api.dto.ErrorDto;
import dev.jorgeolea.logic.api.dto.StepDto;
import dev.jorgeolea.logic.api.dto.TruthTableResponse;
import dev.jorgeolea.logic.semantics.TruthTable;
import dev.jorgeolea.logic.syntax.Printer;
import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.Step;
import java.util.List;

/** Engine model to DTOs. */
final class Mappers {

  private Mappers() {}

  static List<StepDto> steps(List<? extends Step> steps) {
    return steps.stream().map(s -> new StepDto(s.rule(), s.description())).toList();
  }

  static List<ErrorDto> errors(List<EngineError> errors, Explanations explanations) {
    return errors.stream()
        .map(e -> new ErrorDto(e.code().name(), e.message(), explanations.error(e.code().name())))
        .toList();
  }

  static String vf(boolean b) {
    return b ? "V" : "F";
  }

  static List<String> vf(List<Boolean> values) {
    return values.stream().map(Mappers::vf).toList();
  }

  static TruthTableResponse table(TruthTable t, List<StepDto> steps) {
    return new TruthTableResponse(
        t.atoms().stream().map(a -> String.valueOf(a.name())).toList(),
        t.columns().stream().map(Printer::canonical).toList(),
        t.rows().stream()
            .map(r -> new TruthTableResponse.Row(vf(r.interpretation().values()), vf(r.values())))
            .toList(),
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        steps);
  }

  static CheckResponse.LineVerdict line(
      int number,
      Integer level,
      String formula,
      String rule,
      List<EngineError> errors,
      Explanations explanations) {
    return new CheckResponse.LineVerdict(
        number, level, formula, rule, errors.isEmpty(), errors(errors, explanations));
  }
}
