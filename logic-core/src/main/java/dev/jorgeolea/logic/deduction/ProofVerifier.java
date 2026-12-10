package dev.jorgeolea.logic.deduction;

import dev.jorgeolea.logic.syntax.Argument;
import dev.jorgeolea.logic.syntax.Printer;
import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.ErrorCode;
import dev.jorgeolea.logic.trace.Result;
import dev.jorgeolea.logic.trace.Step;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Checks a natural deduction proof of an argument, line by line. */
public final class ProofVerifier {

  private static final Map<Rule, RuleValidator> VALIDATORS = new EnumMap<>(Rule.class);

  static {
    VALIDATORS.put(Rule.PREMISE, new PremiseRule());
    VALIDATORS.put(Rule.HYPOTHESIS, new HypothesisRule());
    VALIDATORS.put(Rule.AND_INTRO, new AndIntroductionRule());
    VALIDATORS.put(Rule.AND_ELIM, new AndEliminationRule());
    VALIDATORS.put(Rule.OR_INTRO, new OrIntroductionRule());
    VALIDATORS.put(Rule.OR_ELIM, new OrEliminationRule());
    VALIDATORS.put(Rule.IMPLIES_INTRO, new ImplicationIntroductionRule());
    VALIDATORS.put(Rule.IMPLIES_ELIM, new ImplicationEliminationRule());
    VALIDATORS.put(Rule.NOT_INTRO, new NegationIntroductionRule());
    VALIDATORS.put(Rule.NOT_ELIM, new NegationEliminationRule());
    VALIDATORS.put(Rule.ITERATION, new IterationRule());
    VALIDATORS.put(Rule.HYPOTHETICAL_SYLLOGISM, new HypotheticalSyllogismRule());
    VALIDATORS.put(Rule.QUODLIBET, new QuodlibetRule());
    VALIDATORS.put(Rule.DISJUNCTIVE_SYLLOGISM, new DisjunctiveSyllogismRule());
    VALIDATORS.put(Rule.MODUS_TOLLENS, new ModusTollensRule());
    VALIDATORS.put(Rule.RESOLUTION, new ResolutionRule());
    VALIDATORS.put(Rule.EQUIVALENCE, new EquivalenceRule());
    VALIDATORS.put(Rule.THEOREM, new TheoremRule());
  }

  private ProofVerifier() {}

  /** Reads and checks a proof; a line that cannot be read is a failed result. */
  public static Result<ProofVerdict> verify(Argument argument, String proof, Mode mode) {
    var parsed = ProofParser.parse(proof);
    if (!parsed.isOk()) {
      return Result.failed(parsed.errors(), List.of());
    }
    return verify(argument, parsed.toOptional().orElseThrow(), mode);
  }

  public static Result<ProofVerdict> verify(Argument argument, List<ProofLine> lines, Mode mode) {
    ProofContext context = new ProofContext(argument, mode, lines);
    List<ProofLineVerdict> verdicts = new ArrayList<>();
    List<Step> steps = new ArrayList<>();
    for (int i = 0; i < lines.size(); i++) {
      ProofLine line = lines.get(i);
      List<EngineError> errors = new ArrayList<>(structure(lines, i));
      errors.addAll(siblings(context, i));
      if (line.rule().derived() && mode == Mode.BASIC) {
        errors.add(
            EngineError.of(
                ErrorCode.RULE_NOT_ALLOWED,
                line.rule().symbol() + " no es una de las 9 reglas básicas"));
      } else {
        errors.addAll(VALIDATORS.get(line.rule()).validate(context, i));
      }
      verdicts.add(new ProofLineVerdict(line.number(), errors));
      steps.add(new ProofStep.LineChecked(line, errors));
    }
    List<EngineError> global = new ArrayList<>();
    boolean reached =
        lines.stream().anyMatch(l -> l.level() == 0 && l.formula().equals(argument.conclusion()));
    if (!reached) {
      global.add(
          EngineError.of(
              ErrorCode.CONCLUSION_NOT_REACHED,
              "La conclusión "
                  + Printer.canonical(argument.conclusion())
                  + " no aparece en el ámbito principal"));
    }
    boolean valid = global.isEmpty() && verdicts.stream().allMatch(ProofLineVerdict::correct);
    return Result.ok(new ProofVerdict(verdicts, global, valid), steps);
  }

  /** Subproofs open only with H and close only with I→, I¬ or E∨, one level at a time. */
  private static List<EngineError> structure(List<ProofLine> lines, int i) {
    ProofLine line = lines.get(i);
    int previous = i == 0 ? 0 : lines.get(i - 1).level();
    int level = line.level();
    boolean closes =
        line.rule() == Rule.IMPLIES_INTRO
            || line.rule() == Rule.NOT_INTRO
            || line.rule() == Rule.OR_ELIM;
    if (line.rule() == Rule.HYPOTHESIS) {
      if (level > previous + 1 || (level < previous)) {
        return List.of(
            EngineError.of(
                ErrorCode.BAD_SUBPROOF_CLOSE,
                level < previous
                    ? "Se cierra una subdeducción sin I→, I¬ ni E∨"
                    : "Cada hipótesis abre un solo nivel de subdeducción"));
      }
      return List.of();
    }
    if (level > previous) {
      return List.of(
          EngineError.of(
              ErrorCode.BAD_SUBPROOF_CLOSE, "Una subdeducción se abre con una hipótesis (H)"));
    }
    if (level < previous - 1 || (level == previous - 1 && !closes)) {
      return List.of(
          EngineError.of(
              ErrorCode.BAD_SUBPROOF_CLOSE,
              "Una subdeducción se cierra solo con I→, I¬ o E∨, y de nivel en nivel"));
    }
    return List.of();
  }

  /** Two consecutive subproofs (a hypothesis at the same level) are the two cases of an E∨. */
  private static List<EngineError> siblings(ProofContext c, int i) {
    if (c.siblingClosedBy(i).flatMap(c::previousSibling).isPresent()) {
      return List.of(
          EngineError.of(
              ErrorCode.BAD_SUBPROOF_CLOSE,
              "E∨ tiene dos casos: no se pueden abrir tres subdeducciones seguidas"));
    }
    var closed = c.closedBy(i);
    if (closed.isPresent()
        && closed.flatMap(c::previousSibling).isPresent()
        && c.lines.get(i).rule() != Rule.OR_ELIM) {
      return List.of(
          EngineError.of(
              ErrorCode.BAD_SUBPROOF_CLOSE,
              "Dos subdeducciones seguidas solo se cierran juntas con E∨"));
    }
    return List.of();
  }
}
