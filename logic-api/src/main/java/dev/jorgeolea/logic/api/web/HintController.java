package dev.jorgeolea.logic.api.web;

import dev.jorgeolea.logic.api.dto.HintRequest;
import dev.jorgeolea.logic.api.dto.HintResponse;
import dev.jorgeolea.logic.api.dto.NormalFormRequest;
import dev.jorgeolea.logic.deduction.Mode;
import dev.jorgeolea.logic.hint.Hint;
import dev.jorgeolea.logic.hint.NaturalDeductionHints;
import dev.jorgeolea.logic.hint.NormalFormHints;
import dev.jorgeolea.logic.hint.ResolutionHints;
import dev.jorgeolea.logic.normalform.Form;
import dev.jorgeolea.logic.resolution.Resolution;
import dev.jorgeolea.logic.resolution.Strategy;
import dev.jorgeolea.logic.trace.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/hints")
@Tag(name = "Pistas")
public class HintController {

  private final Engine engine;

  public HintController(Engine engine) {
    this.engine = engine;
  }

  @PostMapping
  @Operation(summary = "Pista en tres niveles: enfoque, regla o ley, y líneas o subenunciados")
  public HintResponse hint(@Valid @RequestBody HintRequest request) {
    String state = request.state() == null ? "" : request.state();
    engine.checkLength(state);
    Hint hint =
        switch (request.type()) {
          case "normal-form" -> {
            var formula = engine.formula(request.input());
            Form form = request.form() == NormalFormRequest.Type.DNF ? Form.DNF : Form.CNF;
            yield engine.run(() -> Result.ok(NormalFormHints.next(formula, form))).value();
          }
          case "resolution" -> {
            var argument = engine.argument(request.input());
            Strategy strategy =
                Strategy.fromYaml(request.strategy() == null ? "general" : request.strategy());
            yield engine
                .run(() ->
                    Result.ok(
                        ResolutionHints.next(
                            Resolution.clauseSet(argument),
                            Resolution.supportSet(argument),
                            state,
                            strategy)))
                .value();
          }
          default -> {
            var argument = engine.argument(request.input());
            Mode mode = Mode.fromYaml(request.mode() == null ? "full" : request.mode());
            yield engine
                .run(() -> Result.ok(NaturalDeductionHints.next(argument, state, mode)))
                .value();
          }
        };
    int level = request.level();
    return new HintResponse(level, hint.level(level), level == 3 ? hint.line().orElse(null) : null);
  }
}
