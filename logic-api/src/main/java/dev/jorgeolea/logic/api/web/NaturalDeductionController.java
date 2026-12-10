package dev.jorgeolea.logic.api.web;

import dev.jorgeolea.logic.api.dto.CheckResponse;
import dev.jorgeolea.logic.api.dto.NaturalDeductionRequest;
import dev.jorgeolea.logic.deduction.Mode;
import dev.jorgeolea.logic.deduction.ProofLine;
import dev.jorgeolea.logic.deduction.ProofParser;
import dev.jorgeolea.logic.deduction.ProofVerifier;
import dev.jorgeolea.logic.syntax.Printer;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.List;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/natural-deduction")
@Tag(name = "Deducción natural")
public class NaturalDeductionController {

  private final Engine engine;
  private final Explanations explanations;

  public NaturalDeductionController(Engine engine, Explanations explanations) {
    this.engine = engine;
    this.explanations = explanations;
  }

  @PostMapping("/check")
  @Operation(summary = "Comprueba una demostración, línea a línea, en modo basic o full")
  public CheckResponse check(@Valid @RequestBody NaturalDeductionRequest request) {
    var argument = engine.argument(request.input());
    engine.checkLength(request.proof());
    Mode mode = Mode.fromYaml(request.mode() == null ? "full" : request.mode());
    List<ProofLine> lines = Engine.unwrap(ProofParser.parse(request.proof()));
    var result = engine.run(() -> ProofVerifier.verify(argument, lines, mode));
    var verdict = result.value();
    List<CheckResponse.LineVerdict> out = new ArrayList<>();
    for (int i = 0; i < lines.size(); i++) {
      ProofLine line = lines.get(i);
      out.add(
          Mappers.line(
              line.number(),
              line.level(),
              Printer.canonical(line.formula()),
              line.comment(),
              verdict.lines().get(i).errors(),
              explanations));
    }
    return new CheckResponse(
        verdict.valid(),
        out,
        Mappers.errors(verdict.errors(), explanations),
        Mappers.steps(result.steps()));
  }
}
