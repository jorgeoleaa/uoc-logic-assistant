package dev.jorgeolea.logic.api.web;

import dev.jorgeolea.logic.api.dto.CheckResponse;
import dev.jorgeolea.logic.api.dto.ResolutionCheckRequest;
import dev.jorgeolea.logic.api.dto.ResolutionRequest;
import dev.jorgeolea.logic.api.dto.ResolutionResponse;
import dev.jorgeolea.logic.normalform.Clause;
import dev.jorgeolea.logic.resolution.DerivationLine;
import dev.jorgeolea.logic.resolution.Resolution;
import dev.jorgeolea.logic.resolution.ResolutionChecker;
import dev.jorgeolea.logic.resolution.Strategy;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/resolution")
@Tag(name = "Resolución")
public class ResolutionController {

  private final Engine engine;
  private final Explanations explanations;

  public ResolutionController(Engine engine, Explanations explanations) {
    this.engine = engine;
    this.explanations = explanations;
  }

  @PostMapping
  @Operation(summary = "Resolución general, lineal o con conjunto de apoyo")
  public ResolutionResponse resolve(@Valid @RequestBody ResolutionRequest request) {
    var argument = engine.argument(request.input());
    Strategy strategy =
        Strategy.fromYaml(request.strategy() == null ? "general" : request.strategy());
    var result =
        engine.run(
            () -> engine.resolution().prove(argument, strategy, request.simplifyOrDefault()));
    var r = result.value();
    return new ResolutionResponse(
        strategy.yamlName(),
        r.clauses().stream().map(Clause::toString).toList(),
        r.supportSet().stream().map(Clause::toString).toList(),
        r.valid(),
        r.inconsistentPremises(),
        r.derivation().stream().map(ResolutionController::line).toList(),
        r.toText(),
        Mappers.steps(r.revokedDecisions()),
        Mappers.steps(result.steps()));
  }

  @PostMapping("/check")
  @Operation(summary = "Comprueba una resolución escrita, línea a línea")
  public CheckResponse check(@Valid @RequestBody ResolutionCheckRequest request) {
    var argument = engine.argument(request.input());
    engine.checkLength(request.text());
    var set = Resolution.clauseSet(argument);
    var checked =
        engine
            .run(() -> ResolutionChecker.check(set, request.text(), request.linearOrDefault()))
            .value();
    return new CheckResponse(
        checked.valid(),
        checked.lines().stream()
            .map(l -> Mappers.line(l.number(), null, null, null, l.errors(), explanations))
            .toList(),
        Mappers.errors(checked.errors(), explanations),
        null);
  }

  private static ResolutionResponse.Line line(DerivationLine l) {
    return switch (l.origin()) {
      case DerivationLine.Origin.Initial i ->
          new ResolutionResponse.Line(l.number(), l.clause().toString(), "S", null, null);
      case DerivationLine.Origin.Resolvent r ->
          new ResolutionResponse.Line(
              l.number(),
              l.clause().toString(),
              "R " + r.trunk() + ", " + r.lateral(),
              r.trunk(),
              r.lateral());
    };
  }
}
