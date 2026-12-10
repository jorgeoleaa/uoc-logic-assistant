package dev.jorgeolea.logic.hint;

import dev.jorgeolea.logic.normalform.Clause;
import dev.jorgeolea.logic.resolution.DerivationLine;
import dev.jorgeolea.logic.resolution.Resolution;
import dev.jorgeolea.logic.resolution.ResolutionChecker;
import dev.jorgeolea.logic.resolution.Resolver;
import dev.jorgeolea.logic.resolution.Strategy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** The next line of a written resolution. */
public final class ResolutionHints {

  private ResolutionHints() {}

  /**
   * @param set the clause set S of the exercise
   * @param text what the student has written so far (may be empty)
   * @param strategy general, linear or support set
   */
  public static Hint next(List<Clause> set, String text, Strategy strategy) {
    return next(set, List.of(), text, strategy);
  }

  /**
   * @param set the clause set S of the exercise
   * @param support the clauses of the negated conclusion (for the support-set strategy)
   * @param text what the student has written so far (may be empty)
   * @param strategy general, linear or support set
   */
  public static Hint next(List<Clause> set, List<Clause> support, String text, Strategy strategy) {
    boolean linear = strategy != Strategy.GENERAL;
    if (!text.isBlank()) {
      var checked = ResolutionChecker.check(set, text, linear);
      if (!checked.isOk()) {
        return fix("una de las líneas", checked.errors().getFirst().message());
      }
      for (var line : checked.toOptional().orElseThrow().lines()) {
        if (!line.correct()) {
          return fix("la línea " + line.number(), line.errors().getFirst().message());
        }
      }
      if (checked.toOptional().orElseThrow().valid()) {
        return Hint.message(
            "La resolución está terminada: se ha llegado a □.",
            "El razonamiento es correcto.",
            "No hay que añadir nada más.");
      }
    }
    List<Clause> written =
        text.isBlank() ? List.of() : ResolutionChecker.clauses(text).orElseThrow();
    List<Integer> numbers = text.isBlank() ? List.of() : ResolutionChecker.numbers(text);
    int nextNumber = numbers.isEmpty() ? 1 : numbers.getLast() + 1;

    if (text.isBlank() || !ResolutionChecker.hasResolvents(text)) {
      for (Clause c : set) {
        if (written.stream().noneMatch(w -> Resolver.sameSet(w, c))) {
          String line = nextNumber + "  " + c + "  S";
          return new Hint(
              "Escribe primero el conjunto S: las cláusulas de las premisas y las de la negación"
                  + " de la conclusión.",
              "Cada cláusula de S se marca con S.",
              "Añade " + c + ".",
              Optional.of(line));
        }
      }
    }

    List<Clause> initial = new ArrayList<>();
    for (int i = 0; i < written.size(); i++) {
      if (!ResolutionChecker.hasResolvents(text) || isInitial(set, written.get(i))) {
        initial.add(written.get(i));
      }
    }
    if (strategy == Strategy.SUPPORT_SET && support.isEmpty()) {
      strategy = Strategy.LINEAR;
    }
    if (!linear) {
      var result = Resolution.standard().refute(written, List.of(), Strategy.GENERAL).toOptional();
      if (result.isEmpty() || !result.get().valid()) {
        return impossible();
      }
      var engine = result.get().derivation();
      for (DerivationLine d : engine) {
        if (d.origin() instanceof DerivationLine.Origin.Resolvent r) {
          int a = numberOf(written, numbers, engine.get(r.trunk() - 1).clause());
          int b = numberOf(written, numbers, engine.get(r.lateral() - 1).clause());
          return step(
              "Busca dos cláusulas con un par de literales complementarios y elimina solo ese par.",
              nextNumber,
              d.clause(),
              a,
              b);
        }
      }
      return impossible();
    }
    return linearStep(set, initial, support, written, numbers, nextNumber, strategy);
  }

  private static Hint linearStep(
      List<Clause> set,
      List<Clause> initial,
      List<Clause> support,
      List<Clause> written,
      List<Integer> numbers,
      int nextNumber,
      Strategy strategy) {
    String approach =
        "Resolución lineal: parte de la última troncal y elimina su literal más a la derecha.";
    var result =
        Resolution.standard()
            .refute(initial, strategy == Strategy.SUPPORT_SET ? support : List.of(), strategy)
            .toOptional();
    if (result.isEmpty() || !result.get().valid()) {
      return impossible();
    }
    List<DerivationLine> engine = result.get().derivation();
    // engine line number -> written line number, following the student's resolvents in order
    Map<Integer, Integer> map = new HashMap<>();
    int k = initial.size();
    for (DerivationLine d : engine) {
      if (d.origin() instanceof DerivationLine.Origin.Initial) {
        map.put(d.number(), numberOf(written, numbers, d.clause()));
      }
    }
    List<DerivationLine> resolvents =
        engine.stream().filter(d -> d.origin() instanceof DerivationLine.Origin.Resolvent).toList();
    int done = written.size() - k;
    boolean prefix = done <= resolvents.size();
    for (int i = 0; prefix && i < done; i++) {
      DerivationLine d = resolvents.get(i);
      prefix = Resolver.sameSet(d.clause(), written.get(k + i));
      map.put(d.number(), numbers.get(k + i));
    }
    if (prefix && done < resolvents.size()) {
      DerivationLine d = resolvents.get(done);
      var r = (DerivationLine.Origin.Resolvent) d.origin();
      return step(approach, nextNumber, d.clause(), map.get(r.trunk()), map.get(r.lateral()));
    }
    // the student took another path: one correct step from the last trunk
    Clause trunk = written.getLast();
    var rightmost = trunk.literals().getLast();
    List<Integer> candidates = new ArrayList<>();
    for (int i = 0; i < written.size() - 1; i++) {
      candidates.add(i);
    }
    for (int i : candidates) {
      var resolvent = Resolver.resolve(trunk, written.get(i), rightmost);
      if (resolvent.isPresent()
          && written.stream().noneMatch(w -> Resolver.sameSet(w, resolvent.get()))) {
        return step(approach, nextNumber, resolvent.get(), numbers.getLast(), numbers.get(i));
      }
    }
    return Hint.message(
        approach,
        "Ninguna lateral elimina " + rightmost + " sin repetir una troncal.",
        "Replantea la última decisión: vuelve atrás y elige otra lateral.");
  }

  private static boolean isInitial(List<Clause> set, Clause c) {
    return set.stream().anyMatch(s -> Resolver.sameSet(s, c));
  }

  private static int numberOf(List<Clause> written, List<Integer> numbers, Clause c) {
    for (int i = 0; i < written.size(); i++) {
      if (Resolver.sameSet(written.get(i), c)) {
        return numbers.get(i);
      }
    }
    throw new IllegalStateException("clause not written: " + c);
  }

  private static Hint step(String approach, int number, Clause resolvent, int trunk, int lateral) {
    String line = number + "  " + resolvent + "  R " + trunk + ", " + lateral;
    return new Hint(
        approach,
        "Resuelve las líneas " + trunk + " y " + lateral + ".",
        "Se obtiene " + resolvent + ": escribe «" + line + "».",
        Optional.of(line));
  }

  private static Hint fix(String where, String message) {
    return Hint.message(
        "Antes de seguir, corrige " + where + ".", message, "Vuelve a escribirla bien.");
  }

  private static Hint impossible() {
    return Hint.message(
        "No se puede llegar a □ con estas cláusulas.",
        "El razonamiento no es correcto (o falta alguna cláusula en S).",
        "Comprueba la tabla de verdad para encontrar un contraejemplo.");
  }
}
