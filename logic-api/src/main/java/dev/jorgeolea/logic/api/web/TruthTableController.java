package dev.jorgeolea.logic.api.web;

import dev.jorgeolea.logic.api.dto.EquivalenceRequest;
import dev.jorgeolea.logic.api.dto.EquivalenceResponse;
import dev.jorgeolea.logic.api.dto.TextRequest;
import dev.jorgeolea.logic.api.dto.TruthTableResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@Tag(name = "Semántica")
public class TruthTableController {

  private final Engine engine;

  public TruthTableController(Engine engine) {
    this.engine = engine;
  }

  @PostMapping("/truth-table")
  @Operation(summary = "Tabla de verdad de un enunciado (clasificación) o de un razonamiento")
  public TruthTableResponse truthTable(@Valid @RequestBody TextRequest request) {
    if (Engine.isArgument(request.input())) {
      var argument = engine.argument(request.input());
      var result = engine.run(() -> engine.semantics().validity(argument));
      var v = result.value();
      var t = Mappers.table(v.table(), Mappers.steps(result.steps()));
      return new TruthTableResponse(
          t.atoms(),
          t.columns(),
          t.rows(),
          null,
          v.valid(),
          v.premiseColumns(),
          v.conclusionColumn(),
          v.counterexamples().stream().map(Object::toString).toList(),
          v.counterexampleRows(),
          v.inconsistentPremises(),
          t.steps());
    }
    var formula = engine.formula(request.input());
    var result = engine.run(() -> engine.semantics().truthTable(formula));
    var t = Mappers.table(result.value().table(), Mappers.steps(result.steps()));
    return new TruthTableResponse(
        t.atoms(),
        t.columns(),
        t.rows(),
        result.value().classification().yamlName(),
        null,
        null,
        null,
        null,
        null,
        null,
        t.steps());
  }

  @PostMapping("/equivalence")
  @Operation(summary = "Equivalencia de dos enunciados, con la interpretación que los distingue")
  public EquivalenceResponse equivalence(@Valid @RequestBody EquivalenceRequest request) {
    var left = engine.formula(request.left());
    var right = engine.formula(request.right());
    var result = engine.run(() -> engine.semantics().equivalence(left, right));
    var v = result.value();
    var steps = Mappers.steps(result.steps());
    return new EquivalenceResponse(
        v.equivalent(),
        v.distinguishing().map(Object::toString).orElse(null),
        Mappers.table(v.table(), null),
        Mappers.vf(v.leftValues()),
        Mappers.vf(v.rightValues()),
        steps);
  }
}
