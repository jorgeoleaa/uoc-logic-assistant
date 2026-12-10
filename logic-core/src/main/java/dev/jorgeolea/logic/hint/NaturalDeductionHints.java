package dev.jorgeolea.logic.hint;

import dev.jorgeolea.logic.deduction.Mode;
import dev.jorgeolea.logic.deduction.ProofLine;
import dev.jorgeolea.logic.deduction.ProofParser;
import dev.jorgeolea.logic.deduction.ProofVerifier;
import dev.jorgeolea.logic.deduction.Rule;
import dev.jorgeolea.logic.syntax.Argument;
import dev.jorgeolea.logic.syntax.Formula;
import dev.jorgeolea.logic.syntax.Implies;
import dev.jorgeolea.logic.syntax.Not;
import dev.jorgeolea.logic.syntax.Or;
import dev.jorgeolea.logic.syntax.Printer;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The next line of a natural deduction proof. It completes the student's correct lines into a whole
 * proof with {@link Prover} and suggests the first new line, so every hint is a correct step that
 * leads to the conclusion.
 */
public final class NaturalDeductionHints {

  private static final int[] DEPTHS = {3, 5, 7};
  private static final int BUDGET = 4000;

  private NaturalDeductionHints() {}

  public static Hint next(Argument argument, String proof, Mode mode) {
    List<ProofLine> lines = List.of();
    if (!proof.isBlank()) {
      var parsed = ProofParser.parse(proof);
      if (!parsed.isOk()) {
        return fix("una de las líneas", parsed.errors().getFirst().message());
      }
      lines = parsed.toOptional().orElseThrow();
      var verdict = ProofVerifier.verify(argument, lines, mode).toOptional().orElseThrow();
      for (var line : verdict.lines()) {
        if (!line.correct()) {
          return fix("la línea " + line.number(), line.errors().getFirst().message());
        }
      }
      if (verdict.valid()) {
        return Hint.message(
            "La demostración está terminada: la conclusión está en el ámbito principal.",
            "El razonamiento es correcto.",
            "No hay que añadir nada más.");
      }
    }
    // the premises first, in order
    long written = lines.stream().filter(l -> l.rule() == Rule.PREMISE).count();
    boolean onlyPremises = lines.stream().allMatch(l -> l.rule() == Rule.PREMISE);
    if (onlyPremises && written < argument.premises().size()) {
      Formula premise = argument.premises().get((int) written);
      int number = lines.isEmpty() ? 1 : lines.getLast().number() + 1;
      String line = format(new ProofLine(number, 0, premise, Rule.PREMISE, List.of()));
      return new Hint(
          "Empieza escribiendo las premisas, una por línea.",
          "Cada premisa se marca con P.",
          "Escribe «" + line + "».",
          Optional.of(line));
    }
    var full = fullProof(argument);
    if (full.isPresent() && isPrefix(lines, full.get().lines)) {
      ProofBuilder builder = full.get();
      return hint(builder, builder.lines.get(lines.size()), new Goal(Optional.empty()));
    }
    for (int depth : DEPTHS) {
      ProofBuilder builder = new ProofBuilder();
      lines.forEach(builder::replay);
      int before = builder.lines.size();
      Goal innermost = complete(builder, argument, depth);
      if (innermost != null && builder.lines.size() > before) {
        ProofLine next = builder.lines.get(before);
        if (!ProofVerifier.verify(argument, builder.lines, Mode.BASIC)
            .toOptional()
            .orElseThrow()
            .valid()) {
          continue;
        }
        return hint(builder, next, innermost);
      }
    }
    return Hint.message(
        "No encuentro cómo seguir desde aquí.",
        "Replantea la última hipótesis o vuelve al ámbito principal.",
        "Las heurísticas: para una implicación, hipótesis con el antecedente; para una negación,"
            + " hipótesis y contradicción; si no, reducción al absurdo.");
  }

  /** A whole proof found by the prover from the premises, if any. */
  private static Optional<ProofBuilder> fullProof(Argument argument) {
    for (int depth : DEPTHS) {
      ProofBuilder builder = new ProofBuilder();
      for (Formula premise : argument.premises()) {
        builder.add(premise, Rule.PREMISE);
      }
      if (new Prover(builder, depth, BUDGET).prove(argument.conclusion(), 0) != null
          && ProofVerifier.verify(argument, builder.lines, Mode.BASIC)
              .toOptional()
              .orElseThrow()
              .valid()) {
        return Optional.of(builder);
      }
    }
    return Optional.empty();
  }

  private static boolean isPrefix(List<ProofLine> prefix, List<ProofLine> proof) {
    if (prefix.size() >= proof.size()) {
      return false;
    }
    for (int i = 0; i < prefix.size(); i++) {
      if (!prefix.get(i).equals(proof.get(i))) {
        return false;
      }
    }
    return true;
  }

  /** The goal of each open subproof, outermost first. */
  private record Goal(Optional<Formula> formula) {}

  private sealed interface Plan {
    record ImpliesPlan(int hypothesis, Formula consequent) implements Plan {}

    record NotPlan(int hypothesis) implements Plan {}

    record AbsurdPlan(int hypothesis, Formula goal) implements Plan {}

    record FirstCase(int disjunction, Formula other, Formula goal) implements Plan {}

    record SecondCase(int disjunction, int end1, Formula goal) implements Plan {}
  }

  /** Completes the proof; returns the goal the first new line works towards, or null. */
  private static Goal complete(ProofBuilder b, Argument argument, int depth) {
    Prover prover = new Prover(b, depth, BUDGET);
    List<Plan> plans = new ArrayList<>();
    Optional<Formula> goal = Optional.of(argument.conclusion());
    List<ProofBuilder.Frame> frames = b.frames();
    for (int i = 1; i < frames.size(); i++) {
      ProofBuilder.Frame frame = frames.get(i);
      Formula h = b.formula(frame.hypothesis());
      Plan plan = plan(b, frame, h, goal);
      plans.add(plan);
      goal =
          switch (plan) {
            case Plan.ImpliesPlan p -> Optional.of(p.consequent());
            case Plan.FirstCase p -> Optional.of(p.goal());
            case Plan.SecondCase p -> Optional.of(p.goal());
            default -> Optional.empty();
          };
    }
    Goal first = new Goal(goal);
    for (int i = plans.size() - 1; i >= 0; i--) {
      if (!finish(b, prover, plans.get(i), depth)) {
        return null;
      }
    }
    Integer r = prover.prove(argument.conclusion(), 0);
    return r == null ? null : first;
  }

  private static Plan plan(
      ProofBuilder b, ProofBuilder.Frame frame, Formula h, Optional<Formula> goal) {
    if (frame.closedSibling().isPresent() && goal.isPresent()) {
      Formula h1 = b.formula(frame.closedSibling().get()[0]);
      for (int d : b.accessible()) {
        if (b.formula(d) instanceof Or or
            && ((or.left().equals(h1) && or.right().equals(h))
                || (or.left().equals(h) && or.right().equals(h1)))) {
          return new Plan.SecondCase(d, frame.closedSibling().get()[1], goal.get());
        }
      }
    }
    if (goal.isPresent() && goal.get() instanceof Implies imp && imp.left().equals(h)) {
      return new Plan.ImpliesPlan(frame.hypothesis(), imp.right());
    }
    if (goal.isPresent() && goal.get().equals(new Not(h))) {
      return new Plan.NotPlan(frame.hypothesis());
    }
    if (goal.isPresent() && h.equals(new Not(goal.get()))) {
      return new Plan.AbsurdPlan(frame.hypothesis(), goal.get());
    }
    if (goal.isPresent()) {
      for (int d : b.accessible()) {
        if (d < frame.hypothesis() && b.formula(d) instanceof Or or) {
          if (or.left().equals(h)) {
            return new Plan.FirstCase(d, or.right(), goal.get());
          }
        }
      }
    }
    return new Plan.NotPlan(frame.hypothesis());
  }

  private static boolean finish(ProofBuilder b, Prover prover, Plan plan, int depth) {
    switch (plan) {
      case Plan.ImpliesPlan p -> {
        Integer r = prover.prove(p.consequent(), 0);
        if (r == null) {
          return false;
        }
        Formula h = b.formula(p.hypothesis());
        b.close();
        b.add(new Implies(h, p.consequent()), Rule.IMPLIES_INTRO, p.hypothesis(), r);
      }
      case Plan.NotPlan p -> {
        int[] c = prover.contradiction(0);
        if (c == null) {
          return false;
        }
        Formula h = b.formula(p.hypothesis());
        b.close();
        b.add(new Not(h), Rule.NOT_INTRO, p.hypothesis(), c[0], c[1]);
      }
      case Plan.AbsurdPlan p -> {
        int[] c = prover.contradiction(0);
        if (c == null) {
          return false;
        }
        b.close();
        int nn = b.add(new Not(new Not(p.goal())), Rule.NOT_INTRO, p.hypothesis(), c[0], c[1]);
        b.add(p.goal(), Rule.NOT_ELIM, nn);
      }
      case Plan.FirstCase p -> {
        Integer r = prover.prove(p.goal(), 0);
        if (r == null) {
          return false;
        }
        int end1 = b.asLast(r);
        return prover.secondCase(p.disjunction(), p.other(), p.goal(), end1, 0) != null;
      }
      case Plan.SecondCase p -> {
        Integer r = prover.prove(p.goal(), 0);
        if (r == null) {
          return false;
        }
        int end2 = b.asLast(r);
        b.close();
        b.add(p.goal(), Rule.OR_ELIM, p.disjunction(), p.end1(), end2);
      }
    }
    return true;
  }

  private static Hint hint(ProofBuilder b, ProofLine next, Goal goal) {
    String line = format(next);
    var reason = Optional.ofNullable(b.reasons.get(next.number()));
    String approach =
        reason.map(ProofBuilder.Reason::approach).orElseGet(() -> approach(next, goal));
    String rule =
        reason.map(ProofBuilder.Reason::rule).orElse("Aplica " + next.rule().symbol() + ".");
    return new Hint(approach, rule, "Escribe «" + line + "».", Optional.of(line));
  }

  private static String approach(ProofLine next, Goal goal) {
    String target =
        goal.formula().map(f -> "llegar a " + Printer.canonical(f)).orElse("una contradicción");
    return switch (next.rule()) {
      case AND_ELIM, IMPLIES_ELIM, NOT_ELIM ->
          "Trabaja hacia delante con lo que ya tienes (E∧, E→, E¬) para " + target + ".";
      case ITERATION -> "Trae la línea a esta subdeducción con it para usarla aquí.";
      case IMPLIES_INTRO, NOT_INTRO, OR_ELIM -> "Ya puedes cerrar la subdeducción.";
      case AND_INTRO -> "Tienes los dos conjuntandos: únelos con I∧.";
      case OR_INTRO -> "Tienes uno de los disyuntandos: introduce la disyunción con I∨.";
      default -> "El objetivo es " + target + ".";
    };
  }

  static String format(ProofLine line) {
    return line.number()
        + "  "
        + "| ".repeat(line.level())
        + Printer.canonical(line.formula())
        + "  "
        + line.comment();
  }

  private static Hint fix(String where, String message) {
    return Hint.message(
        "Antes de seguir, corrige " + where + ".", message, "Vuelve a escribirla bien.");
  }
}
