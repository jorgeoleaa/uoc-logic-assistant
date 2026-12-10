package dev.jorgeolea.logic.resolution;

import dev.jorgeolea.logic.normalform.Clause;
import dev.jorgeolea.logic.normalform.Literal;
import dev.jorgeolea.logic.syntax.Atom;
import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.ErrorCode;
import dev.jorgeolea.logic.trace.Result;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Checks a resolution written in the bank's format, one line per clause:
 *
 * <pre>
 * 5   L        R 3, 1     resolvent of lines 3 and 1 (in linear mode, 3 is the trunk)
 * 13  ¬P       ↓ 12       line 12 with its repeated literals written once
 * 1   ¬K ∨ L   S          a clause of the initial set
 * </pre>
 *
 * A resolvent may be written with a repeated literal and simplified on its own line with ↓, or
 * already simplified. In linear mode each resolvent after the first continues from the previous
 * line (its first reference) and eliminates that trunk clause's rightmost literal.
 */
public final class ResolutionChecker {

  private static final Pattern LINE =
      Pattern.compile(
          "^\\s*(\\d+)\\s+(.+?)\\s+(?:(S)|R\\s*(\\d+)\\s*,\\s*(\\d+)|[↓v]\\s*(\\d+))\\s*$");

  private ResolutionChecker() {}

  private record Written(int number, List<Literal> literals, String kind, int first, int second) {
    Set<Literal> set() {
      return new HashSet<>(literals);
    }
  }

  public static Result<CheckedResolution> check(
      List<Clause> initialSet, String text, boolean linear) {
    List<Written> written = new ArrayList<>();
    String[] rows = text.split("\\R");
    for (int r = 0; r < rows.length; r++) {
      if (rows[r].isBlank()) {
        continue;
      }
      Matcher m = LINE.matcher(rows[r]);
      List<Literal> literals = m.matches() ? literals(m.group(2)) : null;
      if (literals == null) {
        return Result.failed(
            EngineError.of(
                ErrorCode.MALFORMED_LINE,
                "Fila "
                    + (r + 1)
                    + ": se esperaba 'número  cláusula  S', 'R i, j' o '↓ i' y se encontró '"
                    + rows[r].strip()
                    + "'"));
      }
      int number = Integer.parseInt(m.group(1));
      if (m.group(3) != null) {
        written.add(new Written(number, literals, "S", 0, 0));
      } else if (m.group(4) != null) {
        written.add(
            new Written(
                number, literals, "R", Integer.parseInt(m.group(4)), Integer.parseInt(m.group(5))));
      } else {
        written.add(new Written(number, literals, "↓", Integer.parseInt(m.group(6)), 0));
      }
    }

    Map<Integer, Written> seen = new HashMap<>();
    List<LineVerdict> verdicts = new ArrayList<>();
    Written previous = null;
    boolean firstResolvent = true;
    for (Written w : written) {
      List<EngineError> errors = new ArrayList<>();
      String at = "Línea " + w.number() + ": ";
      switch (w.kind()) {
        case "S" -> {
          if (initialSet.stream().noneMatch(c -> new HashSet<>(c.literals()).equals(w.set()))) {
            errors.add(
                EngineError.of(
                    ErrorCode.CLAUSE_NOT_IN_SET,
                    at + "la cláusula no está en el conjunto inicial"));
          }
        }
        case "↓" -> {
          Written source = seen.get(w.first());
          if (source == null) {
            errors.add(reference(at, w.first()));
          } else if (!source.set().equals(w.set()) || w.literals().size() != w.set().size()) {
            errors.add(
                EngineError.of(
                    ErrorCode.WRONG_RESOLVENT,
                    at
                        + "↓ solo escribe una vez los literales repetidos de la línea "
                        + w.first()));
          }
        }
        default -> {
          Written a = seen.get(w.first());
          Written b = seen.get(w.second());
          if (a == null) {
            errors.add(reference(at, w.first()));
          } else if (b == null) {
            errors.add(reference(at, w.second()));
          } else {
            checkResolvent(at, w, a, b, errors);
            if (errors.isEmpty() && linear) {
              boolean continues =
                  firstResolvent || (previous != null && previous.number() == a.number());
              if (!continues) {
                errors.add(
                    EngineError.of(
                        ErrorCode.NOT_LINEAR,
                        at
                            + "la troncal tiene que ser la línea anterior, "
                            + (previous == null ? "" : previous.number())));
              } else {
                Literal rightmost = a.literals().getLast();
                Set<Literal> expected = new HashSet<>(a.literals());
                expected.remove(rightmost);
                for (Literal l : b.literals()) {
                  if (!l.equals(rightmost.complement())) {
                    expected.add(l);
                  }
                }
                if (!b.set().contains(rightmost.complement()) || !expected.equals(w.set())) {
                  errors.add(
                      EngineError.of(
                          ErrorCode.RIGHTMOST_LITERAL_NOT_ELIMINATED,
                          at
                              + "en la resolución lineal se elimina "
                              + rightmost
                              + ", el literal más a la derecha de la troncal"));
                }
              }
            }
          }
          firstResolvent = false;
        }
      }
      verdicts.add(new LineVerdict(w.number(), errors));
      seen.put(w.number(), w);
      previous = w;
    }
    List<EngineError> global = new ArrayList<>();
    if (written.isEmpty() || !written.getLast().literals().isEmpty()) {
      global.add(EngineError.of(ErrorCode.EMPTY_CLAUSE_NOT_REACHED));
    }
    boolean valid = global.isEmpty() && verdicts.stream().allMatch(LineVerdict::correct);
    return Result.ok(new CheckedResolution(verdicts, global, valid));
  }

  /**
   * The clauses of a written resolution, one per line in order (repeated literals written once), or
   * empty if a line cannot be read.
   */
  public static java.util.Optional<List<Clause>> clauses(String text) {
    List<Clause> out = new ArrayList<>();
    for (String row : text.split("\\R")) {
      if (row.isBlank()) {
        continue;
      }
      Matcher m = LINE.matcher(row);
      List<Literal> literals = m.matches() ? literals(m.group(2)) : null;
      if (literals == null) {
        return java.util.Optional.empty();
      }
      out.add(new Clause(literals.stream().distinct().toList()));
    }
    return java.util.Optional.of(out);
  }

  /** The line numbers as written, in order (for a text that {@link #clauses} reads). */
  public static List<Integer> numbers(String text) {
    List<Integer> out = new ArrayList<>();
    for (String row : text.split("\\R")) {
      Matcher m = LINE.matcher(row);
      if (m.matches()) {
        out.add(Integer.parseInt(m.group(1)));
      }
    }
    return out;
  }

  /** Whether any line of the text is a resolvent (R or ↓). */
  public static boolean hasResolvents(String text) {
    for (String row : text.split("\\R")) {
      Matcher m = LINE.matcher(row);
      if (m.matches() && m.group(3) == null) {
        return true;
      }
    }
    return false;
  }

  private static void checkResolvent(
      String at, Written w, Written a, Written b, List<EngineError> errors) {
    List<Literal> pairs =
        a.literals().stream()
            .distinct()
            .filter(l -> b.literals().contains(l.complement()))
            .toList();
    if (w.literals().stream().anyMatch(l -> w.literals().contains(l.complement()))) {
      errors.add(
          EngineError.of(
              ErrorCode.WRONG_RESOLVENT,
              at + "la resolvente tiene un par complementario: es un teorema (■) y se descarta"));
      return;
    }
    if (pairs.isEmpty()) {
      errors.add(
          EngineError.of(
              ErrorCode.WRONG_RESOLVENT,
              at
                  + "las líneas "
                  + a.number()
                  + " y "
                  + b.number()
                  + " no tienen literales complementarios"));
      return;
    }
    for (Literal l : pairs) {
      Set<Literal> expected = new HashSet<>(a.literals());
      expected.remove(l);
      for (Literal x : b.literals()) {
        if (!x.equals(l.complement())) {
          expected.add(x);
        }
      }
      if (expected.equals(w.set())) {
        return;
      }
    }
    if (pairs.size() > 1) {
      Set<Literal> all = new HashSet<>(a.literals());
      all.addAll(b.literals());
      for (Literal l : pairs) {
        all.remove(l);
        all.remove(l.complement());
      }
      if (all.equals(w.set())) {
        errors.add(
            EngineError.of(
                ErrorCode.TWO_PAIRS_AT_ONCE,
                at
                    + "cada paso elimina un solo par complementario; aquí se eliminan "
                    + pairs.size()));
        return;
      }
    }
    errors.add(
        EngineError.of(
            ErrorCode.WRONG_RESOLVENT,
            at + "no es una resolvente de las líneas " + a.number() + " y " + b.number()));
  }

  private static EngineError reference(String at, int line) {
    return EngineError.of(
        ErrorCode.WRONG_REFERENCES, at + "la línea " + line + " no existe o no está antes");
  }

  /** Literals of a written clause, repetitions kept; null if it cannot be read. */
  private static List<Literal> literals(String text) {
    String t = text.strip();
    if (t.equals("□")) {
      return List.of();
    }
    List<Literal> out = new ArrayList<>();
    for (String part : t.split("∨|\\|")) {
      String p = part.strip();
      boolean positive = true;
      while (p.startsWith("¬") || p.startsWith("~") || p.startsWith("!")) {
        positive = !positive;
        p = p.substring(1).strip();
      }
      if (p.length() != 1 || p.charAt(0) < 'A' || p.charAt(0) > 'Z') {
        return null;
      }
      out.add(new Literal(new Atom(p.charAt(0)), positive));
    }
    return out;
  }
}
