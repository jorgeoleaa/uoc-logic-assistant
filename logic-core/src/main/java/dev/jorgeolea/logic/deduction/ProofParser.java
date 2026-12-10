package dev.jorgeolea.logic.deduction;

import dev.jorgeolea.logic.syntax.Formula;
import dev.jorgeolea.logic.syntax.Parser;
import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.ErrorCode;
import dev.jorgeolea.logic.trace.Result;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads a proof, one line per row: number, one {@code |} per subproof level, formula, and the
 * comment ({@code P}, {@code H} or a rule with its references).
 */
public final class ProofParser {

  private static final Pattern NUMBER = Pattern.compile("^\\s*(\\d+)\\.?\\s+(.*)$");
  private static final Pattern REFS = Pattern.compile("^(.*?)\\s+(\\d+(?:\\s*,\\s*\\d+)*)\\s*$");
  private static final Pattern RULE = Pattern.compile("^(.*?)\\s+(\\S+)\\s*$");

  private ProofParser() {}

  public static Result<List<ProofLine>> parse(String text) {
    List<ProofLine> lines = new ArrayList<>();
    String[] rows = text.split("\\R");
    for (int r = 0; r < rows.length; r++) {
      if (rows[r].isBlank()) {
        continue;
      }
      Matcher m = NUMBER.matcher(rows[r]);
      if (!m.matches()) {
        return malformed(r + 1, rows[r]);
      }
      int number = Integer.parseInt(m.group(1));
      String rest = m.group(2).strip();
      int level = 0;
      while (rest.startsWith("|")) {
        level++;
        rest = rest.substring(1).strip();
      }
      List<Integer> refs = List.of();
      Matcher refsMatcher = REFS.matcher(rest);
      if (refsMatcher.matches()) {
        refs =
            Arrays.stream(refsMatcher.group(2).split(","))
                .map(s -> Integer.parseInt(s.strip()))
                .toList();
        rest = refsMatcher.group(1);
      }
      Matcher ruleMatcher = RULE.matcher(rest);
      Optional<Rule> rule =
          ruleMatcher.matches() ? Rule.parse(ruleMatcher.group(2)) : Optional.empty();
      if (rule.isEmpty()) {
        return malformed(r + 1, rows[r]);
      }
      Result<Formula> formula = Parser.parseFormula(ruleMatcher.group(1).strip());
      if (!formula.isOk()) {
        EngineError e = formula.errors().getFirst();
        return Result.failed(EngineError.of(e.code(), "Línea " + number + ": " + e.message()));
      }
      lines.add(new ProofLine(number, level, formula.toOptional().orElseThrow(), rule.get(), refs));
    }
    return Result.ok(lines);
  }

  private static Result<List<ProofLine>> malformed(int row, String text) {
    return Result.failed(
        EngineError.of(
            ErrorCode.MALFORMED_LINE,
            "Fila "
                + row
                + ": se esperaba 'número  enunciado  regla referencias' y se encontró '"
                + text.strip()
                + "'"));
  }
}
