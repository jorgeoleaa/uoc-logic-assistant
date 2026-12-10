package dev.jorgeolea.logic.api.web;

import dev.jorgeolea.logic.api.dto.ParseResponse;
import dev.jorgeolea.logic.api.dto.TextRequest;
import dev.jorgeolea.logic.syntax.Argument;
import dev.jorgeolea.logic.syntax.Formula;
import dev.jorgeolea.logic.syntax.Parser;
import dev.jorgeolea.logic.syntax.Printer;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/formulas")
@Tag(name = "Sintaxis")
public class FormulaController {

  private final Engine engine;

  public FormulaController(Engine engine) {
    this.engine = engine;
  }

  @PostMapping("/parse")
  @Operation(summary = "Lee un enunciado o un razonamiento con la precedencia de la UOC")
  public ParseResponse parse(@Valid @RequestBody TextRequest request) {
    engine.checkLength(request.input());
    if (Engine.isArgument(request.input())) {
      var result = engine.run(() -> Parser.parseArgument(request.input()));
      Argument a = result.value();
      String parenthesized =
          a.premises().stream().map(Printer::parenthesized).collect(Collectors.joining(", "))
              + (a.premises().isEmpty() ? "∴ " : " ∴ ")
              + Printer.parenthesized(a.conclusion());
      return new ParseResponse(
          "argument",
          Printer.canonical(a),
          parenthesized,
          a.atoms().stream().map(x -> String.valueOf(x.name())).toList(),
          Mappers.steps(result.steps()));
    }
    var result = engine.run(() -> Parser.parseFormula(request.input()));
    Formula f = result.value();
    return new ParseResponse(
        "formula",
        Printer.canonical(f),
        Printer.parenthesized(f),
        f.atoms().stream().map(x -> String.valueOf(x.name())).toList(),
        Mappers.steps(result.steps()));
  }
}
