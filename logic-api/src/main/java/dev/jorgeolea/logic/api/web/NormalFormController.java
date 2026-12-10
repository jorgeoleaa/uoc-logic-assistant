package dev.jorgeolea.logic.api.web;

import dev.jorgeolea.logic.api.dto.NormalFormRequest;
import dev.jorgeolea.logic.api.dto.NormalFormResponse;
import dev.jorgeolea.logic.normalform.Clause;
import dev.jorgeolea.logic.normalform.Form;
import dev.jorgeolea.logic.normalform.NormalForms;
import dev.jorgeolea.logic.syntax.Printer;
import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.ErrorCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@Tag(name = "Formas normales")
public class NormalFormController {

  private final Engine engine;

  public NormalFormController(Engine engine) {
    this.engine = engine;
  }

  @PostMapping("/normal-form")
  @Operation(summary = "Forma normal conjuntiva o disyuntiva, con la ley aplicada en cada paso")
  public NormalFormResponse normalForm(@Valid @RequestBody NormalFormRequest request) {
    var formula = engine.formula(request.input());
    if (formula.atoms().size() > engine.maxAtoms()) {
      throw Engine.error(
          EngineError.of(
              ErrorCode.TOO_MANY_ATOMS,
              "El enunciado tiene "
                  + formula.atoms().size()
                  + " átomos y el límite es "
                  + engine.maxAtoms()));
    }
    Form form = request.form() == NormalFormRequest.Type.CNF ? Form.CNF : Form.DNF;
    var result = engine.run(() -> NormalForms.of(formula, form));
    var nf = result.value();
    return new NormalFormResponse(
        request.form().name(),
        Printer.canonical(nf.formula()),
        nf.clauses().stream().map(Clause::toString).toList(),
        Mappers.steps(result.steps()));
  }
}
